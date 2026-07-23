package com.aquaticmarket.dto;

import lombok.Data;

import java.util.Map;

@Data
public class Base64ImageRequest {
    private Map<String, Object> images;
}