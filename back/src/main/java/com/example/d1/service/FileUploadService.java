package com.example.d1.service;

import com.example.d1.common.CheckResult;
import com.example.d1.entity.FileChunk;
import com.example.d1.entity.FileInfo;
import com.example.d1.entity.Users;
import com.example.d1.repository.FileChunkRepository;
import com.example.d1.repository.FileInfoRepository;
import com.example.d1.repository.UserRepository;
import com.example.d1.request.FileUploadRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class FileUploadService {

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Autowired
    private FileChunkRepository fileChunkRepository;

    @Autowired
    private UserRepository userRepository;

    // 配置文件中定义的文件存储根路径
    @Value("${file.storage.root-path}")
    private String rootPath;

    // 校验文件是否可以秒传或需要分片上传
    public CheckResult checkFileUpload(FileUploadRequest request) {
        CheckResult result = new CheckResult();

        // 检查是否已存在相同MD5且状态正常的文件
        Optional<FileInfo> existingFile = fileInfoRepository.findByFileMd5AndStatus(request.getFileMd5(), 1);
        if (existingFile.isPresent()) {
            // 已存在相同文件，可以秒传
            result.setCanUpload(false);
            result.setCanFastUpload(true);
            result.setFileInfo(existingFile.get());
            return result;
        }

        // 检查是否已有该文件的分片上传记录
        List<FileChunk> existingChunks = fileChunkRepository.findAllByFileMd5(request.getFileMd5());
        if (!existingChunks.isEmpty()) {
            // 已有部分分片，返回已上传的分片索引
            result.setCanUpload(true);
            result.setCanFastUpload(false);
            result.setUploadedChunks(existingChunks.stream()
                    .map(FileChunk::getChunkIndex)
                    .toArray(Integer[]::new));
        } else {
            // 全新文件，需要从头上传所有分片
            result.setCanUpload(true);
            result.setCanFastUpload(false);
            result.setUploadedChunks(new Integer[0]);
        }

        return result;
    }

    // 保存文件信息（用于秒传）
    @Transactional
    public FileInfo saveFileInfoForFastUpload(FileUploadRequest request) {
        // 查找已存在的文件，不存在就报错
        FileInfo existingFile = fileInfoRepository.findByFileMd5AndStatus(request.getFileMd5(), 1)
                .orElseThrow(() -> new RuntimeException("文件不存在，无法秒传"));

        // 秒传文件
        FileInfo newFile = new FileInfo();
        newFile.setUserId(request.getUserId());
        newFile.setFolderId(request.getFolderId());
        newFile.setFileName(request.getFileName());
        newFile.setFileSize(request.getFileSize());
        newFile.setFileMd5(request.getFileMd5());
        newFile.setFilePath(existingFile.getFilePath()); // 复用相同文件的路径
        newFile.setFileType(request.getFileType());
        newFile.setStatus(1);

        return fileInfoRepository.save(newFile);
    }

    // 上传文件分片
    @Transactional
    public FileChunk uploadChunk(MultipartFile chunkFile, String fileMd5, int chunkIndex, int chunkSize) throws IOException {
        // 检查分片是否已存在
        Optional<FileChunk> existingChunk = fileChunkRepository.findByFileMd5AndChunkIndex(fileMd5, chunkIndex);
        if (existingChunk.isPresent()) {
            return existingChunk.get();
        }

        // 创建分片存储目录
        String chunkDir = rootPath + File.separator + fileMd5;
        File dir = new File(chunkDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 保存分片文件
        String chunkPath = chunkDir + File.separator + chunkIndex;
        File destFile = new File(chunkPath);
        chunkFile.transferTo(destFile);

        // 保存分片信息到数据库
        FileChunk fileChunk = new FileChunk();
        fileChunk.setFileMd5(fileMd5);
        fileChunk.setChunkIndex(chunkIndex);
        fileChunk.setChunkSize(chunkSize);
        fileChunk.setChunkPath(fileMd5 + File.separator + chunkIndex); // 相对路径

        return fileChunkRepository.save(fileChunk);
    }

    // 合并分片并创建文件记录
    @Transactional
    public FileInfo mergeChunks(FileUploadRequest request) throws IOException {
        String fileMd5 = request.getFileMd5();
        int totalChunks = request.getTotalChunks();

        // 验证所有分片是否都已上传
        List<FileChunk> chunks = fileChunkRepository.findAllByFileMd5(fileMd5);
        if (chunks.size() != totalChunks) {
            throw new RuntimeException("分片不完整，无法合并");
        }

        List<FileChunk> oldChunks = fileChunkRepository.findAllByFileMd5(fileMd5);

        try {
            // 创建文件存储目录
            String fileDir = rootPath + File.separator + "files";
            File dir = new File(fileDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 合并分片文件（实际项目中需要实现文件合并逻辑）
            String fileName = request.getFileName();
            String md5name = request.getFileMd5();
            String filePath = fileDir + File.separator + md5name;
            mergeChunkFiles(chunks, filePath);

            // 创建文件记录,上传数据库
            FileInfo fileInfo = new FileInfo();
            fileInfo.setUserId(request.getUserId());
            fileInfo.setFolderId(request.getFolderId());
            fileInfo.setFileName(fileName);
            fileInfo.setFileSize(request.getFileSize());
            fileInfo.setFileMd5(fileMd5);
            fileInfo.setFilePath("files" + File.separator + fileName); // 相对路径
            fileInfo.setFileType(request.getFileType());
            fileInfo.setStatus(1);

            // 保存文件信息,删除分片记录,并返回文件信息
            FileInfo savedFile = fileInfoRepository.saveAndFlush(fileInfo);
            fileChunkRepository.deleteByFileMd5(fileMd5);

            return savedFile;
        }catch (Exception e) {
            // 合并失败时清理已上传的分片
            deleteChunkFiles(oldChunks);
            fileChunkRepository.deleteByFileMd5(fileMd5);
            throw e; // 重新抛出异常，让事务管理器捕获并回滚
        }
    }

    // 取消文件上传，清理已上传的分片和数据库记录
    @Transactional
    public void cancelUpload(String fileMd5) {
        // 1. 查询该文件的所有分片记录
        List<FileChunk> chunks = fileChunkRepository.findAllByFileMd5(fileMd5);

        if (!chunks.isEmpty()) {
            // 2. 删除所有分片文件
            String chunkDir = rootPath + File.separator + fileMd5;
            File dir = new File(chunkDir);

            if (dir.exists() && dir.isDirectory()) {
                deleteDirectory(dir);
            }

            // 3. 删除数据库中的分片记录
            fileChunkRepository.deleteByFileMd5(fileMd5);
        }
    }

    /**
     * 递归删除目录及其内容
     */
    private boolean deleteDirectory(File directory) {
        if (directory == null || !directory.exists()) {
            return false;
        }

        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }

        return directory.delete();
    }

    /**
     * 合并分片文件的具体实现
     */
    private void mergeChunkFiles(List<FileChunk> chunks, String targetFilePath) throws IOException {
        chunks.sort(Comparator.comparingInt(FileChunk::getChunkIndex));

        // 创建目标文件（若已存在，先删除旧文件避免内容叠加）
        File targetFile = new File(targetFilePath);
        // 确保目标文件的父目录存在（防止路径不存在导致创建失败）
        File parentDir = targetFile.getParentFile();
        if (!parentDir.exists()) {
            parentDir.mkdirs();
        }
        // 若目标文件已存在，删除旧文件（避免合并时追加到旧文件末尾）
        if (targetFile.exists()) {
            boolean deleteSuccess = targetFile.delete();
            if (!deleteSuccess) {
                throw new IOException("合并前删除旧文件失败：" + targetFilePath + "（文件可能被占用）");
            }
        }

        // 循环读取每个分片，写入目标文件（try-with-resources 自动关闭流，无需手动 close）
        // 用 FileOutputStream 打开目标文件，StandardOpenOption.CREATE 表示不存在则创建
        try (OutputStream targetOut = new BufferedOutputStream(
                Files.newOutputStream(targetFile.toPath(), StandardOpenOption.CREATE))) {

            // 遍历排序后的分片
            for (FileChunk chunk : chunks) {
                // 拼接分片的物理路径（根路径 + 分片相对路径）
                String chunkPhysicalPath = rootPath + File.separator + chunk.getChunkPath();
                File chunkFile = new File(chunkPhysicalPath);

                // 校验分片文件是否存在（防止数据库有记录但本地文件丢失）
                if (!chunkFile.exists()) {
                    throw new IOException("分片文件不存在，合并失败：" + chunkPhysicalPath
                            + "（分片序号：" + chunk.getChunkIndex() + "）");
                }

                // 校验分片文件大小是否匹配（防止分片损坏或被篡改）
                if (chunkFile.length() != chunk.getChunkSize()
                        && !(chunk.getChunkIndex() == chunks.size() - 1 && chunkFile.length() > 0)) {
                    // 特殊处理：最后一个分片可能小于预设分片大小（正常），其他分片必须等于预设大小
                    throw new IOException("分片文件大小不匹配，可能已损坏：" + chunkPhysicalPath
                            + "（预期：" + chunk.getChunkSize() + "字节，实际：" + chunkFile.length() + "字节）");
                }

                // 读取当前分片的字节流，写入目标文件
                try (InputStream chunkIn = new BufferedInputStream(Files.newInputStream(chunkFile.toPath()))) {
                    byte[] buffer = new byte[4096]; // 4KB 缓冲区（平衡性能和内存占用）
                    int bytesRead;
                    // 循环读取分片内容，直到读完（bytesRead = -1 表示读取结束）
                    while ((bytesRead = chunkIn.read(buffer)) != -1) {
                        targetOut.write(buffer, 0, bytesRead); // 写入目标文件（仅写入实际读取的字节数）
                    }
                    // 强制刷新缓冲区（确保当前分片内容完全写入磁盘，避免数据滞留）
                    targetOut.flush();
                }
            }
        } finally {
            if (targetFile.exists() && targetFile.length() > 0) {
                for (FileChunk chunk : chunks) {
                    String chunkPhysicalPath = rootPath + File.separator + chunk.getChunkPath();
                    File chunkFile = new File(chunkPhysicalPath);
                    if (chunkFile.exists()) {
                        boolean deleteSuccess = chunkFile.delete();
                        if (!deleteSuccess) {
                            // 仅打印警告，不抛出异常（避免因单个分片删除失败导致整体合并结果被否定）
                            System.err.println("合并后删除临时分片失败：" + chunkPhysicalPath + "（文件可能被占用）");
                        }
                    }
                }
                // 删除分片的父目录（若目录为空）
                String chunkParentDir = rootPath + File.separator + chunks.get(0).getFileMd5();
                File chunkDir = new File(chunkParentDir);
                if (chunkDir.exists() && chunkDir.listFiles().length == 0) {
                    chunkDir.delete();
                }
            }
        }
    }

    private void deleteChunkFiles(List<FileChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return;
        }

        String chunkParentDir = rootPath + File.separator + chunks.get(0).getFileMd5();
        File chunkDir = new File(chunkParentDir);
        deleteDirectory(chunkDir);
    }
}

