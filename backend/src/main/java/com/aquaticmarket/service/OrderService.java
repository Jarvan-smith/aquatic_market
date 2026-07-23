package com.aquaticmarket.service;

import com.aquaticmarket.dto.OrderSimpleDTO;
import com.aquaticmarket.entity.Order;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderService {
    
    // 根据ID查询订单
    Optional<Order> findById(Long id);
    
    // 根据买家ID查询订单列表
    List<Order> findByBuyerId(Integer buyerId);
    
    // 根据卖家ID查询订单列表
    List<Order> findBySellerId(Integer sellerId);
    
    // 获取买家的特定订单（包含安全验证）
    Optional<Order> findByIdAndBuyerId(Long id, Integer buyerId);
    
    // 获取卖家的特定订单（包含安全验证）
    Optional<Order> findByIdAndSellerId(Long id, Integer sellerId);
    
    // 支付订单
    Order payOrder(Long orderId, String paymentWay);
    
    // 发货
    Order deliverOrder(Long orderId, String logisticsCompany, String trackingNumber);
    
    // 确认收货
    Order confirmReceipt(Long orderId);
    
    // 取消订单
    int cancelOrder(Long orderId);
    
    // 查询超期未支付订单（用于定时任务自动关闭）
    List<Order> findOverdueUnpaidOrders(LocalDateTime cutoffTime);
    
    // 批量关闭超期未支付订单
    void closeOverdueUnpaidOrders();
    
    // 根据买家ID查询订单列表（返回DTO，包含卖家名称）
    List<OrderSimpleDTO> findByBuyerIdWithSellerName(long buyerId);
    
    // 生成订单号
    // 结构：时间戳后15位 + 2位自增序列号
    // 同一毫秒内最多生成100个不重复订单号
    // @return 17位数字的唯一订单号
    String generateOrderId();
}