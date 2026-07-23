package com.aquaticmarket.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductSimpleDTO {
    private String id;
    private String productType;
    private String productStatus;
    private String detailType;
    private String imageUrl;
    private String productName;
    private BigDecimal price;
    private Integer sales;
    private String roleType;
}
