package com.example.d1.common;

import com.example.d1.entity.FileInfo;
import lombok.Data;

@Data
public class CheckResult {
    private boolean canUpload; // 是否需要上传
    private boolean canFastUpload; // 是否可以秒传
    private FileInfo fileInfo; // 秒传时返回的文件信息
    private Integer[] uploadedChunks; // 已上传的分片索引
}
