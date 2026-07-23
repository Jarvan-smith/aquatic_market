package com.aquaticmarket.converter;

import java.util.Map;
import java.util.HashMap;
import com.aquaticmarket.dto.LoginResponse;
import com.aquaticmarket.dto.MediaResponse;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

// 用于构建统一格式的响应体
@Slf4j
@Component
public class BuildResponse {
    public <T> Map<String, Object> buildLoginResponse(LoginResponse loginResponse) {
        Map<String, Object> response = new HashMap<>();
        // 当loginResponse不为空时，将非空属性直接添加到response中
        if (loginResponse != null) {
            if (loginResponse.getAccessToken() != null) {
                response.put("accessToken", loginResponse.getAccessToken());
            }
            if (loginResponse.getRefreshToken() != null) {
                response.put("refreshToken", loginResponse.getRefreshToken());
            }
            if (loginResponse.getRoleType() != null) {
                response.put("roleType", loginResponse.getRoleType());
            }
            if (loginResponse.getRole() != null) {
                response.put("role", loginResponse.getRole());
            }
            if (loginResponse.getPhoneNum() != null) {
                response.put("phoneNum", loginResponse.getPhoneNum());
            }
            if (loginResponse.getStatus() != null) {
                response.put("status", loginResponse.getStatus());
            }
            if (loginResponse.getUser() != null) {
                response.put("user", loginResponse.getUser());
            }
            if (loginResponse.getNickName() != null) {
                response.put("nickName", loginResponse.getNickName());
            }
            if (loginResponse.getPublicKey() != null) {
                response.put("publicKey", loginResponse.getPublicKey());
            }
            if (loginResponse.getPuToken() != null) {
                response.put("puToken", loginResponse.getPuToken());
            }
            log.debug("loginResponse.getAvatarUrl:"+loginResponse.getAvatarUrl());
            if (loginResponse.getAvatarUrl() != null) {
                response.put("avatarUrl", loginResponse.getAvatarUrl());
            }
            if (loginResponse.getSessionKey() != null) {
                response.put("sessionKey", loginResponse.getSessionKey());
            }
            
            response.put("code", loginResponse.getCode());
            
            if (loginResponse.getErrorMessage() != null) {
                response.put("errorMessage", loginResponse.getErrorMessage());
            }
        }
        
        return response;
    }
    public <T> Map<String, Object> buildMediaResponse(MediaResponse mediaResponse) {
         Map<String, Object> response = new HashMap<>();
        if (mediaResponse != null) {
            if (mediaResponse.getPrToken() != null) {
                response.put("prToken", mediaResponse.getPrToken());
            }
            response.put("code", mediaResponse.getCode());
            if (mediaResponse.getErrorMessage() != null) {
                response.put("errorMessage", mediaResponse.getErrorMessage());
            }
        }
        return response;
    }
}