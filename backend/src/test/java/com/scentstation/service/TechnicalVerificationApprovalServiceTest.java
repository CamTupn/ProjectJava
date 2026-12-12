package com.scentstation.service;

import com.scentstation.common.security.*;
import com.scentstation.dto.request.*;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class TechnicalVerificationApprovalServiceTest {
    private final DispenseCommandRepository commands = mock(DispenseCommandRepository.class);
    private final MachineRepository machines = mock(MachineRepository.class);
    private final MachineSlotRepository slots = mock(MachineSlotRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final AuditLogRepository records = mock(AuditLogRepository.class);
    private final MaintenanceLogRepository logs = mock(MaintenanceLogRepository.class);
    private final MaintenanceTicketRepository tickets = mock(MaintenanceTicketRepository.class);
    private final DeviceEventRepository events = mock(DeviceEventRepository.class);
    private final DispenseReconciliationService dispense = mock(DispenseReconciliationService.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final CurrentUserService users = mock(CurrentUserService.class);
    private final TechnicalVerificationApprovalService service = new TechnicalVerificationApprovalService(
            commands, machines, slots, orders, records, logs, tickets, events, dispense, audit, users);
    private final DispenseCommand command = new DispenseCommand();
    private final AuditLog report = new AuditLog();
    private final MaintenanceLog log = new MaintenanceLog();
    private final MaintenanceTicket ticket = new MaintenanceTicket();
    private final BigDecimal volume = new BigDecimal("0.12");
    private final LocalDateTime time = LocalDateTime.of(2026, 12, 1, 0, 0);
    private final TechnicalVerificationDecisionRequest approve = new TechnicalVerificationDecisionRequest(
            TechnicalVerificationDecisionRequest.Decision.APPROVE, null);
    private final TechnicalVerificationDecisionRequest reject = new TechnicalVerificationDecisionRequest(
            TechnicalVerificationDecisionRequest.Decision.REJECT,
            TechnicalVerificationDecisionRequest.RejectionReason.INSUFFICIENT_EVIDENCE);

    @BeforeEach void setup() {
        Machine machine = new Machine(); machine.setId(2L); machine.setTenantId(3L);
        MachineSlot slot = new MachineSlot(); slot.setId(4L); slot.setMachine(machine);
        command.setId(1L); command.setMachine(machine); command.setSlot(slot); command.setCommandToken("t1");
        command.setCommandType(DispenseCommandType.DIAGNOSTIC); command.setStatus(DispenseCommandStatus.UNCERTAIN);
        command.setVolumeMl(volume); command.setCreatedAt(time);
        var candidate = mock(DispenseCommandRepository.DispatchCandidate.class);
        when(candidate.getMachineId()).thenReturn(2L); when(candidate.getSlotId()).thenReturn(4L);
        when(candidate.getOrderId()).thenReturn((Long) null);
        when(commands.findReconciliationCandidate(1L)).thenReturn(Optional.of(candidate));
        when(machines.findByIdForUpdate(2L)).thenReturn(Optional.of(machine));
        when(slots.findByIdForUpdate(4L)).thenReturn(Optional.of(slot));
        when(commands.findByIdForUpdate(1L)).thenReturn(Optional.of(command));
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"manager",3L,"T",Set.of("OPERATIONS_MANAGER")));
        report.setAction(AuditAction.SUBMIT_TECHNICAL_VERIFICATION.name());
        report.setEntityType(AuditAction.ENTITY_DISPENSE_COMMAND); report.setEntityId(1L); report.setTenantId(3L); report.setUserId(8L);
        ReflectionTestUtils.setField(report,"createdAt",time.plusHours(2));
        setOutcome("SUCCESS","0.12");
        when(records.findById(5L)).thenReturn(Optional.of(report));
        log.setId(9L); log.setTicketId(10L); log.setPerformedByUserId(8L); log.setAction("WORK_LOG");
        log.setCreatedAt(time.plusHours(1)); log.setDescription("{\"description\":\"[DISPENSE #1] inspected command-specific device journal\"}");
        ticket.setMachineId(2L); ticket.setTenantId(3L); ticket.setAssignedToUserId(8L); ticket.setStatus(MaintenanceTicketStatus.RESOLVED);
        when(logs.findById(9L)).thenReturn(Optional.of(log));
        when(tickets.findByIdAndTenantIdAndAssignedToUserId(10L,3L,8L)).thenReturn(Optional.of(ticket));
        when(events.findReconciliationEvidence(eq(2L),anyString(),anyString(),eq(PageRequest.of(0,1)))).thenReturn(Page.empty());
        var decision = new AuditLog(); ReflectionTestUtils.setField(decision,"id",11L);
        when(audit.record(any(),anyString(),anyLong(),anyLong(),anyLong(),isNull(),anyMap())).thenReturn(decision);
    }
    private void setOutcome(String outcome,String actual) {
        report.setNewValues("{\"commandStatus\":\"UNCERTAIN\",\"verificationOutcome\":\""+outcome
                +"\",\"evidenceType\":\"MAINTENANCE_LOG\",\"evidenceId\":9,\"actualVolumeMl\":"+actual+"}");
    }
    @Test void approvesStoredSuccessAndRecordsDecision() {
        var input = new DispenseReconciliationRequest(DispenseReconciliationRequest.Outcome.SUCCESS,volume,
                ReconciliationReason.TECHNICAL_VERIFICATION_APPROVED,ReconciliationEvidenceType.TECHNICAL_VERIFICATION,5L);
        when(dispense.reconcileApprovedTechnical(1L,input)).thenReturn(new DispenseReconciliationService.Result(1L,12L,"SUCCESS",true,false));
        var result = service.decide(1L,5L,approve);
        assertEquals("APPROVED",result.decision()); assertEquals(12L,result.executionId()); assertTrue(result.inventoryChanged());
        verify(dispense).reconcileApprovedTechnical(1L,input);
        verify(audit).record(eq(AuditAction.APPROVE_TECHNICAL_VERIFICATION),eq(AuditAction.ENTITY_TECHNICAL_VERIFICATION),eq(5L),eq(3L),eq(7L),isNull(),argThat(m -> m.get("technicianId").equals(8L) && m.get("commandId").equals(1L)));
    }
    @Test void approvesStoredFailureWithZeroVolume() {
        setOutcome("FAILED","0");
        var input = new DispenseReconciliationRequest(DispenseReconciliationRequest.Outcome.FAILED,BigDecimal.ZERO,
                ReconciliationReason.TECHNICAL_VERIFICATION_APPROVED,ReconciliationEvidenceType.TECHNICAL_VERIFICATION,5L);
        when(dispense.reconcileApprovedTechnical(1L,input)).thenReturn(new DispenseReconciliationService.Result(1L,12L,"FAILED",false,false));
        assertFalse(service.decide(1L,5L,approve).inventoryChanged());
        verify(dispense).reconcileApprovedTechnical(1L,input);
    }
    @Test void rejectsWithoutChangingPhysicalState() {
        assertEquals("REJECTED",service.decide(1L,5L,reject).decision());
        assertEquals(DispenseCommandStatus.UNCERTAIN,command.getStatus());
        verifyNoInteractions(dispense);
        verify(audit).record(eq(AuditAction.REJECT_TECHNICAL_VERIFICATION),eq(AuditAction.ENTITY_TECHNICAL_VERIFICATION),eq(5L),eq(3L),eq(7L),isNull(),argThat(m -> "INSUFFICIENT_EVIDENCE".equals(m.get("decisionReason"))));
    }
    @Test void cannotApproveOwnReport() {
        report.setUserId(7L); assertThrows(AccessDeniedException.class,()->service.decide(1L,5L,approve));
        verifyNoInteractions(dispense,audit);
    }
    @Test void technicianCannotDecide() {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"tech",3L,"T",Set.of("TECHNICIAN")));
        assertThrows(AccessDeniedException.class,()->service.decide(1L,5L,approve)); verifyNoInteractions(commands,dispense,audit);
    }
    @Test void otherTenantCannotDecide() {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"manager",99L,"X",Set.of("BRAND_ADMIN")));
        assertThrows(ResourceNotFoundException.class,()->service.decide(1L,5L,approve)); verifyNoInteractions(records,dispense,audit);
    }
    @Test void reportMustBelongToCommand() {
        report.setEntityId(99L); assertThrows(ResourceNotFoundException.class,()->service.decide(1L,5L,approve)); verifyNoInteractions(dispense,audit);
    }
    @Test void duplicateDecisionRejected() {
        when(records.existsByTenantIdAndEntityTypeAndEntityIdAndActionIn(eq(3L),eq(AuditAction.ENTITY_TECHNICAL_VERIFICATION),eq(5L),anyCollection())).thenReturn(true);
        assertThrows(ResourceConflictException.class,()->service.decide(1L,5L,approve)); verifyNoInteractions(dispense,audit);
    }
    @Test void terminalCommandCannotBeOverwritten() {
        command.setStatus(DispenseCommandStatus.SUCCESS);
        assertThrows(ResourceConflictException.class,()->service.decide(1L,5L,approve)); verifyNoInteractions(dispense,audit);
    }
    @Test void partialAndUnknownCannotBeApproved() {
        setOutcome("PARTIAL","0.05"); assertThrows(ResourceConflictException.class,()->service.decide(1L,5L,approve));
        setOutcome("UNKNOWN","null"); assertThrows(ResourceConflictException.class,()->service.decide(1L,5L,approve));
        verifyNoInteractions(dispense,audit);
    }
    @Test void deviceEvidenceTakesPrecedence() {
        when(events.findReconciliationEvidence(eq(2L),anyString(),anyString(),eq(PageRequest.of(0,1))))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(java.util.List.of(new DeviceEvent())));
        assertThrows(ResourceConflictException.class,()->service.decide(1L,5L,approve)); verifyNoInteractions(dispense,audit);
    }
    @Test void cancelledMaintenanceTicketCannotBeUsed() {
        ticket.setStatus(MaintenanceTicketStatus.CANCELLED);
        assertThrows(ResourceConflictException.class,()->service.decide(1L,5L,approve)); verifyNoInteractions(dispense,audit);
    }
    @Test void mismatchVolumeCannotBeApproved() {
        setOutcome("SUCCESS","0.10"); assertThrows(ResourceConflictException.class,()->service.decide(1L,5L,approve)); verifyNoInteractions(dispense,audit);
    }
}
