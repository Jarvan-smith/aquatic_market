package com.aquaticmarket.service.impl;

import com.aquaticmarket.dto.OrderSimpleDTO;
import com.aquaticmarket.entity.Order;
import com.aquaticmarket.entity.Role;
import com.aquaticmarket.exception.BusinessException;
import com.aquaticmarket.repository.OrderRepository;
import com.aquaticmarket.repository.RoleRepository;
import com.aquaticmarket.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 订单服务实现类
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    
    private final OrderRepository orderRepository;
    private final RoleRepository roleRepository;
    
    // 订单号生成器相关静态变量
    // 序列号，用于同一时间戳内生成多个订单号
    private static final AtomicInteger SEQUENCE = new AtomicInteger(0);
    // 上次生成订单号的时间戳
    private static long lastTimestamp = -1L;
    
    /**
     * 生成订单号
     * 结构：时间戳后15位 + 2位自增序列号
     * 同一毫秒内最多生成100个不重复订单号
     * @return 17位数字的唯一订单号
     */
    public synchronized String generateOrderId() {
        long currentTimestamp = System.currentTimeMillis();
        
        // 如果当前时间戳与上次相同，递增序列号
        if (currentTimestamp == lastTimestamp) {
            // 序列号取模100，保证2位数字
            int seq = SEQUENCE.incrementAndGet() % 100;
            // 如果序列号溢出（回到0），等待到下一毫秒
            if (seq == 0) {
                currentTimestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            // 新的毫秒，重置序列号
            SEQUENCE.set(0);
        }
        
        lastTimestamp = currentTimestamp;
        
        // 时间戳取后15位（不足补0）+ 序列号2位（不足补0）
        String timestampPart = String.format("%015d", currentTimestamp % 1000000000000000L);
        String sequencePart = String.format("%02d", SEQUENCE.get() % 100);
        
        return timestampPart + sequencePart;
    }
    
    /**
     * 等待到下一毫秒（避免时间戳重复）
     * @param lastTimestamp 上次的时间戳
     * @return 新的时间戳
     */
    private long waitNextMillis(long lastTimestamp) {
        long timestamp;
        do {
            timestamp = System.currentTimeMillis();
        } while (timestamp <= lastTimestamp);
        return timestamp;
    }
    
    @Override
    public Optional<Order> findById(Long id) {
        return orderRepository.findById(id);
    }
    
    @Override
    public List<Order> findByBuyerId(Integer buyerId) {
        return orderRepository.findByBuyerIdOrderByOrderTimeDesc(buyerId);
    }
    
    @Override
    public List<Order> findBySellerId(Integer sellerId) {
        return orderRepository.findBySellerIdOrderByOrderTimeDesc(sellerId);
    }
    
    @Override
    public Optional<Order> findByIdAndBuyerId(Long id, Integer buyerId) {
        return Optional.ofNullable(orderRepository.findByIdAndBuyerId(id, buyerId));
    }
    
    @Override
    public Optional<Order> findByIdAndSellerId(Long id, Integer sellerId) {
        return Optional.ofNullable(orderRepository.findByIdAndSellerId(id, sellerId));
    }
    
    @Override
    @Transactional
    public Order payOrder(Long orderId, String paymentWay) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("订单不存在"));
        
        if (!"待付款".equals(order.getOrderStatus())) {
            throw new BusinessException("订单状态不允许支付");
        }
        
        order.setOrderStatus("待发货");
        order.setPaymentWay(paymentWay);
        order.setPaymentTime(LocalDateTime.now());
        // 注意：实际项目中，amountPaid应该基于订单金额计算，这里暂时保持原值
        
        return orderRepository.save(order);
    }
    
    @Override
    @Transactional
    public Order deliverOrder(Long orderId, String logisticsCompany, String trackingNumber) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("订单不存在"));
        
        if (!"待发货".equals(order.getOrderStatus())) {
            throw new BusinessException("订单状态不允许发货");
        }
        
        order.setOrderStatus("待收货");
        order.setLogisticsCompany(logisticsCompany);
        order.setTrackingNumber(trackingNumber);
        order.setDeliverTime(LocalDateTime.now());
        
        return orderRepository.save(order);
    }
    
    @Override
    @Transactional
    public Order confirmReceipt(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("订单不存在"));
        
        if (!"待收货".equals(order.getOrderStatus())) {
            throw new BusinessException("订单状态不允许确认收货");
        }
        
        order.setOrderStatus("已完成");
        
        return orderRepository.save(order);
    }
    
    @Override
    @Transactional
    public int cancelOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("订单不存在"));
        // 只有待付款状态可以取消
        if (!"待付款".equals(order.getOrderStatus())) {
            throw new BusinessException("订单状态不允许取消");
        }
        orderRepository.delete(order);
        return 1;
    }
    
    @Override
    public List<Order> findOverdueUnpaidOrders(LocalDateTime cutoffTime) {
        return orderRepository.findByStatusAndOrderTimeBefore("待付款", cutoffTime);
    }
    
    @Override
    @Transactional
    public void closeOverdueUnpaidOrders() {
        // 计算24小时前的时间点
        LocalDateTime cutoffTime = LocalDateTime.now().minusHours(24);
        
        // 查询所有24小时未支付的订单
        List<Order> overdueOrders = findOverdueUnpaidOrders(cutoffTime);
        
        // 批量删除订单
        if (!overdueOrders.isEmpty()) {
            orderRepository.deleteAll(overdueOrders);
        }
    }
    
    @Override
    public List<OrderSimpleDTO> findByBuyerIdWithSellerName(long buyerId) {
        // 从数据库获取订单列表DTO
        List<OrderSimpleDTO> orderList = orderRepository.findByBuyerId(buyerId);
        
        // 为每个订单设置卖家名称
        orderList.forEach(order -> {
            if (order.getSellerId() > 0) {
                Role role = roleRepository.findById(order.getSellerId()).orElse(null);
                if (role != null) {
                    order.setSallerName(role.getNickName());
                }
            }
        });
        
        return orderList;
    }
}