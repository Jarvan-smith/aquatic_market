package com.aquaticmarket.dto;

import java.time.LocalDateTime;

import io.micrometer.common.lang.NonNull;
import lombok.Data;

@Data
public class RoleDTO {
    private String roleType;
    @NonNull
    private String nickName;
    private String avatarUrl;
    private String idFrontUrl;
    private String idBackUrl;
    private String countryCode;
    private String phoneNum;
    @NonNull
    private String roleStatus;
    private String businessLicenseUrl;
    private String socialCreditCode;
    private String businessTerm;
    private String businessType;
    private String registrationDate;
    private String operator;
    private String businessScope;
    private String businessAddress;
    private String additionalId;
}