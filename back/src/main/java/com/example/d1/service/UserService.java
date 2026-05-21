package com.example.d1.service;

import com.example.d1.entity.FileInfo;
import com.example.d1.entity.Users;
import com.example.d1.repository.FileInfoRepository;
import com.example.d1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Value("${file.storage.root-path}")
    private String rootPath;

    @Value("${file.avatar.path}")
    private String avatarPath;
    /**
     * 更新用户头像
     */
    @Transactional
    public String updateAvatar(String email, MultipartFile file) throws IOException {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 创建头像存储目录
        String avatarDir = rootPath + File.separator + avatarPath;
        File dir = new File(avatarDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String fileName = UUID.randomUUID().toString() + extension;
        String filePath = avatarDir + File.separator + fileName;

        // 保存文件
        file.transferTo(new File(filePath));

        // 更新用户头像URL
        String avatarUrl = avatarPath + "/" + fileName;
        user.setAvatar(avatarUrl);
        userRepository.save(user);

        return avatarUrl;
    }

    /**
     * 获取用户空间使用信息
     */
    public Map<String, Long> getUserSpaceInfo(String email) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 查询用户所有文件大小总和
        List<FileInfo> fileInfos = fileInfoRepository.findByUserIdAndStatus(user.getUserId(), 1);
        long usedSpace = fileInfos.stream().mapToLong(FileInfo::getFileSize).sum();

        Map<String, Long> spaceInfo = new HashMap<>();
        spaceInfo.put("totalSpace", user.getTotalSpace());
        spaceInfo.put("usedSpace", usedSpace);
        spaceInfo.put("remainingSpace", user.getTotalSpace() - usedSpace);

        // 更新用户已用空间
        user.setUsedSpace(usedSpace);
        userRepository.save(user);

        return spaceInfo;
    }

    /**
     * 根据邮箱获取用户信息
     */
    public Users getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }
}