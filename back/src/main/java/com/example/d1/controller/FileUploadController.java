package com.example.d1.controller;

import com.example.d1.common.CheckResult;
import com.example.d1.common.UploadResult;
import com.example.d1.entity.FileChunk;
import com.example.d1.entity.FileInfo;
import com.example.d1.request.FileUploadRequest;
import com.example.d1.service.FileUploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    @Autowired
    private FileUploadService fileUploadService;

    // 检查文件上传状态
    @PostMapping("/check")
    public ResponseEntity<UploadResult<CheckResult>> checkFile(@RequestBody FileUploadRequest request) {
        CheckResult result = fileUploadService.checkFileUpload(request);
        return ResponseEntity.ok(UploadResult.success(result));
    }

    // 秒传文件
    @PostMapping("/fast-upload")
    public ResponseEntity<UploadResult<FileInfo>> fastUpload(@RequestBody FileUploadRequest request) {
        FileInfo fileInfo = fileUploadService.saveFileInfoForFastUpload(request);
        return ResponseEntity.ok(UploadResult.success(fileInfo));
    }

    // 上传文件分片
    @PostMapping("/upload-chunk")
    public ResponseEntity<UploadResult<FileChunk>> uploadChunk(
            @RequestParam("file") MultipartFile chunkFile,
            @RequestParam("fileMd5") String fileMd5,
            @RequestParam("chunkIndex") int chunkIndex,
            @RequestParam("chunkSize") int chunkSize) throws IOException {

        FileChunk chunk = fileUploadService.uploadChunk(chunkFile, fileMd5, chunkIndex, chunkSize);
        return ResponseEntity.ok(UploadResult.success(chunk));
    }

    // 合并文件分片
    @PostMapping("/merge-chunks")
    public ResponseEntity<UploadResult<FileInfo>> mergeChunks(@RequestBody FileUploadRequest request) throws IOException {
        FileInfo fileInfo = fileUploadService.mergeChunks(request);
        return ResponseEntity.ok(UploadResult.success(fileInfo));
    }

    // 取消文件上传
    @PostMapping("/cancel-upload")
    public ResponseEntity<UploadResult<Void>> cancelUpload(@RequestParam String fileMd5) {
        fileUploadService.cancelUpload(fileMd5);
        return ResponseEntity.ok(UploadResult.success(null));
    }
}
