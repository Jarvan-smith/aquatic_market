package com.aquaticmarket.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "wallet_details")
public class WalletDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotNull(message = "角色ID不能为空")
    @Column(name = "role_id", nullable = false)
    private Integer roleId;
    
    @NotNull(message = "明细标题不能为空")
    @Column(name = "title", nullable = false, length = 20)
    @Size(max = 20, message = "明细标题长度不能超过20个字符")
    private String title;
    
    @NotNull(message = "单条明细金额不能为空")
    @Column(name = "amount", nullable = false, precision = 9, scale = 2)
    private BigDecimal amount;
    
    @NotNull(message = "明细类型不能为空")
    @Column(name = "detail_type", nullable = false, length = 2)
    @Size(max = 2, message = "明细类型长度不能超过2个字符")
    private String detailType;
    
    @NotNull(message = "可提现余额不能为空")
    @Column(name = "withdrawable_amount", nullable = false, precision = 9, scale = 2)
    private BigDecimal withdrawableAmount;
    
    @NotNull(message = "创建时间不能为空")
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;
}