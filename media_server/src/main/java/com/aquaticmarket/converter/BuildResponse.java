package com.aquaticmarket.converter;

import java.util.Map;
import java.util.HashMap;
import com.aquaticmarket.dto.LoginResponse;
import org.springframework.stereotype.Component;

// 用于构建统一格式的响应体

@Component
public class BuildResponse {
    public <T> Map<String, Object> buildLoginResponse(LoginResponse roginResponse) {
        Map<String, Object> response = new HashMap<>();
        // 当roginResponse不为空时，将非空属性直接添加到response中
        if (roginResponse != null) {
            response.put("code", roginResponse.getCode());
            if (roginResponse.getPuToken() != null) {
                response.put("puToken", roginResponse.getPuToken());
            }
            if (roginResponse.getKey() != null) {
                response.put("key", roginResponse.getKey());
            }
            if (roginResponse.getErrorMessage() != null) {
                response.put("errorMessage", roginResponse.getErrorMessage());
            }
            if (roginResponse.getPrToken() != null) {
                response.put("prToken", roginResponse.getPrToken());
            }
        }
        
        return response;
    }
}