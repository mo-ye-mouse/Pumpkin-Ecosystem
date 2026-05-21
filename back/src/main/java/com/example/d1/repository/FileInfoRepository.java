package com.example.d1.repository;

import com.example.d1.entity.FileInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileInfoRepository extends JpaRepository<FileInfo, Long> {
    Optional<FileInfo> findByFileMd5AndStatus(String fileMd5, Integer status);

    List<FileInfo> findByUserIdAndFolderIdAndStatus(Long userId, Long folderId, Integer status);

    List<FileInfo> findByUserIdAndStatus(Long userId, Integer status);
    Optional<FileInfo> findByUserIdAndFolderIdAndFileName(Long userId, Long folderId, String fileName);
}
