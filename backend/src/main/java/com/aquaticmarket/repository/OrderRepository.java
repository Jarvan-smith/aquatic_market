package com.aquaticmarket.repository;

import com.aquaticmarket.dto.OrderSimpleDTO;
import com.aquaticmarket.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    // 根据买家ID查询订单列表
    List<Order> findByBuyerIdOrderByOrderTimeDesc(Integer buyerId);
    
    // 根据卖家ID查询订单列表
    List<Order> findBySellerIdOrderByOrderTimeDesc(Integer sellerId);
    
    // 根据订单状态和时间查询超期未支付订单（用于定时任务）
    @Query("SELECT o FROM Order o WHERE o.orderStatus = ?1 AND o.orderTime < ?2")
    List<Order> findByStatusAndOrderTimeBefore(String status, LocalDateTime time);
    
    // 根据订单ID和买家ID查询（确保安全访问）
    Order findByIdAndBuyerId(Long id, Integer buyerId);
    
    // 根据订单ID和卖家ID查询（确保安全访问）
    Order findByIdAndSellerId(Long id, Integer sellerId);

    @Query("SELECT new com.aquaticmarket.dto.OrderSimpleDTO(o.id, o.imageUrl, o.productName, o.sellerId, o.orderStatus, o.quantity, o.amountOrder, o.amountPaid) FROM Order o WHERE o.buyerId = :buyerId")
    List<OrderSimpleDTO> findByBuyerId(@Param("buyerId") long buyerId);
}