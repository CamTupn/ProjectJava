package com.scentstation.service;

import com.scentstation.common.security.*;
import com.scentstation.contract.InventoryPort;
import com.scentstation.dto.request.DispenseReconciliationRequest;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class DispenseReconciliationServiceTest {
    private final DispenseCommandRepository commands = mock(DispenseCommandRepository.class);
    private final DispenseExecutionRepository executions = mock(DispenseExecutionRepository.class);
    private final MachineRepository machines = mock(MachineRepository.class);
    private final MachineSlotRepository slots = mock(MachineSlotRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final DeviceEventRepository events = mock(DeviceEventRepository.class);
    private final InventoryPort inventory = mock(InventoryPort.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final CurrentUserService users = mock(CurrentUserService.class);
    private final DispenseReconciliationService service = new DispenseReconciliationService(
            commands, executions, machines, slots, orders, events, inventory, audit, users);
    private final Machine machine = new Machine();
    private final MachineSlot slot = new MachineSlot();
    private final DispenseCommand command = new DispenseCommand();
    private final DeviceEvent event = new DeviceEvent();
    private final BigDecimal volume = new BigDecimal("0.15");

    @BeforeEach void setup() {
        machine.setId(2L); machine.setTenantId(3L);
        slot.setId(4L); slot.setMachine(machine);
        command.setId(1L); command.setMachine(machine); command.setSlot(slot);
        command.setCommandToken("token-1"); command.setVolumeMl(volume);
        command.setCommandType(DispenseCommandType.DIAGNOSTIC);
        command.setStatus(DispenseCommandStatus.UNCERTAIN);
        event.setMachine(machine); event.setEventType("RESULT");
        event.setMessage("Command result [token-1]: SUCCESS");
        event.setPayload("{\"volumeDispensedMl\":0.15}");
        var candidate = mock(DispenseCommandRepository.DispatchCandidate.class);
        when(candidate.getMachineId()).thenReturn(2L);
        when(candidate.getSlotId()).thenReturn(4L);
        // Diagnostic commands are not associated with an order. Mockito defaults Long to 0L.
        when(candidate.getOrderId()).thenReturn((Long) null);
        when(commands.findReconciliationCandidate(1L)).thenReturn(Optional.of(candidate));
        when(machines.findByIdForUpdate(2L)).thenReturn(Optional.of(machine));
        when(slots.findByIdForUpdate(4L)).thenReturn(Optional.of(slot));
        when(commands.findByIdForUpdate(1L)).thenReturn(Optional.of(command));
        when(events.findById(5L)).thenReturn(Optional.of(event));
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"manager",3L,"T",Set.of("OPERATIONS_MANAGER")));
        when(executions.findByCommand_Id(1L)).thenReturn(Optional.empty());
    }

    private DispenseReconciliationRequest success() {
        return new DispenseReconciliationRequest(DispenseReconciliationRequest.Outcome.SUCCESS, volume,
                ReconciliationReason.DEVICE_RESULT_VERIFIED, ReconciliationEvidenceType.DEVICE_EVENT,5L);
    }

    @Test void technicianCannotResolve() {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"tech",3L,"T",Set.of("TECHNICIAN")));
        assertThrows(AccessDeniedException.class, () -> service.reconcile(1L,success()));
        verifyNoInteractions(commands, inventory, audit);
    }
    @Test void otherTenantCannotResolve() {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"other",99L,"X",Set.of("BRAND_ADMIN")));
        assertThrows(ResourceNotFoundException.class, () -> service.reconcile(1L,success()));
        verifyNoInteractions(slots, inventory, audit);
    }
    @Test void oldEventWithoutVolumeCannotResolve() {
        event.setPayload(null);
        assertThrows(ResourceConflictException.class, () -> service.reconcile(1L,success()));
        assertEquals(DispenseCommandStatus.UNCERTAIN,command.getStatus());
        verifyNoInteractions(inventory,audit);
    }
    @Test void unrelatedEventCannotResolve() {
        event.setMessage("Command result [other-token]: SUCCESS");
        assertThrows(ResourceConflictException.class, () -> service.reconcile(1L,success()));
        verifyNoInteractions(inventory,audit);
    }
    @Test void mismatchedVolumeCannotResolve() {
        event.setPayload("{\"volumeDispensedMl\":0.10}");
        assertThrows(ResourceConflictException.class, () -> service.reconcile(1L,success()));
        verifyNoInteractions(inventory,audit);
    }
    @Test void failedResultNeverDeductsStock() {
        event.setMessage("Command result [token-1]: FAILED");
        event.setPayload("{\"volumeDispensedMl\":0}");
        var saved = mock(DispenseExecution.class);
        when(saved.getId()).thenReturn(8L);
        when(executions.saveAndFlush(any(DispenseExecution.class))).thenAnswer(inv -> {
            DispenseExecution e = inv.getArgument(0);
            assertEquals(DispenseExecutionStatus.FAILED,e.getExecutionStatus());
            return saved;
        });
        var request = new DispenseReconciliationRequest(DispenseReconciliationRequest.Outcome.FAILED,BigDecimal.ZERO,
                ReconciliationReason.DISPENSE_FAILURE_VERIFIED,ReconciliationEvidenceType.DEVICE_EVENT,5L);
        assertEquals("FAILED",service.reconcile(1L,request).status());
        verifyNoInteractions(orders);
        verify(inventory,never()).recordSuccessfulDispense(anyLong());
        verify(audit).record(eq(AuditAction.RECONCILE_DISPENSE),eq("DISPENSE_COMMAND"),eq(1L),eq(3L),eq(7L),anyMap(),anyMap());
    }
    @Test void successUsesExistingIdempotentInventoryPort() {
        var saved = mock(DispenseExecution.class);
        when(saved.getId()).thenReturn(8L);
        when(executions.saveAndFlush(any(DispenseExecution.class))).thenAnswer(inv -> {
            DispenseExecution e = inv.getArgument(0);
            assertEquals(DispenseExecutionStatus.SUCCESS,e.getExecutionStatus());
            return saved;
        });
        when(inventory.recordSuccessfulDispense(8L)).thenReturn(Optional.empty());
        assertEquals("SUCCESS",service.reconcile(1L,success()).status());
        verifyNoInteractions(orders);
        verify(inventory).recordSuccessfulDispense(8L);
        verify(audit).record(eq(AuditAction.RECONCILE_DISPENSE),eq("DISPENSE_COMMAND"),eq(1L),eq(3L),eq(7L),anyMap(),anyMap());
    }
    @Test void publicReconcileCannotBypassTechnicalApproval() {
        var request = new DispenseReconciliationRequest(DispenseReconciliationRequest.Outcome.SUCCESS,volume,
                ReconciliationReason.TECHNICAL_VERIFICATION_APPROVED,ReconciliationEvidenceType.TECHNICAL_VERIFICATION,5L);
        assertThrows(ResourceConflictException.class,()->service.reconcile(1L,request));
        verifyNoInteractions(commands,inventory,audit);
    }
    @Test void approvedTechnicalResultPreservesProvenanceAndDeductsOnceThroughPort() {
        var saved = mock(DispenseExecution.class);
        when(saved.getId()).thenReturn(8L);
        when(executions.saveAndFlush(any(DispenseExecution.class))).thenAnswer(inv -> {
            DispenseExecution e = inv.getArgument(0);
            assertEquals(DispenseExecutionStatus.SUCCESS,e.getExecutionStatus());
            assertTrue(e.getHardwareTelemetry().contains("APPROVED_TECHNICAL_VERIFICATION"));
            assertTrue(e.getHardwareTelemetry().contains("\"verificationId\":5"));
            return saved;
        });
        when(inventory.recordSuccessfulDispense(8L)).thenReturn(Optional.empty());
        var request = new DispenseReconciliationRequest(DispenseReconciliationRequest.Outcome.SUCCESS,volume,
                ReconciliationReason.TECHNICAL_VERIFICATION_APPROVED,ReconciliationEvidenceType.TECHNICAL_VERIFICATION,5L);
        assertEquals("SUCCESS",service.reconcileApprovedTechnical(1L,request).status());
        verify(inventory).recordSuccessfulDispense(8L);
        verifyNoInteractions(events);
    }
}
