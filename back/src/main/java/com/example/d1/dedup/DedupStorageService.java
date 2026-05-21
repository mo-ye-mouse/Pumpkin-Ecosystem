package com.example.d1.dedup;

import com.example.d1.chord.ChordStorageService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于 TTTD 分块去重的分布式存储服务。
 * 
 * 文件上传流程：
 *   原始文件 → TTTD内容分块 → 逐块计算MD5 → 
 *   → 检查本地块索引（去重）→ 未存在的块通过Chord存储到负责任节点
 * 
 * 文件下载流程：
 *   读取文件块清单 → 逐块通过Chord定位并读取 → 拼接为原始文件
 */
@Service
public class DedupStorageService {

    @Autowired(required = false)
    private ChordStorageService chordStorage;

    /** 块索引文件路径 */
    private static final String INDEX_DIR = "dedup_index";
    /** 文件清单目录 */
    private static final String MANIFEST_DIR = "dedup_manifest";

    /** 本地块引用计数: blockHash → 引用次数 */
    private final Map<String, Integer> blockRefCount = new ConcurrentHashMap<>();

    /** 文件块清单: fileId → [{hash, offset, length}] */
    private final Map<String, List<TttdChunkEngine.ChunkResult>> fileManifests = new ConcurrentHashMap<>();

    private boolean active = false;

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(Path.of(INDEX_DIR));
            Files.createDirectories(Path.of(MANIFEST_DIR));
            loadBlockIndex();
            loadManifests();
            active = true;
            System.out.println("[Dedup] TTTD去重存储已初始化. 本地块数: " + blockRefCount.size());
        } catch (IOException e) {
            System.err.println("[Dedup] 初始化失败: " + e.getMessage());
        }
    }

    /** 存储文件（分块+去重+分布式路由） */
    public DedupResult storeFile(String fileId, byte[] data) {
        long start = System.currentTimeMillis();
        // 1. TTTD 内容分块
        List<TttdChunkEngine.ChunkResult> chunks = TttdChunkEngine.chunkData(data);

        int newChunks = 0;
        int dupChunks = 0;
        long totalChunkSize = 0;

        // 2. 逐块去重存储
        for (TttdChunkEngine.ChunkResult chunk : chunks) {
            totalChunkSize += chunk.length;
            synchronized (blockRefCount) {
                int refs = blockRefCount.getOrDefault(chunk.hash, 0);
                if (refs == 0) {
                    // 新块 → 通过Chord分布式存储
                    boolean stored = false;
                    if (chordStorage != null && chordStorage.isDistributedMode()) {
                        stored = chordStorage.storeFile("dedup_" + chunk.hash, chunk.data);
                    }
                    if (!stored) {
                        // 本地存储作为Fallback
                        stored = storeBlockLocal(chunk.hash, chunk.data);
                    }
                    if (stored) newChunks++;
                } else {
                    dupChunks++;
                }
                blockRefCount.put(chunk.hash, refs + 1);
            }
        }

        // 3. 保存文件块清单
        fileManifests.put(fileId, chunks);
        saveManifest(fileId, chunks);
        saveBlockIndex();

        long elapsed = System.currentTimeMillis() - start;

        return new DedupResult(
            fileId, data.length, totalChunkSize, chunks.size(),
            newChunks, dupChunks, elapsed
        );
    }

    /** 读取文件（通过块清单拼接） */
    public byte[] readFile(String fileId) {
        List<TttdChunkEngine.ChunkResult> manifest = fileManifests.get(fileId);
        if (manifest == null) manifest = loadManifest(fileId);
        if (manifest == null || manifest.isEmpty()) return null;

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        for (TttdChunkEngine.ChunkResult chunk : manifest) {
            byte[] chunkData = readBlock(chunk.hash);
            if (chunkData == null) return null;
            try { baos.write(chunkData); } catch (IOException e) { return null; }
        }
        return baos.toByteArray();
    }

    /** 删除文件（递减引用计数） */
    public boolean deleteFile(String fileId) {
        List<TttdChunkEngine.ChunkResult> manifest = fileManifests.remove(fileId);
        if (manifest == null) manifest = loadManifest(fileId);
        if (manifest == null) return false;

        for (TttdChunkEngine.ChunkResult chunk : manifest) {
            synchronized (blockRefCount) {
                int refs = blockRefCount.getOrDefault(chunk.hash, 0) - 1;
                if (refs <= 0) {
                    blockRefCount.remove(chunk.hash);
                    deleteBlockLocal(chunk.hash);
                } else {
                    blockRefCount.put(chunk.hash, refs);
                }
            }
        }
        deleteManifestFile(fileId);
        saveBlockIndex();
        return true;
    }

    // ===== 本地块存储 =====

    private boolean storeBlockLocal(String hash, byte[] data) {
        try {
            Files.write(Path.of(INDEX_DIR, hash), data);
            return true;
        } catch (IOException e) { return false; }
    }

    private byte[] readBlock(String hash) {
        // 先尝试Chord分布式读取
        if (chordStorage != null && chordStorage.isDistributedMode()) {
            byte[] data = chordStorage.readFile("dedup_" + hash);
            if (data != null) return data;
        }
        // Fallback到本地
        try {
            Path p = Path.of(INDEX_DIR, hash);
            return Files.exists(p) ? Files.readAllBytes(p) : null;
        } catch (IOException e) { return null; }
    }

    private void deleteBlockLocal(String hash) {
        try { Files.deleteIfExists(Path.of(INDEX_DIR, hash)); } catch (IOException e) {}
    }

    // ===== 持久化 =====

    private void loadBlockIndex() {
        Path idx = Path.of(INDEX_DIR, "_refcount.idx");
        if (!Files.exists(idx)) return;
        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(idx))) {
            Map<?, ?> map = (Map<?, ?>) ois.readObject();
            map.forEach((k, v) -> blockRefCount.put((String) k, (Integer) v));
        } catch (Exception e) { System.err.println("[Dedup] 索引加载失败: " + e.getMessage()); }
    }

    private void saveBlockIndex() {
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(Path.of(INDEX_DIR, "_refcount.idx")))) {
            oos.writeObject(new HashMap<>(blockRefCount));
        } catch (IOException e) { System.err.println("[Dedup] 索引保存失败"); }
    }

    private void saveManifest(String fileId, List<TttdChunkEngine.ChunkResult> chunks) {
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(Path.of(MANIFEST_DIR, fileId)))) {
            oos.writeObject(chunks);
        } catch (IOException e) { System.err.println("[Dedup] 清单保存失败: " + fileId); }
    }

    @SuppressWarnings("unchecked")
    private List<TttdChunkEngine.ChunkResult> loadManifest(String fileId) {
        Path p = Path.of(MANIFEST_DIR, fileId);
        if (!Files.exists(p)) return null;
        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(p))) {
            List<TttdChunkEngine.ChunkResult> list = (List<TttdChunkEngine.ChunkResult>) ois.readObject();
            fileManifests.put(fileId, list);
            return list;
        } catch (Exception e) { return null; }
    }

    private void loadManifests() {
        File dir = new File(MANIFEST_DIR);
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isFile()) loadManifest(f.getName());
        }
    }

    private void deleteManifestFile(String fileId) {
        try { Files.deleteIfExists(Path.of(MANIFEST_DIR, fileId)); } catch (IOException e) {}
    }

    // ===== 状态查询 =====

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("active", active);
        stats.put("totalUniqueBlocks", blockRefCount.size());
        stats.put("totalFiles", fileManifests.size());
        stats.put("minChunk", TttdChunkEngine.MIN_CHUNK);
        stats.put("maxChunk", TttdChunkEngine.MAX_CHUNK);
        stats.put("divisorD", TttdChunkEngine.D);
        stats.put("divisorDPrime", TttdChunkEngine.D_PRIME);
        stats.put("windowSize", TttdChunkEngine.WINDOW_SIZE);
        stats.put("distributedMode", chordStorage != null && chordStorage.isDistributedMode());
        return stats;
    }

    public List<String> listFiles() { return new ArrayList<>(fileManifests.keySet()); }
    public boolean isActive() { return active; }

    /** 去重存储结果 */
    public static class DedupResult {
        public final String fileId;
        public final long originalSize;
        public final long chunkedSize;
        public final int totalChunks;
        public final int newChunks;
        public final int dedupChunks;
        public final long elapsedMs;

        public DedupResult(String fileId, long originalSize, long chunkedSize, int totalChunks, int newChunks, int dedupChunks, long elapsedMs) {
            this.fileId = fileId; this.originalSize = originalSize; this.chunkedSize = chunkedSize;
            this.totalChunks = totalChunks; this.newChunks = newChunks; this.dedupChunks = dedupChunks; this.elapsedMs = elapsedMs;
        }

        public double getDedupRatio() {
            return totalChunks > 0 ? (double) dedupChunks / totalChunks * 100 : 0;
        }

        public double getCompressionRatio() {
            return originalSize > 0 ? (double) originalSize / chunkedSize : 1.0;
        }
    }
}
