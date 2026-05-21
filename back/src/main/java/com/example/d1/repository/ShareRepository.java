package com.example.d1.repository;

import com.example.d1.entity.Share;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShareRepository extends JpaRepository<Share, Long> {
    // 根据分享码查询
    Optional<Share> findByShareCode(String shareCode);

    // 根据用户ID查询分享记录
    List<Share> findByUserId(Long userId);
}
