package com.example.d1.repository;

import com.example.d1.entity.SysConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SysConfigRepository extends JpaRepository<SysConfig, String> {
    // 根据配置键查询配置值
    SysConfig findByConfigKey(String configKey);
}
