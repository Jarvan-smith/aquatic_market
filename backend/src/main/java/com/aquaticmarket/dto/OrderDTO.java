package com.aquaticmarket.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderDTO {
    private Long id;
    private long productSnapshotId;
    private Short quantity;
    private String imageUrl;
    private String productName;
    private String receivingAddress; // 收货地址district+address_detail的拼接
    private String shippingAddress; // 发货地址district+address_detail的拼接
    private String selectedSpecification;
    private String sellerId; // 加密后的卖家id
    private String buyerId; // 加密后的买家id
    private String purchaseWay;
    private String orderStatus;
    private String paymentWay;
    private String logisticsCompany;
    private String trackingNumber;
    private String logisticsStatus;
    private LocalDateTime orderTime;
    private LocalDateTime paymentTime;
    private LocalDateTime fillUpTime;
    private LocalDateTime deliverTime;
    private BigDecimal amountOrder;
    private BigDecimal amountPaid;
}
