package com.aquaticmarket.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import java.util.Map;


@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponse {
    private int code; //401未注册,404未登录
    private String accessToken;
    private String refreshToken;
    private String roleType;
    private String role;
    private String status;
    private Map<String,Object> user;
    private String phoneNum;
    private String nickName;
    private String publicKey;
    private String puToken;
    private String avatarUrl;
    private String sessionKey;
    private String errorMessage;
}