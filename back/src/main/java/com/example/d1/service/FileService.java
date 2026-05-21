package com.example.d1.service;

import com.example.d1.entity.FileInfo;
import com.example.d1.entity.Users;
import com.example.d1.repository.FileInfoRepository;
import com.example.d1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.example.d1.entity.FileRecycle;
import com.example.d1.repository.FileRecycleRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Service
public class FileService {

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileRecycleRepository fileRecycleRepository;

    /**
     * 将文件移至回收站
     * 1. 更新文件状态为禁用（0）
     * 2. 添加记录到回收站数据库
     */
    @Transactional
    public void moveToRecycle(String email, Long fileId) {
        // 1. 验证用户
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 2. 验证文件
        FileInfo file = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        // 3. 验证权限
        if (!file.getUserId().equals(user.getUserId())) {
            throw new RuntimeException("没有操作权限");
        }

        // 4. 检查文件状态（避免重复删除）
        if (file.getStatus() == 0) {
            throw new RuntimeException("文件已在回收站中");
        }

        // 5. 更新文件状态为禁用
        file.setStatus(0);
        fileInfoRepository.save(file);

        // 6. 添加到回收站记录
        FileRecycle recycle = new FileRecycle();
        recycle.setFileId(fileId);
        recycle.setDeleteTime(new Date()); // 设置当前删除时间
        fileRecycleRepository.save(recycle);
    }

    /**
     * 根据文件夹ID获取文件列表
     */
    public List<FileInfo> getFilesByFolder(String email, Long folderId) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        return fileInfoRepository.findByUserIdAndFolderIdAndStatus(user.getUserId(), folderId, 1);
    }

    /**
     * 获取用户所有文件
     */
    public List<FileInfo> getAllFiles(String email) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        return fileInfoRepository.findByUserIdAndStatus(user.getUserId(), 1);
    }
}