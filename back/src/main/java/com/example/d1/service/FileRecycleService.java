package com.example.d1.service;

import com.example.d1.entity.FileInfo;
import com.example.d1.entity.FileRecycle;
import com.example.d1.entity.Users;
import com.example.d1.repository.FileInfoRepository;
import com.example.d1.repository.FileRecycleRepository;
import com.example.d1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FileRecycleService {

    @Autowired
    private FileRecycleRepository fileRecycleRepository;

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileUploadService fileUploadService;

    @Value("${file.storage.root-path}")
    private String rootPath;

    // 获取用户回收站文件
    public List<Map<String, Object>> getRecycleFiles(String email) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        List<FileInfo> deletedFiles = fileInfoRepository.findByUserIdAndStatus(user.getUserId(), 0);
        List<Map<String, Object>> result = new ArrayList<>();

        for (FileInfo file : deletedFiles) {
            FileRecycle recycle = fileRecycleRepository.findByFileId(file.getFileId())
                    .orElseThrow(() -> new RuntimeException("回收站记录不存在"));

            Map<String, Object> fileMap = new HashMap<>();
            fileMap.put("fileId", file.getFileId());
            fileMap.put("fileName", file.getFileName());
            fileMap.put("fileSize", file.getFileSize());
            fileMap.put("fileType", file.getFileType());
            fileMap.put("deleteTime", recycle.getDeleteTime());

            result.add(fileMap);
        }

        return result;
    }

    // 恢复回收站文件
    @Transactional
    public void restoreFile(String email, Long fileId) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        FileInfo file = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        // 检查文件所有权
        if (!file.getUserId().equals(user.getUserId())) {
            throw new RuntimeException("没有权限操作此文件");
        }

        // 恢复文件状态
        file.setStatus(1);
        fileInfoRepository.save(file);

        // 删除回收站记录
        fileRecycleRepository.deleteByFileId(fileId);
    }

    // 彻底删除回收站文件
    @Transactional
    public void deleteFromRecycle(String email, Long fileId) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        FileInfo file = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        // 检查文件所有权
        if (!file.getUserId().equals(user.getUserId())) {
            throw new RuntimeException("没有权限操作此文件");
        }

        // 删除物理文件
        String filePath = rootPath + File.separator + file.getFilePath();
        File physicalFile = new File(filePath);
        if (physicalFile.exists()) {
            physicalFile.delete();
        }

        // 删除文件记录和回收站记录
        fileInfoRepository.delete(file);
        fileRecycleRepository.deleteByFileId(fileId);
    }
}