package com.scentstation.service;

import com.scentstation.entity.Order;
import com.scentstation.repository.OrderRepository;
import com.scentstation.repository.DispenseCommandRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StalledOrderRecoveryService {
    private final OrderRepository orders;
    private final DispenseCommandRepository commands;
    public StalledOrderRecoveryService(OrderRepository orders, DispenseCommandRepository commands) {
        this.orders = orders;
        this.commands = commands;
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean recover(Long id, LocalDateTime cutoff) {
        var order = orders.findByIdForUpdate(id).orElse(null);
        if (order == null || order.getUpdatedAt() == null || order.getUpdatedAt().isAfter(cutoff)
                || !(Order.STATUS_PAID.equals(order.getStatus()) || Order.STATUS_DISPENSING.equals(order.getStatus()))
                || commands.findByOrder_Id(id).isPresent()) return false;
        // Do not resend or infer a refund. Existing classifier will route the exception to management.
        order.setStatus(Order.STATUS_REVIEW);
        orders.save(order);
        return true;
    }
}
