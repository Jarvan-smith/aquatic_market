package com.aquaticmarket.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderSimpleDTO {
    private long orderId;
    private String imageUrl;
    private String productName;
    private long sellerId;
    private String sallerName;
    private String orderStatus;
    private Short quantity;
    private BigDecimal amountOrder;
    private BigDecimal amountPaid;
    
    // 用于JPQL查询的构造函数
    public OrderSimpleDTO(long orderId, String imageUrl, String productName, long sellerId, String orderStatus, Short quantity, BigDecimal amountOrder, BigDecimal amountPaid) {
        this.orderId = orderId;
        this.imageUrl = imageUrl;
        this.productName = productName;
        this.sellerId = sellerId;
        this.orderStatus = orderStatus;
        this.quantity = quantity;
        this.amountOrder = amountOrder;
        this.amountPaid = amountPaid;
        this.sallerName = null; // 暂时设为null，后续在Service层设置
    }
    //---------------------------------------GETTER-------------------------------------------
    public long getOrderId() {
        return orderId;
    }
    public String getImageUrl() {
        return imageUrl;
    }
    public String getProductName() {
        return productName;
    }
    public String getSallerName() {
        return sallerName;
    }
    public String getOrderStatus() {
        return orderStatus;
    }
    public Short getQuantity() {
        return quantity;
    }
    public BigDecimal getAmountOrder() {
        return amountOrder;
    }
    public BigDecimal getAmountPaid() {
        return amountPaid;
    }
}
