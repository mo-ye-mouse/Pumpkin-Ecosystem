package com.example.d1.controller;

import com.example.d1.entity.FileInfo;
import com.example.d1.repository.FileInfoRepository;
import com.example.d1.service.FileDownloadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@RestController
@RequestMapping("/api/files")
public class FileDownloadController {

    @Autowired
    private FileDownloadService fileDownloadService;

    @Autowired
    private FileInfoRepository fileInfoRepository;

    /**
     * 下载文件
     * @param fileId 文件ID
     * @param request HTTP请求
     * @return 文件流响应
     */
    @GetMapping("/{fileId}/download")
    public ResponseEntity<Resource> downloadFile(
            @PathVariable String fileId,
            HttpServletRequest request) {

        // 获取文件资源
        Resource resource = fileDownloadService.downloadFile(fileId);

        // 获取文件名并编码
        Long fileIdLong;
        try {
            fileIdLong = Long.valueOf(fileId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(null);
        }
        Optional<FileInfo> fileInfo = fileInfoRepository.findById(fileIdLong);
        String fileName = fileInfo.map(FileInfo::getFileName).orElse(fileId);
        String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8);

        // 获取文件MIME类型
        String contentType = null;
        try {
            contentType = request.getServletContext().getMimeType(resource.getFile().getAbsolutePath());
        } catch (Exception ex) {
            // 无法确定MIME类型时使用默认值
        }
        if (contentType == null) {
            contentType = "application/octet-stream";
        }

        try {
            return ResponseEntity.ok()
                    .contentType(org.springframework.http.MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + encodedFileName + "\"; filename*=UTF-8''" + encodedFileName)
                    .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(resource.contentLength()))
                    .body(resource);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 取消下载
     */
    @PostMapping("/{fileId}/cancel-download")
    public ResponseEntity<Void> cancelDownload(@PathVariable String fileId) {
        fileDownloadService.cancelDownload(fileId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{fileId}/preview")
    public ResponseEntity<Resource> previewFile(
            @PathVariable String fileId) {

        Resource resource = fileDownloadService.downloadFile(fileId);

        Long fileIdLong = Long.valueOf(fileId);
        Optional<FileInfo> fileInfo = fileInfoRepository.findById(fileIdLong);
        String fileName = fileInfo.map(FileInfo::getFileName).orElse(fileId);
        String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8);

        // Detect Content-Type from original filename, not from stored file path
        String ext = "";
        int dotIndex = fileName.lastIndexOf(".");
        if (dotIndex > 0) {
            ext = fileName.substring(dotIndex + 1).toLowerCase();
        }
        String contentType = getMimeTypeByExtension(ext);
        if (contentType == null) {
            contentType = "application/octet-stream";
        }

        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + encodedFileName + "\"; filename*=UTF-8''" + encodedFileName)
                .body(resource);
    }

    private String getMimeTypeByExtension(String ext) {
        if (ext == null || ext.isEmpty()) return null;
        switch (ext) {
            case "pdf": return "application/pdf";
            case "jpg": case "jpeg": return "image/jpeg";
            case "png": return "image/png";
            case "gif": return "image/gif";
            case "bmp": return "image/bmp";
            case "svg": return "image/svg+xml";
            case "webp": return "image/webp";
            case "ico": return "image/x-icon";
            case "tiff": case "tif": return "image/tiff";
            case "avif": return "image/avif";
            case "mp4": return "video/mp4";
            case "webm": return "video/webm";
            case "avi": return "video/x-msvideo";
            case "mkv": return "video/x-matroska";
            case "mov": return "video/quicktime";
            case "wmv": return "video/x-ms-wmv";
            case "flv": return "video/x-flv";
            case "mp3": return "audio/mpeg";
            case "wav": return "audio/wav";
            case "ogg": return "audio/ogg";
            case "flac": return "audio/flac";
            case "aac": return "audio/aac";
            case "m4a": return "audio/mp4";
            case "wma": return "audio/x-ms-wma";
            case "opus": return "audio/opus";
            case "txt": return "text/plain; charset=UTF-8";
            case "html": case "htm": return "text/html; charset=UTF-8";
            case "css": return "text/css; charset=UTF-8";
            case "js": return "application/javascript; charset=UTF-8";
            case "json": return "application/json; charset=UTF-8";
            case "xml": return "application/xml; charset=UTF-8";
            case "csv": return "text/csv; charset=UTF-8";
            case "md": return "text/markdown; charset=UTF-8";
            case "yml": case "yaml": return "text/yaml; charset=UTF-8";
            default: return null;
        }
    }
}