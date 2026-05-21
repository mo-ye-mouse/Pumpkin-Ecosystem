package com.example.d1.controller;

import com.example.d1.common.Result;
import com.example.d1.entity.Users;
import com.example.d1.service.UserService;
import com.example.d1.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 更新用户头像
     */
    @PostMapping("/avatar")
    public ResponseEntity<Result<String>> updateAvatar(
            @RequestHeader("Authorization") String authorizationHeader,
            @RequestParam("file") MultipartFile file) throws IOException {

        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        String avatarUrl = userService.updateAvatar(email, file);

        return ResponseEntity.ok(Result.<String>builder()
                .code(200)
                .message("头像更新成功")
                .data(avatarUrl)
                .build());
    }

    /**
     * 获取用户空间使用情况
     */
    @GetMapping("/space")
    public ResponseEntity<Result<Map<String, Long>>> getUserSpace(
            @RequestHeader("Authorization") String authorizationHeader) {

        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        Map<String, Long> spaceInfo = userService.getUserSpaceInfo(email);

        return ResponseEntity.ok(Result.<Map<String, Long>>builder()
                .code(200)
                .message("获取空间信息成功")
                .data(spaceInfo)
                .build());
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/info")
    public ResponseEntity<Result<Users>> getUserInfo(
            @RequestHeader("Authorization") String authorizationHeader) {

        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        Users user = userService.getUserByEmail(email);

        return ResponseEntity.ok(Result.<Users>builder()
                .code(200)
                .message("获取用户信息成功")
                .data(user)
                .build());
    }
}
