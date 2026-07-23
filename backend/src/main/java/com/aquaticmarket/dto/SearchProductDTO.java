package com.aquaticmarket.dto;



import java.util.Map;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchProductDTO {
    private String id;
    private String productType;
    private String productStatus;
    private String detailType;
    private String imageUrl;
    private String productName;
    private BigDecimal price;
    private Integer sales;
    private String roleType;
    // 例如 ["毛重","尺寸"]
    private List<String> lab_keys;
    // 例如 ["500g","1000g","5000g","l","xl","xxl"]
    private List<String> lab_values;
    // 例如 ["毛重=500g","毛重=1000g","尺寸=l","尺寸=xl"]
    private List<String> lab_pairs;
}
