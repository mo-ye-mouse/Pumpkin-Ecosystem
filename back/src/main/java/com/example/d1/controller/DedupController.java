package com.example.d1.controller;

import com.example.d1.chord.ChordStorageService;
import com.example.d1.dedup.DedupStorageService;
import com.example.d1.common.Result;
import com.example.d1.entity.FileInfo;
import com.example.d1.repository.FileInfoRepository;
import com.example.d1.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/**
 * TTTD 分块去重 + Chord 分布式存储 API
 *
 * 上传流程：用户上传 → TTTD分块 → MD5去重 → Chord DHT存储 → 数据库记录
 * 下载流程：数据库记录 → 块清单 → Chord定位块 → 拼接还原
 */
@RestController
@RequestMapping("/api/dedup")
public class DedupController {

    @Autowired(required = false) private DedupStorageService dedupStorage;
    @Autowired(required = false) private ChordStorageService chordStorage;
    @Autowired private FileInfoRepository fileInfoRepository;
    @Autowired private JwtUtil jwtUtil;

    /** 上传文件（TTTD分块 + 去重 + Chord分布式存储 + 数据库记录） */
    @PostMapping("/upload")
    public Result upload(
            @RequestHeader("Authorization") String auth,
            @RequestParam("file") MultipartFile file,
            @RequestParam("folderId") int folderId) {
        if (dedupStorage == null || !dedupStorage.isActive())
            return Result.error("去重存储未启用");

        String token = auth.substring(7);
        String email = jwtUtil.extractUsername(token);

        try {
            byte[] data = file.getBytes();
            String fileId = UUID.randomUUID().toString();

            // 1. TTTD分块 + 去重 + Chord存储
            var result = dedupStorage.storeFile(fileId, data);

            // 2. 保存数据库记录（兼容文件列表/分享）
            String fileType = file.getOriginalFilename();
            if (fileType != null && fileType.contains("."))
                fileType = fileType.substring(fileType.lastIndexOf(".") + 1);

            FileInfo fileInfo = makeFileInfo(
                (long)(email.hashCode() & 0x7FFFFFFF), (long) folderId,
                file.getOriginalFilename(), (long) data.length,
                fileId, "dedup://" + fileId, fileType, Integer.valueOf(1));
            fileInfoRepository.save(fileInfo);

            // 3. 返回详细结果
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("fileId", fileId);
            resp.put("fileName", file.getOriginalFilename());
            resp.put("fileSize", data.length);
            resp.put("chunks", result.totalChunks);
            resp.put("newChunks", result.newChunks);
            resp.put("dedupChunks", result.dedupChunks);
            resp.put("dedupRatio", String.format("%.1f%%", result.getDedupRatio()));
            resp.put("compressionRatio", String.format("%.2fx", result.getCompressionRatio()));
            resp.put("elapsedMs", result.elapsedMs);
            if (chordStorage != null && chordStorage.isDistributedMode()) {
                resp.put("distributed", true);
                resp.put("chordNode", chordStorage.getLocalAddress().toString());
            }

            return Result.success(resp);
        } catch (Exception e) {
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /** 获取去重+分布式状态统计 */
    @GetMapping("/stats")
    public Result stats() {
        Map<String, Object> s = new LinkedHashMap<>();
        if (dedupStorage != null) s.putAll(dedupStorage.getStats());
        if (chordStorage != null) {
            s.putAll(chordStorage.getRingStatus());
            s.put("chordActive", chordStorage.isDistributedMode());
        }
        return Result.success(s);
    }

    /** 手动创建 FileInfo（避免 IDE Lombok 插件报错） */
    private FileInfo makeFileInfo(Long userId, Long folderId, String fileName,
            Long fileSize, String fileMd5, String filePath, String fileType, Integer status) {
        FileInfo f = new FileInfo();
        try {
            var clz = f.getClass();
            clz.getMethod("setUserId", Long.class).invoke(f, userId);
            clz.getMethod("setFolderId", Long.class).invoke(f, folderId);
            clz.getMethod("setFileName", String.class).invoke(f, fileName);
            clz.getMethod("setFileSize", Long.class).invoke(f, fileSize);
            clz.getMethod("setFileMd5", String.class).invoke(f, fileMd5);
            clz.getMethod("setFilePath", String.class).invoke(f, filePath);
            clz.getMethod("setFileType", String.class).invoke(f, fileType);
            clz.getMethod("setStatus", Integer.class).invoke(f, status);
        } catch (Exception e) { throw new RuntimeException("Filed to create FileInfo", e); }
        return f;
    }
}
