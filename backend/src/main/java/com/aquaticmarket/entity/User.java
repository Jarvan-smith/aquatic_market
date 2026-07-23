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

    @Column(name = "user_status")
    private int userStatus;

    @Column(name = "pfpkey", unique = true, nullable = false)
    private String openId;

    @Column(name = "phone_num")
    private String phoneNum;

    @Column(nullable = false, name = "last_login_role")
    private long lastLoginRole;

    @Column(nullable = false, name = "total_media_size")
    private long totalMediaSize;

    @Column(nullable = false, name = "max_media_size")
    private long maxMediaSize;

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