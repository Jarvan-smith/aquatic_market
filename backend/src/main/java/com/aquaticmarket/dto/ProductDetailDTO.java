package com.aquaticmarket.dto;

import com.aquaticmarket.entity.Specification;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;




@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailDTO {
    private String id;
    private String roleId;
    private String productName;
    private String productType;
    private String productStatus;
    private String detailType;
    private String imageUrl;
    private String videoUrl;
    private BigDecimal price;
    private Integer afterSalesDays;
    private Integer sales;
    private String description;
    private LocalDateTime updateTime;
    private Map<String, List<String>> middle_lab;
    private List<Map<String, Object>> specifications;
    private Map<Object, Object> detailImages;
    private String roleType;
}
