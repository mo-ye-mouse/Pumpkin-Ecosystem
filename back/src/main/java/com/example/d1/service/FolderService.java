package com.example.d1.service;

import com.example.d1.entity.FileInfo;
import com.example.d1.entity.Folder;
import com.example.d1.repository.UserRepository;
import com.example.d1.repository.FolderRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import com.example.d1.entity.Users;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FolderService {
    @Autowired
    private FolderRepository folderRepository;

    @Autowired
    private UserRepository userRepository;

    // 创建文件夹
    public Folder createFolder(String userName, String folderName, Long parentId) {
        // 获取当前用户ID
        // 验证参数
        if (folderName == null || folderName.trim().isEmpty()) {
            throw new IllegalArgumentException("文件夹名称不能为空");
        }
        if (parentId == null) {
            parentId = 0L; // 默认根目录
        }

        Long userId = getUserIdByUserName(userName);

        // 创建文件夹实体
        Folder folder = new Folder();
        folder.setUserId(userId);
        folder.setFolderName(folderName);
        folder.setParentId(parentId);
        folder.setCreateTime(LocalDateTime.now());
        folder.setUpdateTime(LocalDateTime.now());

        try {
            // 保存到数据库
            return folderRepository.save(folder);
        } catch (DataIntegrityViolationException e) {
            // 处理唯一约束冲突（同一用户同一父目录下文件夹名称重复）
            throw new RuntimeException("该目录下已存在同名文件夹", e);
        }
    }

    /**
     * 获取用户所有文件夹
     */
    public List<Folder> getAllFoldersByUserName(String userName) {
        Users user = userRepository.findByEmail(userName);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        System.out.println("查询用户ID：" + user.getUserId() + "，用户名（邮箱）：" + userName);
        List<Folder> folders = folderRepository.findByUserId(user.getUserId());
        // 新增日志：打印查询结果数量
        System.out.println("查询到的文件夹数量：" + folders.size());
        return folders;
    }

    /**
     * 根据父文件夹ID获取子文件夹
     */
    public List<Folder> getFoldersByParentId(String userName, Long parentId) {
        Users user = userRepository.findByEmail(userName);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        return folderRepository.findByUserIdAndParentId(user.getUserId(), parentId);
    }

    public Long getUserIdByUserName(String userName) {
        // 根据用户名查询用户实体
        Users user = userRepository.findByEmail(userName);
        if (user == null) {
            throw new RuntimeException("用户不存在：" + userName);
        }
        // 从用户实体中获取userId
        return user.getUserId();
    }

    // 删除文件夹
    @Transactional
    public void deleteFolder(String email, Long folderId) {
        // 1. 验证用户存在
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        Long userId = user.getUserId();

        // 2. 验证文件夹存在且属于该用户
        Folder folder = folderRepository.findByFolderIdAndUserId(folderId, userId)
                .orElseThrow(() -> new RuntimeException("文件夹不存在或没有权限删除"));

        // 3. 检查是否有子文件夹（可选：如果需要限制删除有子文件夹的目录）
        List<Folder> childFolders = folderRepository.findByUserIdAndParentId(userId, folderId);
        if (!childFolders.isEmpty()) {
            throw new RuntimeException("该文件夹包含子文件夹，请先删除子文件夹");
        }

        // 5. 执行删除
        folderRepository.deleteByFolderIdAndUserId(folderId, userId);
    }
}
