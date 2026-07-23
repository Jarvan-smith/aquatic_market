package com.aquaticmarket.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "access_token_call_record")
public class AccessTokenRecord {        
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "user_type", nullable = false)
    private String userType;

    @Column(name = "open_id", nullable = false, unique = true)
    private String openId;

    @Column(name = "role_id")
    private long roleId;

    // 完整的访问方法
    public void setUserType(String userType) {
        this.userType = userType;
    }

    public void setOpenId(String openId) {
        this.openId = openId;
    }

    public void setRoleId(long roleId) {
        this.roleId = roleId;
    }

    // Getters and Setters
}