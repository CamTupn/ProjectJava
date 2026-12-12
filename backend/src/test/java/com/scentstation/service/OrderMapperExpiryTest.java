package com.scentstation.service;
import com.scentstation.entity.Order;
import com.scentstation.mapper.OrderMapper;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class OrderMapperExpiryTest {
    @Test void expiredPendingOrderIsShownAsExpiredWithoutMutation() {
        Order order = new Order(); order.setStatus(Order.STATUS_PENDING_PAYMENT);
        order.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1));
        assertEquals(Order.STATUS_EXPIRED,new OrderMapper().toKioskResponse(order,null).status());
        assertEquals(Order.STATUS_PENDING_PAYMENT,order.getStatus());
    }
    @Test void paidOrderIsNotShownAsExpired() {
        Order order = new Order(); order.setStatus(Order.STATUS_PAID);
        order.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1));
        assertEquals(Order.STATUS_PAID,new OrderMapper().toKioskResponse(order,null).status());
    }
}
