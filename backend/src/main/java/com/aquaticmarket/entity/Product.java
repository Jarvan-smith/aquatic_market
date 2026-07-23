package com.aquaticmarket.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    
    @NotNull(message = "角色ID不能为空")
    @Column(name = "role_id", nullable = false)
    private long roleId;
    
    @NotNull(message = "角色类型不能为空")
    @Column(name = "role_type", nullable = false, length = 20)
    private String roleType;
    
    @Column(name = "product_name", nullable = false, unique = true, length = 50)
    @NotNull(message = "产品名称不能为空")
    @Size(min = 2, max = 50, message = "产品名称长度必须在2-50个字符之间")
    private String productName;
    
    @Column(name = "product_type", nullable = false, length = 20)
    @NotNull(message = "产品类型不能为空")
    @Size(max = 20, message = "产品类型长度不能超过20个字符")
    private String productType;
    
    @Column(name = "product_status", nullable = false, length = 10)
    @NotNull(message = "产品状态不能为空")
    @Size(max = 10, message = "产品状态长度不能超过10个字符")
    private String productStatus;
    
    @Column(name = "detail_type", nullable = false, length = 8)
    @NotNull(message = "产品详情类型不能为空")
    @Size(max = 8, message = "产品详情类型长度不能超过8个字符")
    private String detailType;
    
    @Column(name = "image_url", length = 100)
    @Size(max = 100, message = "图片地址长度不能超过100个字符")
    private String imageUrl;
    
    @Column(name = "video_url", length = 100)
    @Size(max = 100, message = "视频地址长度不能超过100个字符")
    private String videoUrl;
    
    @NotNull(message = "价格不能为空")
    @Column(precision = 7, scale = 2, nullable = false)
    private BigDecimal price;
    
    @NotNull(message = "售后期限不能为空")
    @Column(name = "after_sales_days")
    private Integer afterSalesDays;
    
    @Column(name = "sales", nullable = false)
    private Integer sales;
    
    @Column(name = "descriptions")
    private String description;

    // 新增：软删除标记
    @Column(name = "mark_as_deleted", nullable = false)
    private Boolean markAsDeleted;
    
    @Column(name = "create_time", nullable = false)
    private LocalDateTime createTime;
    
    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;
    
    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
        updateTime = LocalDateTime.now();
        if (sales == null) {
            sales = 0;
        }
        if (markAsDeleted == null) {
            markAsDeleted = false;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updateTime = LocalDateTime.now();
    }
}