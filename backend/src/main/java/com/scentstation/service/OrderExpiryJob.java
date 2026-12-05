package com.scentstation.service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "dispense.scheduler", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OrderExpiryJob {

    private final OrderService orderService;

    public OrderExpiryJob(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelayString = "${app.order.expiry-check-ms:60000}")
    public void expireOrders() {
        orderService.expirePendingOrders(LocalDateTime.now(ZoneOffset.UTC));
    }
}
