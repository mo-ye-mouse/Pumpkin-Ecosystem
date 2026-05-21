package com.example.d1.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import java.util.Date;

@Data
@Entity
@Table(name = "file_info")
@DynamicInsert
@DynamicUpdate
public class FileInfo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "file_id")
    private Long fileId;

    private Long userId;

    private Long folderId;

    private String fileName;

    private Long fileSize;

    private String fileMd5;

    private String filePath;

    private String fileType;

    private Integer status = 1;

    private Date createTime;

    private Date updateTime;
}
