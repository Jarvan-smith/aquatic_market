package com.aquaticmarket.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import lombok.Data;

@Entity
@Table(name = "roles")
@Data
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @NotNull
    @Column(name = "role_type", nullable = false)
    private String roleType;

    @NotNull
    @Column(name = "role_name", nullable = false)
    private String nickName;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(name = "id_front_url")
    private String idFrontUrl;

    @Column(name = "id_back_url")
    private String idBackUrl;

    @Column(name = "phone_num")
    private String phoneNum;

    @Column(name = "country_code")
    private String countryCode;

    @NotNull
    @Column(name = "role_status", nullable = false)
    private int roleStatus;

    @Column(name = "business_license_url")
    private String businessLicenseUrl;

    @Column(name = "social_credit_code")
    private String socialCreditCode;

    @Column(name = "business_term")
    private String businessTerm;

    @Column(name = "business_type")
    private String businessType;

    @Column(name = "registration_date")
    private String registrationDate;

    @Column(name = "operator")
    private String operator;

    @Column(name = "business_scope")
    private String businessScope;

    @Column(name = "business_address")
    private String businessAddress;

    @Column(name = "additional_id")
    private String additionalId;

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