package com.example.d1.entity;

import lombok.Data;

import jakarta.persistence.*;

@Data
@Entity
@Table(name = "sys_config")
public class SysConfig {
    @Id
    @Column(name = "config_key", length = 64)
    private String configKey;

    @Column(name = "config_value", nullable = false)
    private String configValue;

    @Column(name = "remark")
    private String remark;
}
