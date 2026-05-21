package com.example.d1.entity;

import lombok.Data;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import jakarta.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "share")
@DynamicInsert
@DynamicUpdate
public class Share {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "share_id")
    private Long shareId;

    @Column(name = "share_code", nullable = false, unique = true, length = 6)
    private String shareCode;

    @Column(name = "file_id", nullable = false)
    private Long fileId;

    @Column(name = "share_type", nullable = false)
    private Integer shareType; // 1-文件 2-文件夹

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "expire_time")
    private Date expireTime;

    @Column(name = "create_time")
    private Date createTime;

    @Column(name = "update_time")
    private Date updateTime;
}
