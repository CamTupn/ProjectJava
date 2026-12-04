package com.scentstation.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.scentstation.entity.Order;
import com.scentstation.repository.OrderRepository;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class OrderRecoveryJobTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderRecoveryJob orderRecoveryJob;

    @Test
    void detectStalledOrdersUsesFiveMinuteCutoff() {

        LocalDateTime before =
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusMinutes(5);

        when(orderRepository.findStalledOrdersWithoutCommand(
                any(LocalDateTime.class),
                any(Pageable.class)
        )).thenReturn(List.of());

        orderRecoveryJob.detectStalledOrders();

        LocalDateTime after =
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusMinutes(5);

        ArgumentCaptor<LocalDateTime> cutoffCaptor =
                ArgumentCaptor.forClass(LocalDateTime.class);

        ArgumentCaptor<Pageable> pageableCaptor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(orderRepository)
                .findStalledOrdersWithoutCommand(
                        cutoffCaptor.capture(),
                        pageableCaptor.capture()
                );

        LocalDateTime cutoff = cutoffCaptor.getValue();

        assertFalse(cutoff.isBefore(before));
        assertFalse(cutoff.isAfter(after));

        assertEquals(
                0,
                pageableCaptor.getValue().getPageNumber()
        );

        assertEquals(
                100,
                pageableCaptor.getValue().getPageSize()
        );

        verifyNoMoreInteractions(orderRepository);
    }

    @Test
    void detectStalledOrdersHandlesEmptyResult() {

        when(orderRepository.findStalledOrdersWithoutCommand(
                any(LocalDateTime.class),
                any(Pageable.class)
        )).thenReturn(List.of());

        assertDoesNotThrow(
                () -> orderRecoveryJob.detectStalledOrders()
        );

        verify(orderRepository)
                .findStalledOrdersWithoutCommand(
                        any(LocalDateTime.class),
                        any(Pageable.class)
                );

        verifyNoMoreInteractions(orderRepository);
    }

    @Test
    void detectStalledOrdersDoesNotModifyPaidOrder() {

        Order order = createOrder(
                100L,
                Order.STATUS_PAID
        );

        when(orderRepository.findStalledOrdersWithoutCommand(
                any(LocalDateTime.class),
                any(Pageable.class)
        )).thenReturn(List.of(order));

        orderRecoveryJob.detectStalledOrders();

        assertEquals(
                Order.STATUS_PAID,
                order.getStatus()
        );

        verify(orderRepository)
                .findStalledOrdersWithoutCommand(
                        any(LocalDateTime.class),
                        any(Pageable.class)
                );

        verifyNoMoreInteractions(orderRepository);
    }

    @Test
    void detectStalledOrdersDoesNotModifyDispensingOrder() {

        Order order = createOrder(
                101L,
                Order.STATUS_DISPENSING
        );

        when(orderRepository.findStalledOrdersWithoutCommand(
                any(LocalDateTime.class),
                any(Pageable.class)
        )).thenReturn(List.of(order));

        orderRecoveryJob.detectStalledOrders();

        assertEquals(
                Order.STATUS_DISPENSING,
                order.getStatus()
        );

        verify(orderRepository)
                .findStalledOrdersWithoutCommand(
                        any(LocalDateTime.class),
                        any(Pageable.class)
                );

        verifyNoMoreInteractions(orderRepository);
    }

    private Order createOrder(Long id, String status) {

        Order order = new Order();

        order.setId(id);
        order.setTenantId(1L);
        order.setMachineId(10L);
        order.setSlotId(20L);
        order.setProductId(30L);
        order.setStatus(status);

        order.setUpdatedAt(
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusMinutes(10)
        );

        return order;
    }
}
