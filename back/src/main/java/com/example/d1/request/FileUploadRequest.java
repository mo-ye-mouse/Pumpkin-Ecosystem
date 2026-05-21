package com.example.d1.request;

import lombok.Data;

@Data
public class FileUploadRequest {
    private Long userId;
    private Long folderId;
    private String fileName;
    private Long fileSize;
    private String fileMd5;
    private String fileType;
    private int totalChunks; // 总分片数
}
