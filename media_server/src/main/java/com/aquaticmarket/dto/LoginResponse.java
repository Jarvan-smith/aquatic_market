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
    private String puToken;
    private String prToken;
    private String key;
    private String errorMessage;
}