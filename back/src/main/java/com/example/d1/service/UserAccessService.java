package com.example.d1.service;

import com.example.d1.entity.Users;
import com.example.d1.repository.UserRepository;
import com.example.d1.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class UserAccessService {
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    // 注入JwtUtil
    @Autowired
    public UserAccessService(UserRepository userRepository, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }

    public String login(Map<String, String> enter) {
        String email = enter.get("username");
        String inputPassword = enter.get("password");

        // 1. 校验邮箱不能为空
        if (email == null || email.isEmpty()) {
            return "邮箱不能为空";
        }

        // 2. 校验密码不为空
        if (inputPassword == null || inputPassword.isEmpty()) {
            return "密码不能为空";
        }

        // 3. 根据邮箱查询用户
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            return "账号不存在";
        }

        // 4. 验证密码（注意：实际项目中应该使用加密存储和验证）
        if (user.getPassword().equals(inputPassword)) {
            // 密码验证成功，生成JWT令牌
            String token = jwtUtil.generateToken(email);

            // 返回包含token和用户信息的JSON字符串
            return "{\"status\":\"success\", \"message\":\"登录成功\", \"token\":\"" + token + "\", \"userId\":" + user.getUserId() + ", \"username\":\"" + user.getNickName() + "\"}";
        } else {
            return "{\"status\":\"error\", \"message\":\"密码错误\"}";
        }
    }
}
