package com.example.d1.controller;

import com.example.d1.common.Result;
import com.example.d1.entity.FileInfo;
import com.example.d1.service.FileService;
import com.example.d1.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/files")
public class FileController {

    @Autowired
    private FileService fileService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 将文件移至回收站
     */
    @DeleteMapping("/delete/{fileId}")
    public ResponseEntity<Result<Void>> deleteFile(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable Long fileId) {

        // 解析token获取用户信息
        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);

        // 调用服务层方法
        fileService.moveToRecycle(email, fileId);

        return ResponseEntity.ok(Result.<Void>builder()
                .code(200)
                .message("文件已移至回收站")
                .data(null)
                .build());
    }

    /**
     * 获取文件夹下的所有文件
     */
    @GetMapping("/folder/{folderId}")
    public ResponseEntity<Result<List<FileInfo>>> getFilesByFolder(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable Long folderId) {

        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        List<FileInfo> files = fileService.getFilesByFolder(email, folderId);

        return ResponseEntity.ok(Result.<List<FileInfo>>builder()
                .code(200)
                .message("获取文件列表成功")
                .data(files)
                .build());
    }

    /**
     * 获取用户所有文件
     */
    @GetMapping("/all")
    public ResponseEntity<Result<List<FileInfo>>> getAllFiles(
            @RequestHeader("Authorization") String authorizationHeader) {

        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        List<FileInfo> files = fileService.getAllFiles(email);

        return ResponseEntity.ok(Result.<List<FileInfo>>builder()
                .code(200)
                .message("获取所有文件成功")
                .data(files)
                .build());
    }
}