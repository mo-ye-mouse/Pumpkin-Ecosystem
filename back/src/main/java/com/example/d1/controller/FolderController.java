package com.example.d1.controller;

import com.example.d1.common.Result;
import com.example.d1.entity.Folder;
import com.example.d1.service.FolderService;
import com.example.d1.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.SignatureException;

import java.util.List;

@RestController
@RequestMapping("/api/folders")
public class FolderController {

    @Autowired
    private FolderService folderService;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/create")
    // 创建文件夹
    public ResponseEntity<?> createFolder(
            @RequestHeader("Authorization") String authorizationHeader,
            @RequestBody CreateFolderRequest request) {

        try {
            // 验证并解析JWT令牌
            if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Result.<Folder>builder()
                        .code(401)
                        .message("未提供有效的令牌")
                        .data(null)
                        .build());
            }

            // 提取令牌（去掉"Bearer "前缀）
            String token = authorizationHeader.substring(7);
            // 从令牌中获取用户名
            String username = jwtUtil.extractUsername(token);

            // 验证令牌有效性
            if (!jwtUtil.validateToken(token, username)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Result.<Folder>builder()
                        .code(401)
                        .message("令牌无效")
                        .data(null)
                        .build());
            }

            // 调用服务层创建文件夹
            Folder createdFolder = folderService.createFolder(username, request.getFolderName(), request.getParentId());

            // 返回创建成功的文件夹信息
            return ResponseEntity.status(HttpStatus.CREATED)
                .body(Result.<Folder>builder()
                    .code(201)
                    .message("文件夹创建成功")
                    .data(createdFolder)
                    .build());

        } catch (ExpiredJwtException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Result.<Folder>builder()
                    .code(401)
                    .message("令牌已过期")
                    .data(null)
                    .build());
        } catch (SignatureException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Result.<Folder>builder()
                    .code(401)
                    .message("令牌签名无效")
                    .data(null)
                    .build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.<Folder>builder()
                    .code(400)
                    .message(e.getMessage())
                    .data(null)
                    .build());
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.<Folder>builder()
                    .code(409)
                    .message(e.getMessage())
                    .data(null)
                    .build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.<Folder>builder()
                    .code(500)
                    .message("创建文件夹失败: " + e.getMessage())
                    .data(null)
                    .build());
        }
    }

    public static class CreateFolderRequest {
        private String folderName;
        private Long parentId = 0L; // 默认父目录为根目录

        // getter和setter方法
        public String getFolderName() {
            return folderName;
        }

        public void setFolderName(String folderName) {
            this.folderName = folderName;
        }

        public Long getParentId() {
            return parentId;
        }

        public void setParentId(Long parentId) {
            this.parentId = parentId;
        }
    }

    /**
     * 获取用户所有文件夹
     */
    @GetMapping("/all")
    public ResponseEntity<Result<List<Folder>>> getAllFolders(
            @RequestHeader("Authorization") String authorizationHeader) {

        try {
            String token = authorizationHeader.substring(7);
            String username = jwtUtil.extractUsername(token);

            List<Folder> folders = folderService.getAllFoldersByUserName(username);
            return ResponseEntity.ok(Result.<List<Folder>>builder()
                    .code(200)
                    .message("获取文件夹列表成功")
                    .data(folders)
                    .build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Result.<List<Folder>>builder()
                            .code(500)
                            .message("获取文件夹列表失败: " + e.getMessage())
                            .data(null)
                            .build());
        }
    }

    /**
     * 获取指定文件夹下的子文件夹
     */
    @GetMapping("/{parentId}/children")
    public ResponseEntity<Result<List<Folder>>> getChildFolders(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable Long parentId) {

        try {
            String token = authorizationHeader.substring(7);
            String username = jwtUtil.extractUsername(token);

            List<Folder> folders = folderService.getFoldersByParentId(username, parentId);
            return ResponseEntity.ok(Result.<List<Folder>>builder()
                    .code(200)
                    .message("获取子文件夹成功")
                    .data(folders)
                    .build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Result.<List<Folder>>builder()
                            .code(500)
                            .message("获取子文件夹失败: " + e.getMessage())
                            .data(null)
                            .build());
        }
    }

    @DeleteMapping("/delete/{folderId}")
    public ResponseEntity<Result<Void>> deleteFolder(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable Long folderId) {

        try {
            String token = authorizationHeader.substring(7);
            String email = jwtUtil.extractUsername(token);

            folderService.deleteFolder(email, folderId);

            return ResponseEntity.ok(Result.<Void>builder()
                    .code(200)
                    .message("文件夹删除成功")
                    .data(null)
                    .build());
        } catch (Exception e) {
            return ResponseEntity.status(400)
                    .body(Result.<Void>builder()
                            .code(400)
                            .message("删除失败：" + e.getMessage())
                            .data(null)
                            .build());
        }
    }
}
