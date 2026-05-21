package com.example.d1.service;

import com.example.d1.entity.FileInfo;
import com.example.d1.entity.Folder;
import com.example.d1.entity.Share;
import com.example.d1.entity.Users;
import com.example.d1.repository.FileInfoRepository;
import com.example.d1.repository.FolderRepository;
import com.example.d1.repository.ShareRepository;
import com.example.d1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ShareService {

    @Autowired
    private ShareRepository shareRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Autowired
    private FolderRepository folderRepository;

    /**
     * 创建文件分享
     */
    @Transactional
    public Share createShare(String email, Long fileId, Integer shareType, Integer expireDays) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 验证文件或文件夹是否存在且属于当前用户
        if (shareType == 1) { // 文件
            FileInfo file = fileInfoRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("文件不存在"));
            if (file.getStatus() != 1) {
                throw new RuntimeException("文件已删除");
            }
        } else if (shareType == 2) { // 文件夹
            Folder folder = folderRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("文件夹不存在"));
        } else {
            throw new RuntimeException("分享类型错误");
        }

        // 生成6位随机分享码
        String shareCode = generateShareCode();

        // 设置过期时间
        Date expireTime = null;
        if (expireDays != null && expireDays > 0) {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_MONTH, expireDays);
            expireTime = calendar.getTime();
        }else if (expireDays == 0) {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_MONTH, 9999);
            expireTime = calendar.getTime();
        }

        // 创建分享记录
        Share share = new Share();
        share.setShareCode(shareCode);
        share.setFileId(fileId);
        share.setShareType(shareType);
        share.setUserId(user.getUserId());
        share.setExpireTime(expireTime);
        share.setCreateTime(new Date());
        share.setUpdateTime(new Date());

        return shareRepository.save(share);
    }

    /**
     * 生成6位随机分享码
     */
    private String generateShareCode() {
        String chars = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        Random random = new Random();
        StringBuilder code = new StringBuilder();

        for (int i = 0; i < 6; i++) {
            code.append(chars.charAt(random.nextInt(chars.length())));
        }

        // 检查分享码是否已存在
        if (shareRepository.findByShareCode(code.toString()).isPresent()) {
            return generateShareCode(); // 递归生成新的分享码
        }

        return code.toString();
    }

    /**
     * 获取用户所有分享
     */
    public List<Map<String, Object>> getUserShares(String email) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        List<Share> shares = shareRepository.findByUserId(user.getUserId());
        List<Map<String, Object>> result = new ArrayList<>();

        for (Share share : shares) {
            Map<String, Object> shareMap = new HashMap<>();
            shareMap.put("shareId", share.getShareId());
            shareMap.put("shareCode", share.getShareCode());
            shareMap.put("shareType", share.getShareType());
            shareMap.put("createTime", share.getCreateTime());
            shareMap.put("expireTime", share.getExpireTime());

            // 添加文件或文件夹信息
            if (share.getShareType() == 1) { // 文件
                FileInfo file = fileInfoRepository.findById(share.getFileId()).orElse(null);
                if (file != null) {
                    shareMap.put("fileName", file.getFileName());
                    shareMap.put("fileSize", file.getFileSize());
                }
            } else if (share.getShareType() == 2) { // 文件夹
                Folder folder = folderRepository.findById(share.getFileId()).orElse(null);
                if (folder != null) {
                    shareMap.put("fileName", folder.getFolderName());
                }
            }

            result.add(shareMap);
        }

        return result;
    }

    /**
     * 取消文件分享
     */
    @Transactional
    public void cancelShare(String email, Long shareId) {
        Users user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        Share share = shareRepository.findById(shareId)
                .orElseThrow(() -> new RuntimeException("分享记录不存在"));

        // 检查权限
        if (!share.getUserId().equals(user.getUserId())) {
            throw new RuntimeException("没有权限取消此分享");
        }

        shareRepository.delete(share);
    }

    /**
     * 根据分享码获取分享信息
     */
    public Map<String, Object> getShareByCode(String shareCode) {
        // 根据分享码查询分享记录
        Share share = shareRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new RuntimeException("分享不存在或已过期"));

        // 检查是否过期
        if (share.getExpireTime() != null && new Date().after(share.getExpireTime())) {
            throw new RuntimeException("分享已过期");
        }

        Map<String, Object> shareMap = new HashMap<>();
        shareMap.put("shareId", share.getShareId());
        shareMap.put("shareCode", share.getShareCode());
        shareMap.put("shareType", share.getShareType());
        shareMap.put("createTime", share.getCreateTime());
        shareMap.put("expireTime", share.getExpireTime());

        // 添加文件或文件夹信息
        if (share.getShareType() == 1) { // 文件
            FileInfo file = fileInfoRepository.findById(share.getFileId())
                    .orElseThrow(() -> new RuntimeException("分享的文件不存在"));

            if (file.getStatus() != 1) {
                throw new RuntimeException("分享的文件已删除");
            }

            shareMap.put("fileName", file.getFileName());
            shareMap.put("fileId", file.getFileId());
            shareMap.put("fileSize", file.getFileSize());
            shareMap.put("fileType", file.getFileType());
        } else if (share.getShareType() == 2) { // 文件夹
            Folder folder = folderRepository.findById(share.getFileId())
                    .orElseThrow(() -> new RuntimeException("分享的文件夹不存在"));

            shareMap.put("fileName", folder.getFolderName());
        }

        // 添加分享者信息（可选）
        Users user = userRepository.findById(share.getUserId()).orElse(null);
        if (user != null) {
            shareMap.put("shareUserName", user.getNickName());
        }

        return shareMap;
    }

    /**
     * 保存他人分享的文件到当前用户的网盘
     */
    @Transactional
    public void saveShareToUser(String email, String shareCode, Long targetFolderId) {
        Map<String, Object> shareInfo = getShareByCode(shareCode);
        Users currentUser = userRepository.findByEmail(email);
        if (currentUser == null) {
            throw new RuntimeException("用户不存在");
        }

        Integer shareType = (Integer) shareInfo.get("shareType");
        if (shareType == null || shareType != 1) {
            throw new RuntimeException("仅支持保存分享的文件");
        }

        Long fileId = (Long) shareInfo.get("fileId");
        FileInfo originalFile = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        // 创建新的文件记录，指向同一物理文件
        FileInfo newFile = new FileInfo();
        newFile.setUserId(currentUser.getUserId());
        newFile.setFolderId(targetFolderId != null ? targetFolderId : 0L);
        newFile.setFileName(originalFile.getFileName());
        newFile.setFileSize(originalFile.getFileSize());
        newFile.setFileMd5(originalFile.getFileMd5());
        newFile.setFilePath(originalFile.getFilePath()); // 复用物理路径
        newFile.setFileType(originalFile.getFileType());
        newFile.setStatus(1);
        fileInfoRepository.save(newFile);
    }
}