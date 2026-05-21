package com.example.d1.controller;

import com.example.d1.chord.ChordStorageService;
import com.example.d1.common.Result;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.d1.service.UserAccessService;
import com.example.d1.util.JwtUtil;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserAccessController {
    @Autowired UserAccessService userAccessService;
    @Autowired private JwtUtil jwtUtil;

    @Autowired(required = false)
    private ChordStorageService chordStorage;

    @RequestMapping("/login")
    public Result login(@RequestBody Map<String, String> enter) {
        try {
            Object data = userAccessService.login(enter);
            // 在登录响应中加入Chord环信息
            Map<String, Object> enriched = new HashMap<>();
            if (data instanceof Map) {
                enriched.putAll((Map<String, Object>) data);
            } else {
                enriched.put("user", data);
            }
            if (chordStorage != null && chordStorage.getLocalAddress() != null) {
                enriched.put("chordNode", chordStorage.getLocalAddress().toString());
                enriched.put("chordPort", chordStorage.getRingStatus().get("port"));
                enriched.put("chordId", chordStorage.getRingStatus().get("localId"));
                enriched.put("chordDistributed", chordStorage.isDistributedMode());
            }
            return Result.success(enriched);
        } catch (Exception e) {
            return Result.error("登录失败：" + e.getMessage());
        }
    }

    @RequestMapping("/logout")
    public Result logout(@RequestHeader("Authorization") String authorizationHeader) {
        try {
            if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer "))
                return Result.error(400, "无效的token格式");
            jwtUtil.extractUsername(authorizationHeader.substring(7));
            return Result.success("退出成功");
        } catch (Exception e) {
            return Result.success("退出成功");
        }
    }
}