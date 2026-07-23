package com.aquaticmarket.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "middle_lab")
public class MiddleLab {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    
    @NotNull(message = "产品ID不能为空")
    @Column(name = "product_id", nullable = false)
    private long productId;
    
    @NotNull(message = "规格参数1名称不能为空")
    @Size(max = 10, message = "规格参数1名称长度不能超过10个字符")
    @Column(name = "spe_par_1_name", nullable = false, length = 10)
    private String spePar1Name;
    
    @Size(max = 10, message = "规格参数2名称长度不能超过10个字符")
    @Column(name = "spe_par_2_name", length = 10)
    private String spePar2Name;
    
    @Size(max = 10, message = "规格参数3名称长度不能超过10个字符")
    @Column(name = "spe_par_3_name", length = 10)
    private String spePar3Name;
    
    @Size(max = 10, message = "规格参数4名称长度不能超过10个字符")
    @Column(name = "spe_par_4_name", length = 10)
    private String spePar4Name;
    
    @Size(max = 10, message = "规格参数5名称长度不能超过10个字符")
    @Column(name = "spe_par_5_name", length = 10)
    private String spePar5Name;
    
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
}