package com.example.d1.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Map;
import com.example.d1.common.Result;
import com.example.d1.service.EmailPassService;

@RestController
@RequestMapping("/api/user/register")
public class EmailPassController {
    @Autowired
    private EmailPassService emailService;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @PostMapping("/send")
    public Result sendVerificationCode(@RequestBody Map<String, String> request) {
        // 获取用户输入的邮箱
        String email = request.get("email");

        // 验证邮箱格式（简单验证）
        if (email == null || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            return Result.builder()
                    .code(400)
                    .message("请输入有效的邮箱地址")
                    .data(null)
                    .build();
        }

        // 调用服务发送验证码
        try {
            emailService.sendVerificationCode(email);
            return Result.builder()
                    .code(200)
                    .message("验证码已发送成功")
                    .data("验证码已发送至您的邮箱，请注意查收（有效期5分钟）")
                    .build();
        } catch (Exception e) {
            return Result.builder()
                    .code(500)
                    .message("发送验证码失败")
                    .data(e.getMessage())
                    .build();
        }
    }

    @PostMapping("/verify")
    public Result verifyVerificationCode(@RequestBody Map<String, String> request) {
        String code = request.get("code");
        String email = request.get("email");

        // 从Redis中获取验证码
        String redisKey = "email:code:" + email;
        String redisCode = redisTemplate.opsForValue().get(redisKey);

        // 验证验证码
        if (redisCode == null || !redisCode.equals(code)) {
            return Result.builder()
                    .code(400)
                    .message("验证失败")
                    .data("验证码错误或已过期")
                    .build();
        }
        redisTemplate.delete(redisKey);

        // 调用服务完成注册
        try {
            emailService.registerUser(request);
            return Result.builder()
                    .code(200)
                    .message("注册成功")
                    .data(null)
                    .build();
        } catch (Exception e) {
            return Result.builder()
                    .code(500)
                    .message("注册失败")
                    .data(e.getMessage())
                    .build();
        }
    }
}
