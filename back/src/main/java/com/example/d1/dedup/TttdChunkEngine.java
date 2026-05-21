package com.example.d1.dedup;

import java.util.ArrayList;
import java.util.List;

/**
 * TTTD (Two Thresholds Two Divisors) 内容定义分块引擎。
 * 
 * 基于论文 "A Running Time Improvement for Two Thresholds Two Divisors Algorithm"，
 * 实现了基于滚动哈希的内容分块，用于数据去重存储。
 * 
 * 核心参数：
 * - MIN_CHUNK: 最小分块大小（避免过多小碎片）
 * - MAX_CHUNK: 最大分块大小（控制块大小上限）
 * - D: 正常除数（决定平均块大小）
 * - D': 备份除数（在大块时的备份切分点）
 * - W: 滑动窗口大小（用于计算滚动哈希）
 */
public class TttdChunkEngine {

    // === 可调参数 ===
    /** 最小分块大小 (bytes) */
    public static final int MIN_CHUNK = 2048;      // 2KB

    /** 最大分块大小 (bytes) */
    public static final int MAX_CHUNK = 16384;     // 16KB

    /** 正常除数 D — 控制平均块大小 */
    public static final int D = 2048;              // 约2KB边界密度

    /** 备份除数 D' — 当接近MAX时的备用边界 */
    public static final int D_PRIME = 4096;        // 约4KB边界密度

    /** 滑动窗口大小 (bytes) 用于Rabin-like滚动哈希 */
    public static final int WINDOW_SIZE = 48;

    // === 滚动哈希常量 (Rabin fingerprint) ===
    private static final long BASE = 257;
    private static final long MOD = (1L << 31) - 1;

    private long windowHash = 0;
    private long basePow = 1;
    private final byte[] window = new byte[WINDOW_SIZE];
    private int windowPos = 0;
    private boolean windowFilled = false;

    /** 重置引擎状态 */
    public void reset() {
        windowHash = 0;
        windowPos = 0;
        windowFilled = false;
        // 预计算 BASE^(WINDOW_SIZE-1) % MOD
        basePow = 1;
        for (int i = 0; i < WINDOW_SIZE - 1; i++) {
            basePow = (basePow * BASE) % MOD;
        }
    }

    public TttdChunkEngine() { reset(); }

    /**
     * 计算单个字节的滚动哈希
     */
    public long rollingHash(byte b) {
        int oldByte = window[windowPos] & 0xFF;
        window[windowPos] = b;
        windowPos = (windowPos + 1) % WINDOW_SIZE;

        if (windowFilled) {
            // 移除最老的字节，加入新字节
            windowHash = (windowHash - (oldByte * basePow) % MOD + MOD) % MOD;
            windowHash = (windowHash * BASE + (b & 0xFF)) % MOD;
        } else {
            windowHash = (windowHash * BASE + (b & 0xFF)) % MOD;
            if (windowPos == 0) windowFilled = true;
        }
        return windowHash;
    }

    /**
     * 对完整数据进行分块，返回所有块的MD5标识列表
     * @param data 原始文件数据
     * @return 分块结果列表（每块的偏移、大小、哈希）
     */
    public static List<ChunkResult> chunkData(byte[] data) {
        List<ChunkResult> chunks = new ArrayList<>();
        TttdChunkEngine engine = new TttdChunkEngine();

        int start = 0;
        long rolling = 0;
        boolean foundBackup = false;
        int backupPos = 0;

        for (int i = 0; i < data.length; i++) {
            rolling = engine.rollingHash(data[i]);
            int pos = i + 1; // 当前位置
            int chunkLen = pos - start;

            if (chunkLen >= MIN_CHUNK) {
                // 正常切分点: hash % D == 0
                if ((rolling & 0x7FFFFFFF) % D == 0) {
                    chunks.add(makeChunk(data, start, chunkLen));
                    start = pos;
                    engine.reset();
                    foundBackup = false;
                    continue;
                }
                // 备份切分点: hash % D' == 0 (在中段之后)
                if (!foundBackup && chunkLen >= MIN_CHUNK * 2 && (rolling & 0x7FFFFFFF) % D_PRIME == 0) {
                    foundBackup = true;
                    backupPos = pos;
                }
            }

            // 强制切分: 达到最大块大小
            if (chunkLen >= MAX_CHUNK) {
                int cutPos = foundBackup ? backupPos : pos;
                chunks.add(makeChunk(data, start, cutPos - start));
                start = cutPos;
                // 从切分点重新开始
                engine = new TttdChunkEngine();
                for (int j = start; j < pos; j++) {
                    engine.rollingHash(data[j]);
                }
                foundBackup = false;
            }
        }

        // 剩余数据
        if (start < data.length) {
            chunks.add(makeChunk(data, start, data.length - start));
        }

        return chunks;
    }

    private static ChunkResult makeChunk(byte[] data, int offset, int length) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            md.update(data, offset, length);
            String hash = bytesToHex(md.digest());
            byte[] chunkData = new byte[length];
            System.arraycopy(data, offset, chunkData, 0, length);
            return new ChunkResult(hash, offset, length, chunkData);
        } catch (Exception e) {
            throw new RuntimeException("MD5 error", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    /** 分块结果 */
    public static class ChunkResult {
        public final String hash;
        public final int offset;
        public final int length;
        public final byte[] data;

        public ChunkResult(String hash, int offset, int length, byte[] data) {
            this.hash = hash; this.offset = offset; this.length = length; this.data = data;
        }
    }

}
