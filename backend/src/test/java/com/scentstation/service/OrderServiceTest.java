package com.scentstation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.contract.DispensePort;
import com.scentstation.contract.DispenseRequest;
import com.scentstation.exception.ResourceNotFoundException;
import java.time.ZoneOffset;
import com.scentstation.contract.DispenseResultEvent;
import com.scentstation.contract.InventoryPort;
import com.scentstation.contract.OrderSnapshot;
import com.scentstation.contract.PaymentResultEvent;
import com.scentstation.dto.request.CreateOrderRequest;
import com.scentstation.dto.response.CreateOrderResponse;
import com.scentstation.dto.response.OrderResponse;
import com.scentstation.entity.Machine;
import com.scentstation.entity.MachineSlot;
import com.scentstation.entity.MachineSlotStatus;
import com.scentstation.entity.Order;
import com.scentstation.entity.Product;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.mapper.OrderMapper;
import com.scentstation.repository.MachineRepository;
import com.scentstation.repository.MachineSlotRepository;
import com.scentstation.repository.OrderRepository;
import com.scentstation.security.KioskTokenService;
import com.scentstation.service.OrderService.DispenseDispatchPlan;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private MachineRepository machineRepository;

    @Mock
    private MachineSlotRepository machineSlotRepository;

    @Mock
    private KioskTokenService kioskTokenService;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private DispensePort dispensePort;

    @Mock
    private InventoryPort inventoryPort;

    private OrderMapper orderMapper;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderMapper = new OrderMapper();
        orderService = new OrderService(
                orderRepository,
                machineRepository,
                machineSlotRepository,
                orderMapper,
                kioskTokenService,
                currentUserService,
                dispensePort,
                inventoryPort,
                10L
        );
    }

    @Test
    void createOrder_succeedsWithBackendPriceAndProductNameSnapshot() {
        Machine machine = createMachine(10L, 1L, "ONLINE", "ACTIVE");
        Product product = createProduct(30L, 1L, "Midnight Oud", "25000.00", "2.50", "ACTIVE");
        MachineSlot slot = createSlot(20L, machine, product, "50.00", MachineSlotStatus.AVAILABLE);

        when(machineRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(machine));
        when(machineSlotRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(slot));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(100L);
            return o;
        });
        when(kioskTokenService.issue(100L)).thenReturn("kiosk-jwt-token");

        CreateOrderResponse response = orderService.createOrder(new CreateOrderRequest(10L, 20L, 30L));

        assertEquals(100L, response.id());
        assertEquals(10L, response.machineId());
        assertEquals(20L, response.slotId());
        assertEquals(30L, response.productId());
        assertEquals("Midnight Oud", response.productName());
        assertEquals(new BigDecimal("25000.00"), response.unitPrice());
        assertEquals("VND", response.currency());
        assertEquals(Order.STATUS_PENDING_PAYMENT, response.status());
        assertNotNull(response.expiresAt());
        assertEquals("kiosk-jwt-token", response.accessToken());
    }

    @Test
    void createOrder_rejectsOfflineMachine() {
        Machine offlineMachine = createMachine(10L, 1L, "OFFLINE", "ACTIVE");
        when(machineRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(offlineMachine));

        assertThrows(ResourceConflictException.class,
                () -> orderService.createOrder(new CreateOrderRequest(10L, 20L, 30L)));
    }

    @Test
    void createOrder_rejectsSlotBelongingToDifferentMachine() {
        Machine machine = createMachine(10L, 1L, "ONLINE", "ACTIVE");
        Machine otherMachine = createMachine(99L, 1L, "ONLINE", "ACTIVE");
        Product product = createProduct(30L, 1L, "Ocean Mist", "15000.00", "2.00", "ACTIVE");
        MachineSlot slot = createSlot(20L, otherMachine, product, "50.00", MachineSlotStatus.AVAILABLE);

        when(machineRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(machine));
        when(machineSlotRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(slot));

        assertThrows(IllegalArgumentException.class,
                () -> orderService.createOrder(new CreateOrderRequest(10L, 20L, 30L)));
    }

    @Test
    void createOrder_rejectsInactiveProduct() {
        Machine machine = createMachine(10L, 1L, "ONLINE", "ACTIVE");
        Product inactive = createProduct(30L, 1L, "Discontinued", "15000.00", "2.00", "INACTIVE");
        MachineSlot slot = createSlot(20L, machine, inactive, "50.00", MachineSlotStatus.AVAILABLE);

        when(machineRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(machine));
        when(machineSlotRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(slot));

        assertThrows(ResourceConflictException.class,
                () -> orderService.createOrder(new CreateOrderRequest(10L, 20L, 30L)));
    }

    @Test
    void createOrder_rejectsInsufficientInventory() {
        Machine machine = createMachine(10L, 1L, "ONLINE", "ACTIVE");
        Product product = createProduct(30L, 1L, "Ocean Mist", "15000.00", "2.50", "ACTIVE");
        MachineSlot slot = createSlot(20L, machine, product, "1.00", MachineSlotStatus.LOW_STOCK);

        when(machineRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(machine));
        when(machineSlotRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(slot));

        assertThrows(ResourceConflictException.class,
                () -> orderService.createOrder(new CreateOrderRequest(10L, 20L, 30L)));
    }

    @Test
    void processPaymentResult_successTransitionsToDispensingAndDispatchesOnce() {
        Order order = createOrderEntity(100L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_PENDING_PAYMENT,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));
        Machine machine = createMachine(10L, 1L, "ONLINE", "ACTIVE");
        Product product = createProduct(30L, 1L, "Ocean Mist", "15000.00", "2.00", "ACTIVE");
        MachineSlot slot = createSlot(20L, machine, product, "50.00", MachineSlotStatus.AVAILABLE);

        when(orderRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(order));
        when(machineRepository.findById(10L)).thenReturn(Optional.of(machine));
        when(machineSlotRepository.findById(20L)).thenReturn(Optional.of(slot));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResultEvent event = new PaymentResultEvent(
                100L, "PAY-001", PaymentResultEvent.STATUS_SUCCESS, new BigDecimal("15000.00"), "VND");

        Optional<DispenseDispatchPlan> planOpt = orderService.processPaymentResult(event);

        assertTrue(planOpt.isPresent());
        assertEquals(Order.STATUS_DISPENSING, order.getStatus());

        orderService.dispatchToIoT(planOpt.get());
        verify(dispensePort, times(1)).createCommand(new DispenseRequest(100L, 10L, 20L, new BigDecimal("2.00")));
    }

    @Test
    void processPaymentResult_duplicateEventDoesNotCreateSecondCommand() {
        Order alreadyDispensing = createOrderEntity(100L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_DISPENSING,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));
        when(orderRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(alreadyDispensing));

        PaymentResultEvent duplicateEvent = new PaymentResultEvent(
                100L, "PAY-001", PaymentResultEvent.STATUS_SUCCESS, new BigDecimal("15000.00"), "VND");

        Optional<DispenseDispatchPlan> planOpt = orderService.processPaymentResult(duplicateEvent);

        assertFalse(planOpt.isPresent());
        assertEquals(Order.STATUS_DISPENSING, alreadyDispensing.getStatus());
        verifyNoInteractions(dispensePort);
    }

    @Test
    void processPaymentResult_latePaymentAfterExpiryMovesToReviewWithoutDispensing() {
        Order expiredOrder = createOrderEntity(100L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_EXPIRED,
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(2));
        when(orderRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(expiredOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResultEvent lateEvent = new PaymentResultEvent(
                100L, "PAY-002", PaymentResultEvent.STATUS_SUCCESS, new BigDecimal("15000.00"), "VND");

        Optional<DispenseDispatchPlan> planOpt = orderService.processPaymentResult(lateEvent);

        assertFalse(planOpt.isPresent());
        assertEquals(Order.STATUS_REVIEW, expiredOrder.getStatus());
        verifyNoInteractions(dispensePort);
    }

    @Test
    void expirePendingOrders_marksExpiredOrders() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Order staleOrder = createOrderEntity(101L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_PENDING_PAYMENT,
                now.minusMinutes(1));
        when(orderRepository.findByStatusAndExpiresAtBefore(Order.STATUS_PENDING_PAYMENT, now))
                .thenReturn(List.of(staleOrder));
        when(orderRepository.findByIdForUpdate(101L)).thenReturn(Optional.of(staleOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        int expiredCount = orderService.expirePendingOrders(now);

        assertEquals(1, expiredCount);
        assertEquals(Order.STATUS_EXPIRED, staleOrder.getStatus());
    }

    @Test
    void processDispenseResult_successDeductsInventoryAndMarksDispensed() {
        Order order = createOrderEntity(100L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_DISPENSING,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));

        when(orderRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        orderService.processDispenseResult(new DispenseResultEvent(100L, 500L, DispenseResultEvent.STATUS_SUCCESS, null, 501L));

        verify(inventoryPort).recordSuccessfulDispense(501L);
        assertEquals(Order.STATUS_DISPENSED, order.getStatus());
    }

    @Test
    void processDispenseResult_failedMarksOrderFailedWithoutInventoryDeduction() {
        Order order = createOrderEntity(100L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_DISPENSING,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));
        when(orderRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        orderService.processDispenseResult(new DispenseResultEvent(100L, 500L, DispenseResultEvent.STATUS_FAILED, "NOZZLE_ERR", 501L));

        assertEquals(Order.STATUS_FAILED, order.getStatus());
        verifyNoInteractions(inventoryPort);
    }

    @Test
    void processDispenseResult_uncertainMarksOrderReviewWithoutInventoryDeduction() {
        Order order = createOrderEntity(100L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_DISPENSING,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));
        when(orderRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        orderService.processDispenseResult(new DispenseResultEvent(100L, 500L, DispenseResultEvent.STATUS_UNCERTAIN, "TIMEOUT", null));

        assertEquals(Order.STATUS_REVIEW, order.getStatus());
        verifyNoInteractions(inventoryPort);
    }

    @Test
    void processDispenseResult_inventoryDeductionFailurePropagatesForSeparateReviewTransaction() {
        Order order = createOrderEntity(100L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_DISPENSING,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));

        doThrow(new IllegalStateException("Inventory lock failed"))
                .when(inventoryPort).recordSuccessfulDispense(501L);

        assertThrows(IllegalStateException.class, () -> orderService.processDispenseResult(
                new DispenseResultEvent(100L, 500L, DispenseResultEvent.STATUS_SUCCESS, null, 501L)));

        assertEquals(Order.STATUS_DISPENSING, order.getStatus());
        verifyNoInteractions(orderRepository);
    }

    @Test
    void getOrder_enforcesTenantIsolation() {
        CurrentUserPrincipal brandAdminTenant2 = new CurrentUserPrincipal(
                5L, "brand2", 2L, "T2", Set.of("BRAND_ADMIN"));
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5);

        when(currentUserService.getCurrentUser()).thenReturn(brandAdminTenant2);
        when(orderRepository.searchEnrichedOrders(2L, null, null, 100L)).thenReturn(List.of());
        assertThrows(ResourceNotFoundException.class, () -> orderService.getOrder(100L));
    }


    @Test
    void getOrders_scopesBrandAdminToOwnTenantAndSuperAdminGlobal() {
        CurrentUserPrincipal brandAdminTenant2 =
                new CurrentUserPrincipal(
                        5L,
                        "brand2",
                        2L,
                        "T2",
                        Set.of("BRAND_ADMIN")
                );

        when(currentUserService.getCurrentUser())
                .thenReturn(brandAdminTenant2);

        when(orderRepository.searchEnrichedOrders(
                2L, 10L, "PAID", null
        )).thenReturn(List.of());

        List<OrderResponse> scoped =
                orderService.getOrders(10L, "paid");

        assertEquals(0, scoped.size());

        verify(orderRepository).searchEnrichedOrders(
                2L, 10L, "PAID", null
        );

        CurrentUserPrincipal superAdmin =
                new CurrentUserPrincipal(
                        1L,
                        "super",
                        null,
                        null,
                        Set.of("PLATFORM_SUPER_ADMIN")
                );

        when(currentUserService.getCurrentUser())
                .thenReturn(superAdmin);

        when(orderRepository.searchEnrichedOrders(
                null, null, null, null
        )).thenReturn(List.of());

        orderService.getOrders(null, null);

        verify(orderRepository).searchEnrichedOrders(
                null, null, null, null
        );
    }

    @Test
    void orderPort_getOrderByIdReturnsSnapshot() {
        Order order = createOrderEntity(100L, 1L, 10L, 20L, 30L, "15000.00", Order.STATUS_PAID,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        OrderSnapshot snapshot = orderService.getOrderById(100L);

        assertEquals(100L, snapshot.id());
        assertEquals(1L, snapshot.tenantId());
        assertEquals("Ocean Mist", snapshot.productNameSnapshot());
        assertEquals(Order.STATUS_PAID, snapshot.status());
    }

    //  BUSINESS CONTRACT HARDENING
    @Test
    void processPaymentResult_wrongAmountMovesToReview() {

        Order order = createOrderEntity(
                100L, 1L, 10L, 20L, 30L,
                "15000.00",
                Order.STATUS_PENDING_PAYMENT,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));

        when(orderRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(order));

        PaymentResultEvent event = new PaymentResultEvent(
                100L,
                "PAY-WRONG-AMOUNT",
                PaymentResultEvent.STATUS_SUCCESS,
                new BigDecimal("10000.00"),
                "VND");

        assertTrue(orderService.processPaymentResult(event).isEmpty());

        assertEquals(Order.STATUS_REVIEW, order.getStatus());

        verify(orderRepository).save(order);

        verifyNoInteractions(
                dispensePort,
                inventoryPort,
                machineRepository,
                machineSlotRepository);
    }

    @Test
    void processPaymentResult_wrongCurrencyMovesToReview() {

        Order order = createOrderEntity(
                100L, 1L, 10L, 20L, 30L,
                "15000.00",
                Order.STATUS_PENDING_PAYMENT,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));

        when(orderRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(order));

        PaymentResultEvent event = new PaymentResultEvent(
                100L,
                "PAY-WRONG-CURRENCY",
                PaymentResultEvent.STATUS_SUCCESS,
                new BigDecimal("15000.00"),
                "USD");

        assertTrue(orderService.processPaymentResult(event).isEmpty());

        assertEquals(Order.STATUS_REVIEW, order.getStatus());

        verify(orderRepository).save(order);

        verifyNoInteractions(dispensePort, inventoryPort);
    }

    @Test
    void processPaymentResult_expiredPendingOrderMovesToReview() {

        Order order = createOrderEntity(
                100L, 1L, 10L, 20L, 30L,
                "15000.00",
                Order.STATUS_PENDING_PAYMENT,
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(2));

        when(orderRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(order));

        PaymentResultEvent event = new PaymentResultEvent(
                100L,
                "PAY-LATE",
                PaymentResultEvent.STATUS_SUCCESS,
                new BigDecimal("15000.00"),
                "VND");

        assertTrue(orderService.processPaymentResult(event).isEmpty());

        assertEquals(Order.STATUS_REVIEW, order.getStatus());

        verify(orderRepository).save(order);

        verifyNoInteractions(
                dispensePort,
                inventoryPort,
                machineRepository,
                machineSlotRepository);
    }

    @Test
    void processPaymentResult_machineOfflineAfterPaymentMovesToReview() {

        Order order = createOrderEntity(
                100L, 1L, 10L, 20L, 30L,
                "15000.00",
                Order.STATUS_PENDING_PAYMENT,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));

        Machine machine = createMachine(
                10L, 1L, "OFFLINE", "ACTIVE");

        Product product = createProduct(
                30L, 1L, "Ocean Mist",
                "15000.00", "2.00", "ACTIVE");

        MachineSlot slot = createSlot(
                20L, machine, product,
                "50.00", MachineSlotStatus.AVAILABLE);

        when(orderRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(order));

        when(machineRepository.findById(10L))
                .thenReturn(Optional.of(machine));

        when(machineSlotRepository.findById(20L))
                .thenReturn(Optional.of(slot));

        PaymentResultEvent event = new PaymentResultEvent(
                100L,
                "PAY-OFFLINE",
                PaymentResultEvent.STATUS_SUCCESS,
                new BigDecimal("15000.00"),
                "VND");

        assertTrue(orderService.processPaymentResult(event).isEmpty());

        assertEquals(Order.STATUS_REVIEW, order.getStatus());

        verifyNoInteractions(dispensePort, inventoryPort);
    }

    @Test
    void processPaymentResult_insufficientInventoryAfterPaymentMovesToReview() {

        Order order = createOrderEntity(
                100L, 1L, 10L, 20L, 30L,
                "15000.00",
                Order.STATUS_PENDING_PAYMENT,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));

        Machine machine = createMachine(
                10L, 1L, "ONLINE", "ACTIVE");

        Product product = createProduct(
                30L, 1L, "Ocean Mist",
                "15000.00", "2.00", "ACTIVE");

        MachineSlot slot = createSlot(
                20L, machine, product,
                "1.00", MachineSlotStatus.LOW_STOCK);

        when(orderRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(order));

        when(machineRepository.findById(10L))
                .thenReturn(Optional.of(machine));

        when(machineSlotRepository.findById(20L))
                .thenReturn(Optional.of(slot));

        PaymentResultEvent event = new PaymentResultEvent(
                100L,
                "PAY-LOW-STOCK",
                PaymentResultEvent.STATUS_SUCCESS,
                new BigDecimal("15000.00"),
                "VND");

        assertTrue(orderService.processPaymentResult(event).isEmpty());

        assertEquals(Order.STATUS_REVIEW, order.getStatus());

        verifyNoInteractions(dispensePort, inventoryPort);
    }

    @Test
    void processPaymentResult_unreconciledCommandMovesToReview() {

        Order order = createOrderEntity(
                100L, 1L, 10L, 20L, 30L,
                "15000.00",
                Order.STATUS_PENDING_PAYMENT,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));

        Machine machine = createMachine(
                10L, 1L, "ONLINE", "ACTIVE");

        Product product = createProduct(
                30L, 1L, "Ocean Mist",
                "15000.00", "2.00", "ACTIVE");

        MachineSlot slot = createSlot(
                20L, machine, product,
                "50.00", MachineSlotStatus.AVAILABLE);

        when(orderRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(order));

        when(machineRepository.findById(10L))
                .thenReturn(Optional.of(machine));

        when(machineSlotRepository.findById(20L))
                .thenReturn(Optional.of(slot));

        when(inventoryPort.hasUnreconciledCommands(20L))
                .thenReturn(true);

        PaymentResultEvent event = new PaymentResultEvent(
                100L,
                "PAY-UNRECONCILED",
                PaymentResultEvent.STATUS_SUCCESS,
                new BigDecimal("15000.00"),
                "VND");

        assertTrue(orderService.processPaymentResult(event).isEmpty());

        assertEquals(Order.STATUS_REVIEW, order.getStatus());

        verify(inventoryPort).hasUnreconciledCommands(20L);

        verifyNoInteractions(dispensePort);
    }

    // CONCURRENCY & STOCK PROTECTION
    @Test
    void createOrder_rejectsSlotWithActiveOrder() {

        Machine machine = createMachine(10L, 1L, "ONLINE", "ACTIVE");

        Product product = createProduct(
                30L, 1L, "Ocean Mist",
                "15000.00", "2.00", "ACTIVE");

        MachineSlot slot = createSlot(20L, machine, product, "2.00", MachineSlotStatus.LOW_STOCK);

        when(machineRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(machine));

        when(machineSlotRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(slot));

        when(orderRepository.countActiveOrdersBySlotId(
                eq(20L), any(LocalDateTime.class)))
                .thenReturn(1L);

        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> orderService.createOrder(
                        new CreateOrderRequest(10L, 20L, 30L)));

        assertEquals(
                "Slot already has an active order",
                exception.getMessage());

        verify(orderRepository, never()).save(any(Order.class));

        verifyNoInteractions(kioskTokenService, dispensePort);
    }

    @Test
    void createOrder_rejectsSlotWithUnreconciledCommand() {

        Machine machine = createMachine(
                10L, 1L, "ONLINE", "ACTIVE");

        Product product = createProduct(
                30L, 1L, "Ocean Mist",
                "15000.00", "2.00", "ACTIVE");

        MachineSlot slot = createSlot(
                20L, machine, product,
                "50.00", MachineSlotStatus.AVAILABLE);

        when(machineRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(machine));

        when(machineSlotRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(slot));

        when(inventoryPort.hasUnreconciledCommands(20L))
                .thenReturn(true);

        assertThrows(
                ResourceConflictException.class,
                () -> orderService.createOrder(
                        new CreateOrderRequest(10L, 20L, 30L)));

        verify(orderRepository, never()).save(any(Order.class));

        verifyNoInteractions(kioskTokenService, dispensePort);
    }

    @Test
    void createOrder_allowsSlotWithoutActiveOrder() {

        Machine machine = createMachine(
                10L, 1L, "ONLINE", "ACTIVE");

        Product product = createProduct(
                30L, 1L, "Ocean Mist",
                "15000.00", "2.00", "ACTIVE");

        MachineSlot slot = createSlot(
                20L, machine, product,
                "2.00", MachineSlotStatus.LOW_STOCK);

        when(machineRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(machine));

        when(machineSlotRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(slot));

        when(orderRepository.countActiveOrdersBySlotId(
                eq(20L), any(LocalDateTime.class)))
                .thenReturn(0L);

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> {
                    Order order = invocation.getArgument(0);
                    order.setId(100L);
                    return order;
                });

        when(kioskTokenService.issue(100L))
                .thenReturn("kiosk-token");

        CreateOrderResponse response = orderService.createOrder(
                new CreateOrderRequest(10L, 20L, 30L));

        assertNotNull(response);

        assertEquals(100L, response.id());

        assertEquals(
                Order.STATUS_PENDING_PAYMENT,
                response.status());

        assertEquals("kiosk-token", response.accessToken());

        verify(machineRepository).findByIdForUpdate(10L);

        verify(machineSlotRepository).findByIdForUpdate(20L);

        verify(orderRepository).countActiveOrdersBySlotId(
                eq(20L), any(LocalDateTime.class));

        verify(orderRepository).save(any(Order.class));
    }


    // =====================================================
    // KIOSK ORDER ACCESS SECURITY
    // =====================================================

    @Test
    void getKioskOrder_validTokenReturnsOrderWithoutNewToken() {

        Order order = createOrderEntity(
                100L, 1L, 10L, 20L, 30L,
                "15000.00",
                Order.STATUS_PENDING_PAYMENT,
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));

        when(kioskTokenService.verify("valid-token", 100L))
                .thenReturn(true);

        when(orderRepository.findById(100L))
                .thenReturn(Optional.of(order));

        CreateOrderResponse response = orderService.getKioskOrder(
                100L, "valid-token");

        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals(10L, response.machineId());
        assertEquals(20L, response.slotId());
        assertEquals(30L, response.productId());

        assertEquals(
                Order.STATUS_PENDING_PAYMENT,
                response.status());

        assertNull(response.accessToken());

        verify(kioskTokenService)
                .verify("valid-token", 100L);

        verify(kioskTokenService, never())
                .issue(any(Long.class));

        verify(orderRepository).findById(100L);
    }

    @Test
    void getKioskOrder_invalidTokenRejectedBeforeDatabaseQuery() {

        when(kioskTokenService.verify("invalid-token", 100L))
                .thenReturn(false);

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getKioskOrder(
                        100L, "invalid-token"));

        assertEquals(
                "Order not found",
                exception.getMessage());

        verifyNoInteractions(orderRepository);
    }

    @Test
    void getKioskOrder_missingTokenRejected() {

        when(kioskTokenService.verify(null, 100L))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getKioskOrder(100L, null));

        verifyNoInteractions(orderRepository);
    }

    @Test
    void getKioskOrder_blankTokenRejected() {

        when(kioskTokenService.verify("", 100L))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getKioskOrder(100L, ""));

        verifyNoInteractions(orderRepository);
    }

    @Test
    void getKioskOrder_tokenForAnotherOrderRejected() {

        when(kioskTokenService.verify("order-100-token", 101L))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getKioskOrder(
                        101L, "order-100-token"));

        verifyNoInteractions(orderRepository);
    }

    @Test
    void getKioskOrder_validTokenButMissingOrderReturnsNotFound() {

        when(kioskTokenService.verify("valid-token", 999L))
                .thenReturn(true);

        when(orderRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getKioskOrder(
                        999L, "valid-token"));

        assertEquals(
                "Order not found",
                exception.getMessage());

        verify(orderRepository).findById(999L);
    }


    private Machine createMachine(Long id, Long tenantId, String conn, String op) {
        Machine m = new Machine();
        m.setId(id);
        m.setTenantId(tenantId);
        m.setConnectionStatus(conn);
        m.setOperationalStatus(op);
        return m;
    }

    private Product createProduct(Long id, Long tenantId, String name, String price, String sprayVol, String status) {
        Product p = new Product();
        try {
            var field = Product.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(p, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        p.setTenantId(tenantId);
        p.setName(name);
        p.setPrice(new BigDecimal(price));
        p.setVolumePerSprayMl(new BigDecimal(sprayVol));
        p.setStatus(status);
        return p;
    }

    private MachineSlot createSlot(Long id, Machine machine, Product product, String currentVol, MachineSlotStatus status) {
        MachineSlot s = new MachineSlot();
        s.setId(id);
        s.setMachine(machine);
        s.setSlotNumber(1);
        s.setProduct(product);
        s.setCurrentVolumeMl(new BigDecimal(currentVol));
        s.setStatus(status);
        return s;
    }

    private Order createOrderEntity(Long id, Long tenantId, Long machineId, Long slotId, Long productId,
                                    String price, String status, LocalDateTime expiresAt) {
        Order o = new Order();
        o.setId(id);
        o.setTenantId(tenantId);
        o.setMachineId(machineId);
        o.setSlotId(slotId);
        o.setProductId(productId);
        o.setProductNameSnapshot("Ocean Mist");
        o.setUnitPrice(new BigDecimal(price));
        o.setCurrency("VND");
        o.setStatus(status);
        o.setExpiresAt(expiresAt);
        return o;
    }
}
