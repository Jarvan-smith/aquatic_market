package com.aquaticmarket.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "specifications")
public class Specification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    
    @NotNull(message = "产品ID不能为空")
    @Column(name = "product_id", nullable = false)
    private long productId;
    
    @NotNull(message = "规格图片地址不能为空")
    @Size(max = 100, message = "图片地址长度不能超过100个字符")
    @Column(name = "image_url", nullable = false, length = 100)
    private String imageUrl;
    
    @NotNull(message = "价格不能为空")
    @Column(precision = 7, scale = 2, nullable = false)
    private BigDecimal price;
    
    @NotNull(message = "价格不能为空")
    @Column(precision = 7, scale = 2, nullable = false)
    private BigDecimal price1;
    
    @Column(name = "spe_par_1", nullable = false, length = 10, columnDefinition = "VARCHAR(10) DEFAULT '咸水'")
    private String spePar1;
    
    @Column(name = "spe_par_2", length = 10)
    private String spePar2;
    
    @Column(name = "spe_par_3", length = 10)
    private String spePar3;
    
    @Column(name = "spe_par_4", length = 10)
    private String spePar4;
    
    @Column(name = "spe_par_5", length = 10)
    private String spePar5;
    
    @Column(name = "is_default", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private boolean defaultSpec = false;
    
    @NotNull(message = "库存不能为空")
    @Column(name = "inventory", nullable = false, columnDefinition = "INT UNSIGNED DEFAULT 0")
    private Integer inventory = 0;
    
    @Column(name = "create_time", nullable = false)
    private LocalDateTime createTime;
    
    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;
    
    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
        updateTime = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updateTime = LocalDateTime.now();
    }

    // Explicit boolean getters/setters to satisfy callers expecting getDefaultSpec()
    public boolean getDefaultSpec() {
        return this.defaultSpec;
    }
    public void setDefaultSpec(boolean defaultSpec) {
        this.defaultSpec = defaultSpec;
    }
}