package com.scentstation.service;

import com.scentstation.entity.Order;
import com.scentstation.repository.OrderRepository;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "dispense.scheduler",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class OrderRecoveryJob {

    private static final Logger log =
            LoggerFactory.getLogger(OrderRecoveryJob.class);

    private static final long STALLED_ORDER_MINUTES = 5;

    private static final int BATCH_SIZE = 100;

    private final OrderRepository orderRepository;
    private final StalledOrderRecoveryService recovery;

    public OrderRecoveryJob(
            OrderRepository orderRepository, StalledOrderRecoveryService recovery
    ) {
        this.orderRepository = orderRepository;
        this.recovery = recovery;
    }

    @Scheduled(
            fixedDelayString =
                    "${app.order.recovery-check-ms:60000}"
    )
    public void detectStalledOrders() {

        LocalDateTime cutoff =
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusMinutes(STALLED_ORDER_MINUTES);

        List<Order> stalledOrders =
                orderRepository.findStalledOrdersWithoutCommand(
                        cutoff,
                        PageRequest.of(0, BATCH_SIZE)
                );

        for (Order order : stalledOrders) {
            try {
                if (!recovery.recover(order.getId(), cutoff)) continue;
            } catch (RuntimeException ex) {
                log.warn("Recovery deferred for order {}", order.getId(), ex);
                continue;
            }

            log.warn(
                    "ORDER_RECONCILIATION_REQUIRED: "
                            + "orderId={}, tenantId={}, machineId={}, "
                            + "slotId={}, status={}, updatedAt={}, "
                            + "reason=NO_DISPENSE_COMMAND",
                    order.getId(),
                    order.getTenantId(),
                    order.getMachineId(),
                    order.getSlotId(),
                    order.getStatus(),
                    order.getUpdatedAt()
            );
        }

        if (stalledOrders.size() == BATCH_SIZE) {

            log.warn(
                    "Order recovery scan reached batch limit: {}",
                    BATCH_SIZE
            );
        }
    }
}
