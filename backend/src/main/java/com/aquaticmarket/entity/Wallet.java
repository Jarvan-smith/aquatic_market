package com.aquaticmarket.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "wallets")
public class Wallet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotNull(message = "角色ID不能为空")
    @Column(name = "role_id", nullable = false)
    private Integer roleId;
    
    @NotNull(message = "总资金不能为空")
    @Column(name = "amount_total", nullable = false, precision = 9, scale = 2)
    private BigDecimal amountTotal;
    
    @NotNull(message = "可提现金额不能为空")
    @Column(name = "withdrawable_amount", nullable = false, precision = 9, scale = 2)
    private BigDecimal withdrawableAmount;
    
    @NotNull(message = "创建时间不能为空")
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;
    
    @NotNull(message = "更新时间不能为空")
    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;
}