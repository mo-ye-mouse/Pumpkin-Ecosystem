package com.example.d1.repository;

import com.example.d1.entity.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FolderRepository extends JpaRepository<Folder, Long> {
    List<Folder> findByUserId(Long userId);

    List<Folder> findByUserIdAndParentId(Long userId, Long parentId);
    void deleteByFolderIdAndUserId(Long folderId, Long userId);

    Optional<Folder> findByFolderIdAndUserId(Long folderId, Long userId);
}
