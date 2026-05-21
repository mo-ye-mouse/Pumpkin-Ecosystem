package com.example.d1.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "user") // 映射数据库表 user
@Data // Lombok 自动生成 getter/setter/toString 等
public class Users { // 类名改为单数，与表名语义一致

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId; // 主键，对应数据库 user_id

    @Column(name = "nick_name", length = 32, nullable = false)
    private String nickName; // 昵称，对应数据库 nick_name

    @Column(unique = true, nullable = false, length = 64)
    private String email; // 邮箱（唯一约束 + 非空）

    @Column(nullable = false, length = 64)
    private String password; // 密码（非空，实际应存储加密后的密文）

    @Column(name = "avatar")
    private String avatar; // 头像路径

    @Column(name = "total_space")
    private Long totalSpace; // 总空间（字节）

    @Column(name = "used_space")
    private Long usedSpace; // 已用空间（字节）

    @Column(name = "status", nullable = false)
    private Integer status = 1; // 状态：0-禁用，1-正常

    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime; // 创建时间

    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime; // 更新时间

    // 自动填充时间（可选，推荐添加）
    @PrePersist // 插入前执行
    public void prePersist() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    @PreUpdate // 更新前执行
    public void preUpdate() {
        this.updateTime = LocalDateTime.now();
    }
}