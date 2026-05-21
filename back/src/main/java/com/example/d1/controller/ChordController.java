package com.example.d1.controller;

import com.example.d1.chord.ChordStorageService;
import com.example.d1.common.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Chord 分布式网盘 REST 控制器
 */
@RestController
@RequestMapping("/api/chord")
public class ChordController {

    @Autowired(required = false)
    private ChordStorageService chordStorage;

    @GetMapping("/status")
    public Result getStatus() {
        if (chordStorage == null || !chordStorage.isDistributedMode()) {
            return Result.success(Map.of("distributedMode", false, "message", "Chord 分布式模式未启用"));
        }
        return Result.success(chordStorage.getRingStatus());
    }

    @PostMapping("/store")
    public Result storeFile(@RequestParam String fileId, @RequestBody byte[] data) {
        boolean ok = chordStorage.storeFile(fileId, data);
        return ok ? Result.success(Map.of("stored", true)) : Result.error("存储失败");
    }

    @GetMapping("/locate")
    public Result locateFile(@RequestParam String fileId) {
        var addr = chordStorage.locateFile(fileId);
        if (addr == null) return Result.error("节点不可用");
        return Result.success(Map.of(
            "fileId", fileId,
            "responsibleNode", addr.toString(),
            "isLocal", addr.equals(chordStorage.getLocalAddress())
        ));
    }

    @GetMapping("/files")
    public Result listLocalFiles() {
        return Result.success(Map.of("files", chordStorage.listLocalFiles()));
    }
}
