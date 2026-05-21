package com.example.d1.controller;

import com.example.d1.common.Result;
import com.example.d1.service.FileRecycleService;
import com.example.d1.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recycle")
public class FileRecycleController {

    @Autowired
    private FileRecycleService fileRecycleService;

    @Autowired
    private JwtUtil jwtUtil;

    // 获取回收站文件列表
    @GetMapping("/list")
    public ResponseEntity<Result<List<Map<String, Object>>>> getRecycleFiles(
            @RequestHeader("Authorization") String authorizationHeader) {

        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        List<Map<String, Object>> recycleFiles = fileRecycleService.getRecycleFiles(email);

        return ResponseEntity.ok(Result.<List<Map<String, Object>>>builder()
                .code(200)
                .message("获取回收站文件成功")
                .data(recycleFiles)
                .build());
    }

    // 恢复回收站文件
    @PostMapping("/restore/{fileId}")
    public ResponseEntity<Result<Void>> restoreFile(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable Long fileId) {

        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        fileRecycleService.restoreFile(email, fileId);

        return ResponseEntity.ok(Result.<Void>builder()
                .code(200)
                .message("文件恢复成功")
                .data(null)
                .build());
    }

    // 彻底删除回收站文件
    @DeleteMapping("/delete/{fileId}")
    public ResponseEntity<Result<Void>> deleteFromRecycle(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable Long fileId) {

        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        fileRecycleService.deleteFromRecycle(email, fileId);

        return ResponseEntity.ok(Result.<Void>builder()
                .code(200)
                .message("文件彻底删除成功")
                .data(null)
                .build());
    }
}
