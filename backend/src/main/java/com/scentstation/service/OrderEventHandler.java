package com.scentstation.service;

import com.scentstation.contract.DispenseResultEvent;
import com.scentstation.contract.PaymentNotice;
import com.scentstation.contract.PaymentResultEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderEventHandler {
    private static final Logger log = LoggerFactory.getLogger(OrderEventHandler.class);
    private final OrderService orderService;

    public OrderEventHandler(OrderService orderService) {
        this.orderService = orderService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentNotice(PaymentNotice notice) {
        if (notice == null || notice.status() == null) return;
        onPaymentResult(new PaymentResultEvent(notice.orderId(), notice.paymentRef(),
                notice.status().name(), notice.amount(), notice.currency()));
    }

    void onPaymentResult(PaymentResultEvent event) {
        try {
            orderService.processPaymentResult(event).ifPresent(orderService::dispatchToIoT);
        } catch (RuntimeException ex) {
            log.error("Payment orchestration failed for order {}", event.orderId(), ex);
            orderService.markDispenseDispatchFailed(event.orderId());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDispenseResult(DispenseResultEvent event) {
        try {
            orderService.processDispenseResult(event);
        } catch (RuntimeException ex) {
            log.error("Dispense reconciliation failed for order {}", event.orderId(), ex);
            orderService.markDispenseDispatchFailed(event.orderId());
        }
    }
}
