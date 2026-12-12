package com.scentstation.service;

import com.scentstation.common.security.*;
import com.scentstation.dto.request.*;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderReconciliationServiceTest {
    private final OrderRepository orders = mock(OrderRepository.class);
    private final MachineRepository machines = mock(MachineRepository.class);
    private final MachineSlotRepository slots = mock(MachineSlotRepository.class);
    private final DispenseCommandRepository commands = mock(DispenseCommandRepository.class);
    private final DispenseExecutionRepository executions = mock(DispenseExecutionRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final DispenseReconciliationService dispense = mock(DispenseReconciliationService.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final CurrentUserService users = mock(CurrentUserService.class);
    private final OrderReconciliationService service = new OrderReconciliationService(orders, machines, slots,
            commands, executions, payments, dispense, audit, users);
    private final Order order = new Order();
    private final Machine machine = new Machine();
    private final MachineSlot slot = new MachineSlot();
    private final DispenseCommand command = new DispenseCommand();
    private final DispenseExecution execution = new DispenseExecution();
    private final Payment payment = new Payment();
    private final BigDecimal volume = new BigDecimal("0.15");

    @BeforeEach void setup() {
        order.setId(1L); order.setTenantId(3L); order.setMachineId(2L); order.setSlotId(4L);
        order.setStatus(Order.STATUS_REVIEW); order.setUnitPrice(new BigDecimal("15000")); order.setCurrency("VND");
        order.setExpiresAt(LocalDateTime.of(2026, 12, 11, 12, 0));
        machine.setId(2L); machine.setTenantId(3L); slot.setId(4L); slot.setMachine(machine);
        command.setId(5L); command.setOrder(order); command.setMachine(machine); command.setSlot(slot);
        command.setCommandType(DispenseCommandType.CUSTOMER_ORDER); command.setVolumeMl(volume);
        command.setStatus(DispenseCommandStatus.SUCCESS);
        ReflectionTestUtils.setField(execution, "id", 6L); execution.setCommand(command);
        execution.setExecutionStatus(DispenseExecutionStatus.SUCCESS);
        payment.setId(8L); payment.setOrder(order); payment.setStatus(PaymentStatus.SUCCESS);
        payment.setAmount(order.getUnitPrice()); payment.setCurrency("VND"); payment.setPaidAt(order.getExpiresAt().minusMinutes(1));
        var candidate = mock(OrderRepository.ReconciliationCandidate.class);
        when(candidate.getTenantId()).thenReturn(3L); when(candidate.getMachineId()).thenReturn(2L);
        when(candidate.getSlotId()).thenReturn(4L);
        when(orders.findReconciliationCandidate(1L)).thenReturn(Optional.of(candidate));
        when(machines.findByIdForUpdate(2L)).thenReturn(Optional.of(machine));
        when(slots.findByIdForUpdate(4L)).thenReturn(Optional.of(slot));
        when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(commands.findByOrderIdForUpdate(1L)).thenReturn(Optional.of(command));
        when(executions.findByCommand_Id(5L)).thenReturn(Optional.of(execution));
        when(payments.findByOrder_IdOrderByCreatedAtDesc(1L)).thenReturn(List.of(payment));
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"manager",3L,"T",Set.of("OPERATIONS_MANAGER")));
    }
    private OrderReconciliationRequest success() {
        return new OrderReconciliationRequest(ReconciliationReason.DEVICE_RESULT_VERIFIED, ReconciliationEvidenceType.DISPENSE_EXECUTION,6L);
    }
    @Test void verifiedSuccessClosesOrderAndRecordsAudit() {
        when(dispense.reconcile(eq(5L), any())).thenReturn(new DispenseReconciliationService.Result(5L,6L,"SUCCESS",true,false));
        var result = service.reconcile(1L,success());
        assertEquals(Order.STATUS_DISPENSED, order.getStatus()); assertTrue(result.orderChanged()); assertTrue(result.inventoryChanged());
        verify(orders).saveAndFlush(order);
        verify(audit).record(eq(AuditAction.RECONCILE_ORDER),eq("ORDER"),eq(1L),eq(3L),eq(7L),anyMap(),anyMap());
        verify(dispense).reconcile(5L,new DispenseReconciliationRequest(DispenseReconciliationRequest.Outcome.SUCCESS,volume,
                ReconciliationReason.DEVICE_RESULT_VERIFIED,ReconciliationEvidenceType.DISPENSE_EXECUTION,6L));
    }
    @Test void replayDoesNotWriteAuditOrOrderAgain() {
        order.setStatus(Order.STATUS_DISPENSED);
        when(dispense.reconcile(eq(5L),any())).thenReturn(new DispenseReconciliationService.Result(5L,6L,"SUCCESS",false,false));
        assertFalse(service.reconcile(1L,success()).orderChanged());
        verify(orders,never()).saveAndFlush(any()); verifyNoInteractions(audit);
    }
    @Test void latePaymentRemainsReview() {
        payment.setPaidAt(order.getExpiresAt());
        var result = service.reconcile(1L,new OrderReconciliationRequest(ReconciliationReason.LATE_PAYMENT,ReconciliationEvidenceType.PAYMENT,8L));
        assertEquals("PAYMENT_REVIEW_REQUIRED",result.disposition()); assertEquals(Order.STATUS_REVIEW,order.getStatus());
        assertThrows(ResourceConflictException.class,()->service.reconcile(1L,success()));
        verifyNoInteractions(dispense,audit); verify(orders,never()).saveAndFlush(any());
    }
    @Test void mismatchCannotCloseOrder() {
        payment.setAmount(BigDecimal.ONE);
        assertThrows(ResourceConflictException.class,()->service.reconcile(1L,success()));
        assertEquals("PAYMENT_REVIEW_REQUIRED",service.reconcile(1L,new OrderReconciliationRequest(
                ReconciliationReason.PAYMENT_MISMATCH,ReconciliationEvidenceType.PAYMENT,8L)).disposition());
        verifyNoInteractions(dispense,audit);
    }
    @Test void uncertainCannotCloseOrder() {
        command.setStatus(DispenseCommandStatus.UNCERTAIN); execution.setExecutionStatus(DispenseExecutionStatus.UNCERTAIN);
        assertThrows(ResourceConflictException.class,()->service.reconcile(1L,success())); verifyNoInteractions(dispense,audit);
    }
    @Test void paidFailureDoesNotPretendToRefund() {
        command.setStatus(DispenseCommandStatus.FAILED); execution.setExecutionStatus(DispenseExecutionStatus.FAILED);
        var r = service.reconcile(1L,new OrderReconciliationRequest(ReconciliationReason.DISPENSE_FAILURE_VERIFIED,
                ReconciliationEvidenceType.DISPENSE_EXECUTION,6L));
        assertEquals("PAYMENT_REVIEW_REQUIRED",r.disposition()); assertEquals(PaymentStatus.SUCCESS,payment.getStatus());
        assertEquals(Order.STATUS_REVIEW,order.getStatus()); verifyNoInteractions(dispense,audit);
    }
    @Test void failedWithoutSuccessfulPaymentCanClose() {
        command.setStatus(DispenseCommandStatus.FAILED); execution.setExecutionStatus(DispenseExecutionStatus.FAILED);
        payment.setStatus(PaymentStatus.FAILED);
        when(dispense.reconcile(eq(5L),any())).thenReturn(new DispenseReconciliationService.Result(5L,6L,"FAILED",false,false));
        var r = service.reconcile(1L,new OrderReconciliationRequest(ReconciliationReason.DISPENSE_FAILURE_VERIFIED,
                ReconciliationEvidenceType.DISPENSE_EXECUTION,6L));
        assertEquals(Order.STATUS_FAILED,r.status()); assertFalse(r.inventoryChanged());
    }
    private OrderReconciliationRequest mockClosure() {
        return new OrderReconciliationRequest(ReconciliationReason.MOCK_PAYMENT_REVIEW_CLOSED,
                ReconciliationEvidenceType.DISPENSE_EXECUTION, 6L);
    }
    private void mockFailure() {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"brand",3L,"T",Set.of("BRAND_ADMIN")));
        command.setStatus(DispenseCommandStatus.FAILED);
        execution.setExecutionStatus(DispenseExecutionStatus.FAILED);
        payment.setProvider("MOCK");
    }
    @Test void mockRefundPreservesOriginalReferenceAndIsIdempotent() {
        mockFailure();
        when(dispense.reconcile(eq(5L),any())).thenReturn(new DispenseReconciliationService.Result(5L,6L,"FAILED",false,false));
        var first = service.reconcile(1L,mockClosure());
        assertEquals(Order.STATUS_REFUNDED,first.status()); assertTrue(first.orderChanged()); assertFalse(first.inventoryChanged());
        assertEquals(PaymentStatus.REFUNDED,payment.getStatus());
        assertFalse(service.reconcile(1L,mockClosure()).orderChanged());
        verify(payments,times(1)).saveAndFlush(payment);
        verify(orders,times(1)).saveAndFlush(order);
        verify(audit,times(1)).record(eq(AuditAction.RECONCILE_ORDER),eq("ORDER"),eq(1L),eq(3L),eq(7L),anyMap(),anyMap());
    }
    @Test void previouslyFailedOrderCanReceiveMockRefund() {
        mockFailure(); order.setStatus(Order.STATUS_FAILED);
        when(dispense.reconcile(eq(5L),any())).thenReturn(new DispenseReconciliationService.Result(5L,6L,"FAILED",false,false));
        var result = service.reconcile(1L,new OrderReconciliationRequest(ReconciliationReason.MOCK_REFUND_VERIFIED_FAILURE,
                ReconciliationEvidenceType.DISPENSE_EXECUTION,6L));
        assertEquals("MOCK_REFUNDED",result.disposition());
        assertEquals(PaymentStatus.REFUNDED,payment.getStatus());
        assertTrue(result.orderChanged());
        assertEquals(Order.STATUS_REFUNDED, order.getStatus());
        verify(payments).saveAndFlush(payment);
        verify(orders).saveAndFlush(order);
    }
    @Test void legacyRefundSynchronizesOrderWithoutRefundingAgain() {
        mockFailure(); order.setStatus(Order.STATUS_FAILED); payment.setStatus(PaymentStatus.REFUNDED);
        when(dispense.reconcile(eq(5L),any())).thenReturn(new DispenseReconciliationService.Result(5L,6L,"FAILED",false,false));
        assertEquals(Order.STATUS_REFUNDED,service.reconcile(1L,mockClosure()).status());
        verify(payments,never()).saveAndFlush(any());
        verify(orders).saveAndFlush(order);
        assertFalse(service.reconcile(1L,mockClosure()).orderChanged());
    }
    @Test void mockClosureRejectsRealPayment() {
        mockFailure(); payment.setProvider("REAL");
        assertThrows(ResourceConflictException.class,()->service.reconcile(1L,mockClosure())); verifyNoInteractions(dispense,audit);
    }
    @Test void mockClosureRejectsUncertain() {
        mockFailure(); command.setStatus(DispenseCommandStatus.UNCERTAIN);
        assertThrows(ResourceConflictException.class,()->service.reconcile(1L,mockClosure())); verifyNoInteractions(dispense,audit);
    }
    @Test void mockClosureRejectsLatePayment() {
        mockFailure(); payment.setPaidAt(order.getExpiresAt());
        assertThrows(ResourceConflictException.class,()->service.reconcile(1L,mockClosure())); verifyNoInteractions(dispense,audit);
    }
    @Test void mockClosureAllowsOperationsManager() {
        mockFailure(); when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"manager",3L,"T",Set.of("OPERATIONS_MANAGER")));
        when(dispense.reconcile(eq(5L),any())).thenReturn(new DispenseReconciliationService.Result(5L,6L,"FAILED",false,false));
        assertEquals(Order.STATUS_REFUNDED, service.reconcile(1L,mockClosure()).status());
        assertEquals(PaymentStatus.REFUNDED,payment.getStatus());
        assertFalse(service.reconcile(1L,mockClosure()).orderChanged());
        verify(payments,times(1)).saveAndFlush(payment);
    }
    @Test void foreignEvidenceCannotCloseOrder() {
        assertThrows(ResourceConflictException.class,()->service.reconcile(1L,new OrderReconciliationRequest(
                ReconciliationReason.DEVICE_RESULT_VERIFIED,ReconciliationEvidenceType.DISPENSE_EXECUTION,99L)));
        verifyNoInteractions(dispense,audit);
    }
    @Test void otherTenantCannotAccessOrder() {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"other",99L,"X",Set.of("BRAND_ADMIN")));
        assertThrows(ResourceNotFoundException.class,()->service.reconcile(1L,success())); verifyNoInteractions(machines,slots,dispense,audit);
    }
    @Test void technicianCannotReconcile() {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"tech",3L,"T",Set.of("TECHNICIAN")));
        assertThrows(AccessDeniedException.class,()->service.reconcile(1L,success())); verifyNoInteractions(orders,dispense,audit);
    }
}
