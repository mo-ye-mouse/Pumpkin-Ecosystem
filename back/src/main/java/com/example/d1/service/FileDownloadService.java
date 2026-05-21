package com.example.d1.service;

import com.example.d1.entity.FileInfo;
import com.example.d1.repository.FileInfoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class FileDownloadService {

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Value("${file.storage.root-path}")
    private String rootPath;

    // 存储下载任务状态，用于支持取消下载
    private final Map<String, Boolean> downloadStatus = new ConcurrentHashMap<>();

    /**
     * 下载文件
     */
    public Resource downloadFile(String fileId) {
        // 查询文件信息
        FileInfo fileInfo = fileInfoRepository.findById(Long.valueOf(fileId))
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        // 标记下载开始
        downloadStatus.put(fileId, true);

        // 获取文件存储路径
        Path filePath = Paths.get(rootPath, "files", fileInfo.getFileMd5());

        return new FileSystemResource(filePath) {
            @Override
            public InputStream getInputStream() throws IOException {
                return new FilterInputStream(super.getInputStream()) {
                    @Override
                    public int read(byte[] b, int off, int len) throws IOException {
                        // 检查是否已取消下载
                        if (Boolean.FALSE.equals(downloadStatus.get(fileId))) {
                            close();
                            throw new IOException("下载已取消");
                        }
                        return super.read(b, off, len);
                    }

                    @Override
                    public void close() throws IOException {
                        super.close();
                        downloadStatus.remove(fileId); // 清理状态
                    }
                };
            }
        };
    }

    /**
     * 记录下载路径（可选）
     */
    public void logDownloadPath(String fileId, String localPath) {
        // 可以将用户期望的下载路径记录到日志或数据库
        System.out.println("File " + fileId + " download path requested: " + localPath);
    }

    /**
     * 取消下载
     */
    public void cancelDownload(String fileId) {
        downloadStatus.put(fileId, false);
    }
}