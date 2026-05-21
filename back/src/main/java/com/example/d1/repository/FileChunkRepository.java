package com.example.d1.repository;

import com.example.d1.entity.FileChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileChunkRepository extends JpaRepository<FileChunk, Long> {
    Optional<FileChunk> findByFileMd5AndChunkIndex(String fileMd5, Integer chunkIndex);

    List<FileChunk> findAllByFileMd5(String fileMd5);

    int deleteByFileMd5(String fileMd5);
}
