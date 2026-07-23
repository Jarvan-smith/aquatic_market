package com.aquaticmarket.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "orders")
public class Order {
    @Id
    private Long id;
    
    @NotNull(message = "产品快照ID不能为空")
    @Column(name = "produc_snapshot_id", nullable = false)
    private long productSnapshotId;
    
    @NotNull(message = "购买数量不能为空")
    @Column(name = "quantity", nullable = false)
    private Short quantity;
    
    @NotNull(message = "商品图片URL不能为空")
    @Column(name = "image_url", nullable = false, length = 100)
    @Size(max = 100, message = "商品图片URL长度不能超过100个字符")
    private String imageUrl;
    
    @NotNull(message = "商品名称不能为空")
    @Column(name = "product_name", nullable = false, length = 50)
    @Size(max = 50, message = "商品名称长度不能超过50个字符")
    private String productName;
    
    @NotNull(message = "已选规格不能为空")
    @Column(name = "selected_specification", nullable = false, length = 110)
    @Size(max = 110, message = "已选规格长度不能超过110个字符")
    private String selectedSpecification;
    
    @NotNull(message = "收货地址ID不能为空")
    @Column(name = "receiving_address_id", nullable = false)
    private Long receivingAddressId;
    
    @NotNull(message = "发货地址ID不能为空")
    @Column(name = "shipping_address_id", nullable = false)
    private Long shippingAddressId;
    
    @NotNull(message = "卖家ID不能为空")
    @Column(name = "seller_id", nullable = false)
    private long sellerId;
    
    @NotNull(message = "买家ID不能为空")
    @Column(name = "buyer_id", nullable = false)
    private long buyerId;
    
    @NotNull(message = "购买方式不能为空")
    @Column(name = "purchase_way", nullable = false, length = 5)
    @Size(max = 5, message = "购买方式长度不能超过5个字符")
    private String purchaseWay;
    
    @NotNull(message = "订单状态不能为空")
    @Column(name = "order_status", nullable = false, length = 4)
    @Size(max = 4, message = "订单状态长度不能超过4个字符")
    private String orderStatus;
    
    @Column(name = "peyment_way", length = 6)
    @Size(max = 6, message = "支付方式长度不能超过6个字符")
    private String paymentWay;
    
    @Column(name = "logistics_company", length = 10)
    @Size(max = 10, message = "物流公司长度不能超过10个字符")
    private String logisticsCompany;
    
    @Column(name = "tracking_number", length = 10)
    @Size(max = 10, message = "物流单号长度不能超过10个字符")
    private String trackingNumber;
    
    @Column(name = "logistics_status", length = 10)
    @Size(max = 10, message = "物流状态长度不能超过10个字符")
    private String logisticsStatus;
    
    @NotNull(message = "下单时间不能为空")
    @Column(name = "order_time", nullable = false)
    private LocalDateTime orderTime;
    
    @Column(name = "payment_time")
    private LocalDateTime paymentTime;
    
    @Column(name = "fill_up_time")
    private LocalDateTime fillUpTime;
    
    @Column(name = "deliver_time")
    private LocalDateTime deliverTime;
    
    @Column(name = "amount_order", precision = 9, scale = 2)
    private BigDecimal amountOrder;
    
    @Column(name = "amount_paid", precision = 9, scale = 2)
    private BigDecimal amountPaid;
    
    @PrePersist
    protected void onCreate() {
        if (orderTime == null) {
            orderTime = LocalDateTime.now();
        }
    }
}