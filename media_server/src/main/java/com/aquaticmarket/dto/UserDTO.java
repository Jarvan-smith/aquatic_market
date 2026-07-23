package com.aquaticmarket.dto;

import lombok.Data;

@Data
public class UserDTO {
    private String phoneNum;
    private long lastLoginRole;
    private String openId;
}