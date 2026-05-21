package com.example.d1.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "folder",
        uniqueConstraints = {
                // 同一用户的同一父文件夹下，文件夹名称不能重复
                @UniqueConstraint(columnNames = {"user_id", "parent_id", "folder_name"})
        }
)
@Data // Lombok 注解：自动生成 getter/setter/toString 等
public class Folder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long folderId; // 主键，对应数据库 folder_id

    @Column(name = "user_id", nullable = false) // 非空约束（外键关联用户表）
    private Long userId; // 对应数据库 user_id

    @Column(name = "folder_name", nullable = false) // 文件夹名称非空
    private String folderName; // 对应数据库 folder_name

    @Column(name = "parent_id", nullable = false)
    private Long parentId; // 父文件夹 ID，对应数据库 parent_id（0 表示根目录）

    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime; // 创建时间，对应数据库 create_time

    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime; // 更新时间，对应数据库 update_time
}