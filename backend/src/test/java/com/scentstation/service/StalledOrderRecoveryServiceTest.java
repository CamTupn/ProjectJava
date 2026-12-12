package com.scentstation.service;
import com.scentstation.entity.Order;
import com.scentstation.entity.DispenseCommand;
import com.scentstation.repository.*;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class StalledOrderRecoveryServiceTest {
    private final OrderRepository orders = mock(OrderRepository.class);
    private final DispenseCommandRepository commands = mock(DispenseCommandRepository.class);
    private final StalledOrderRecoveryService service = new StalledOrderRecoveryService(orders, commands);
    private final LocalDateTime cutoff = LocalDateTime.of(2026,12,11,0,0);
    private Order order(String status, LocalDateTime updated) {
        Order o = new Order(); o.setId(1L); o.setStatus(status); o.setUpdatedAt(updated);
        when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(o)); return o;
    }
    @Test void stalePaidOrderMovesToReviewOnlyOnce() {
        Order o = order(Order.STATUS_PAID, cutoff.minusMinutes(1));
        when(commands.findByOrder_Id(1L)).thenReturn(Optional.empty());
        assertTrue(service.recover(1L, cutoff)); assertEquals(Order.STATUS_REVIEW, o.getStatus());
        assertFalse(service.recover(1L, cutoff)); verify(orders).save(o);
    }
    @Test void existingCommandPreventsRecovery() {
        Order o = order(Order.STATUS_DISPENSING, cutoff.minusMinutes(1));
        when(commands.findByOrder_Id(1L)).thenReturn(Optional.of(new DispenseCommand()));
        assertFalse(service.recover(1L, cutoff)); assertEquals(Order.STATUS_DISPENSING, o.getStatus()); verify(orders, never()).save(any());
    }
    @Test void recentOrderIsNotChanged() {
        order(Order.STATUS_PAID, cutoff.plusSeconds(1)); assertFalse(service.recover(1L, cutoff)); verifyNoInteractions(commands);
    }
    @Test void finishedOrderIsNotChanged() {
        order(Order.STATUS_DISPENSED, cutoff.minusMinutes(1)); assertFalse(service.recover(1L, cutoff)); verifyNoInteractions(commands);
    }
}
