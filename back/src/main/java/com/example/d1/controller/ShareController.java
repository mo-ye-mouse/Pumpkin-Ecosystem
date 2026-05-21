package com.example.d1.controller;

import com.example.d1.common.Result;
import com.example.d1.entity.Share;
import com.example.d1.service.ShareService;
import com.example.d1.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shares")
public class ShareController {

    @Autowired
    private ShareService shareService;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/create")
    public ResponseEntity<Result<Share>> createShare(
            @RequestHeader("Authorization") String authorizationHeader,
            @RequestBody Map<String, Object> request) {
        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        Long id = Long.parseLong(request.get("shareId").toString());
        Integer shareType = Integer.parseInt(request.get("shareType").toString());
        Integer expireDays = request.get("expireDays") != null ?
                Integer.parseInt(request.get("expireDays").toString()) : null;
        Share share = shareService.createShare(email, id, shareType, expireDays);
        return ResponseEntity.ok(Result.<Share>builder().code(200).message("文件分享成功").data(share).build());
    }

    @GetMapping("/my")
    public ResponseEntity<Result<List<Map<String, Object>>>> getUserShares(
            @RequestHeader("Authorization") String authorizationHeader) {
        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        List<Map<String, Object>> shares = shareService.getUserShares(email);
        return ResponseEntity.ok(Result.<List<Map<String, Object>>>builder().code(200).message("获取成功").data(shares).build());
    }

    @PostMapping("/cancel/{shareId}")
    public ResponseEntity<Result<Void>> cancelShare(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable Long shareId) {
        String token = authorizationHeader.substring(7);
        String email = jwtUtil.extractUsername(token);
        shareService.cancelShare(email, shareId);
        return ResponseEntity.ok(Result.<Void>builder().code(200).message("取消分享成功").data(null).build());
    }

    @GetMapping("/code/{shareCode}")
    public ResponseEntity<Result<Map<String, Object>>> getShareByCode(@PathVariable String shareCode) {
        try {
            Map<String, Object> shareInfo = shareService.getShareByCode(shareCode);
            return ResponseEntity.ok(Result.<Map<String, Object>>builder().code(200).message("查询成功").data(shareInfo).build());
        } catch (RuntimeException e) {
            return ResponseEntity.ok(Result.<Map<String, Object>>builder().code(404).message(e.getMessage()).data(null).build());
        } catch (Exception e) {
            return ResponseEntity.ok(Result.<Map<String, Object>>builder().code(500).message("查询失败：" + e.getMessage()).data(null).build());
        }
    }

    /**
     * 保存他人分享的文件到我的网盘
     */
    @PostMapping("/save/{shareCode}")
    public ResponseEntity<Result<Void>> saveShareToMyDisk(
            @RequestHeader("Authorization") String authorizationHeader,
            @PathVariable String shareCode,
            @RequestBody(required = false) Map<String, Object> body) {
        try {
            String token = authorizationHeader.substring(7);
            String email = jwtUtil.extractUsername(token);
            Long targetFolderId = body != null && body.containsKey("folderId")
                    ? Long.parseLong(body.get("folderId").toString()) : null;
            shareService.saveShareToUser(email, shareCode, targetFolderId);
            return ResponseEntity.ok(Result.<Void>builder().code(200).message("保存成功").data(null).build());
        } catch (Exception e) {
            return ResponseEntity.ok(Result.<Void>builder().code(500).message("保存失败：" + e.getMessage()).data(null).build());
        }
    }
}
