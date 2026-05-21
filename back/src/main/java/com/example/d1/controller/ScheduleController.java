package com.example.d1.controller;

import com.example.d1.common.Result;
import org.springframework.web.bind.annotation.*;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 课表控制器
 *
 * 委托给独立的 CAS 登录代理服务 (cas-server.mjs, 端口 8081) 完成
 * 校园网登录和课表爬取，避免直接在 Java 中管理浏览器进程。
 */
@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    private static final String CAS_SERVER_URL = "http://localhost:8081/api/schedule";

    @PostMapping("/login")
    public Result login(@RequestBody Map<String, String> req) {
        try {
            String json = String.format(
                "{\"username\":\"%s\",\"password\":\"%s\",\"service\":\"%s\"}",
                req.get("username"),
                req.get("password"),
                req.getOrDefault("service", "https://cas.usc.edu.cn/lyuapServer/login")
            );

            URL url = new URL(CAS_SERVER_URL + "/login");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(180000);
            conn.setReadTimeout(180000);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            int status = conn.getResponseCode();
            String responseBody = new String(
                (status == 200 ? conn.getInputStream() : conn.getErrorStream()).readAllBytes(),
                StandardCharsets.UTF_8
            );

            // 直接透传 cas-server.mjs 的响应
            return Result.success(responseBody);

        } catch (Exception e) {
            return Result.error("登录失败: " + e.getMessage());
        }
    }

    @PostMapping("/scrape")
    public Result scrapeSchedule(@RequestBody Map<String, String> req) {
        return Result.error("请使用 /api/schedule/login 完成登录+爬取");
    }
}
