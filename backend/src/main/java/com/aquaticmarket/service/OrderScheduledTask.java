package com.aquaticmarket.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderScheduledTask {
    
    private final OrderService orderService;
    
    /**
     * 每小时执行一次，关闭24小时未支付的订单
     */
    @Scheduled(cron = "0 0 * * * ?")  // 每小时整点执行
    public void closeOverdueUnpaidOrders() {
        try {
            log.info("开始执行关闭超期未支付订单的定时任务");
            orderService.closeOverdueUnpaidOrders();
            log.info("关闭超期未支付订单的定时任务执行完成");
        } catch (Exception e) {
            log.error("执行关闭超期未支付订单定时任务时发生异常", e);
        }
    }
}