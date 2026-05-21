package com.example.d1.entity;

import lombok.Data;
import org.hibernate.annotations.DynamicInsert;

import jakarta.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "file_recycle")
@DynamicInsert
public class FileRecycle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "recycle_id")
    private Long recycleId;

    @Column(name = "file_id", nullable = false)
    private Long fileId;

    @Column(name = "delete_time")
    private Date deleteTime;
}
