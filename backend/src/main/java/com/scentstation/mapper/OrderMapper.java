package com.scentstation.mapper;

import com.scentstation.contract.OrderSnapshot;
import com.scentstation.dto.response.CreateOrderResponse;
import com.scentstation.dto.response.OrderResponse;
import com.scentstation.entity.Order;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getTenantId(),
                order.getMachineId(),
                order.getSlotId(),
                order.getProductId(),
                order.getProductNameSnapshot(),
                order.getUnitPrice(),
                order.getCurrency(),
                order.getStatus(),
                order.getExpiresAt(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    public CreateOrderResponse toKioskResponse(Order order, String accessToken) {
        String status = order.getStatus();
        if (Order.STATUS_PENDING_PAYMENT.equals(status) && order.getExpiresAt() != null
                && !order.getExpiresAt().isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            status = Order.STATUS_EXPIRED;
        }
        return new CreateOrderResponse(
                order.getId(),
                order.getMachineId(),
                order.getSlotId(),
                order.getProductId(),
                order.getProductNameSnapshot(),
                order.getUnitPrice(),
                order.getCurrency(),
                status,
                order.getExpiresAt(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                accessToken
        );
    }

    public OrderSnapshot toSnapshot(Order order) {
        return new OrderSnapshot(
                order.getId(),
                order.getTenantId(),
                order.getMachineId(),
                order.getSlotId(),
                order.getProductId(),
                order.getProductNameSnapshot(),
                order.getUnitPrice(),
                order.getCurrency(),
                order.getStatus(),
                order.getExpiresAt(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
