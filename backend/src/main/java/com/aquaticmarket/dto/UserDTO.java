package com.aquaticmarket.dto;

import lombok.Data;

@Data
public class UserDTO {
    private String phoneNum;
    private long lastLoginRole;
    private long totalMediaSize;
    private long maxMediaSize;
    private String openId;
}