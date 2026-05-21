package com.example.d1.repository;

import com.example.d1.entity.FileRecycle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FileRecycleRepository extends JpaRepository<FileRecycle, Long> {
    // 根据文件ID查询回收站记录
    Optional<FileRecycle> findByFileId(Long fileId);

    // 删除回收站记录
    void deleteByFileId(Long fileId);
}