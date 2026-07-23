//
package com.aquaticmarket.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "isenable")
    private int isEnable;

    @Column(name = "appid", unique = true, nullable = false)
    private String appId;

    @Column(name = "phone_num")
    private String phoneNum;

    @Column(nullable = false, name = "user_name")
    private String userName;
    
    @Column(nullable = false, name = "max_size")
    private long maxSize;

    @Column(name = "create_time")
    private LocalDateTime createdAt;

    @Column(name = "update_time")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}