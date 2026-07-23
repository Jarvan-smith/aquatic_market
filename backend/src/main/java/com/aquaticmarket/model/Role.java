package com.aquaticmarket.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Role {
    private long id;
    private String roleType;
    private String nickName;
    private String avatarUrl;
    private String phoneNum;
    private Integer roleStatus;
    private String businessLicenseUrl;
    private String socialCreditCode;
    private String businessTerm;
    private String businessType;
    private String registrationDate;
    private String operator;
    private String businessScope;
    private String businessAddress;
    private String AdditionalId;
    private LocalDateTime createdAt;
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