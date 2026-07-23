package com.aquaticmarket.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Data;

@Entity
@Table(name = "roles_log")
@Data
public class RolesLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "role_id", nullable = false)
    private long roleId;

    @Column(name = "role_type", nullable = false)
    private String roleType;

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

    @Column(name = "additional_description")
    private String AdditionalId;
    
    @Column(name = "create_time")
    private LocalDateTime createdAt;

    @Column(name = "update_time")
    private LocalDateTime updatedAt;

    @Column(name = "operator_id")
    private String operatorId;
    
    @Column(name = "log_time")
    private LocalDateTime logTime;

    @PrePersist
    protected void onCreate() {
        logTime = LocalDateTime.now();
    }
}
