package com.scentstation.service;

import com.scentstation.common.security.*;
import com.scentstation.dto.request.TechnicalVerificationRequest;
import com.scentstation.dto.request.TechnicalVerificationRequest.Outcome;
import com.scentstation.entity.*;
import com.scentstation.exception.*;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class TechnicalVerificationServiceTest {
    final DispenseCommandRepository commands = mock(DispenseCommandRepository.class);
    final MachineRepository machines = mock(MachineRepository.class);
    final MachineSlotRepository slots = mock(MachineSlotRepository.class);
    final OrderRepository orders = mock(OrderRepository.class);
    final MaintenanceLogRepository logs = mock(MaintenanceLogRepository.class);
    final MaintenanceTicketRepository tickets = mock(MaintenanceTicketRepository.class);
    final AuditLogService audit = mock(AuditLogService.class);
    final CurrentUserService users = mock(CurrentUserService.class);
    final TechnicalVerificationService service = new TechnicalVerificationService(commands,machines,slots,orders,logs,tickets,audit,users);
    final Machine machine = new Machine();
    final MachineSlot slot = new MachineSlot();
    final DispenseCommand command = new DispenseCommand();
    final MaintenanceLog log = new MaintenanceLog();
    final MaintenanceTicket ticket = new MaintenanceTicket();
    final BigDecimal volume = new BigDecimal("0.12");

    @BeforeEach void setup() {
        machine.setId(2L); machine.setTenantId(3L);
        slot.setId(4L); slot.setMachine(machine);
        command.setId(1L); command.setMachine(machine); command.setSlot(slot); command.setVolumeMl(volume);
        command.setStatus(DispenseCommandStatus.UNCERTAIN); command.setCreatedAt(LocalDateTime.of(2026,12,1,1,0));
        log.setId(5L); log.setTicketId(6L); log.setPerformedByUserId(7L); log.setAction("WORK_LOG");
        log.setCreatedAt(command.getCreatedAt().plusHours(1));
        log.setDescription("{\"description\":\"[DISPENSE #1] Checked retained local device records\"}");
        ticket.setId(6L); ticket.setTenantId(3L); ticket.setMachineId(2L); ticket.setAssignedToUserId(7L); ticket.setStatus(MaintenanceTicketStatus.IN_PROGRESS);
        var candidate = mock(DispenseCommandRepository.DispatchCandidate.class);
        when(candidate.getMachineId()).thenReturn(2L); when(candidate.getSlotId()).thenReturn(4L); when(candidate.getOrderId()).thenReturn((Long)null);
        when(commands.findReconciliationCandidate(1L)).thenReturn(Optional.of(candidate));
        when(machines.findByIdForUpdate(2L)).thenReturn(Optional.of(machine));
        when(slots.findByIdForUpdate(4L)).thenReturn(Optional.of(slot));
        when(commands.findByIdForUpdate(1L)).thenReturn(Optional.of(command));
        when(logs.findById(5L)).thenReturn(Optional.of(log));
        when(tickets.findByIdAndTenantIdAndAssignedToUserId(6L,3L,7L)).thenReturn(Optional.of(ticket));
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"tech",3L,"T",Set.of("TECHNICIAN")));
    }
    TechnicalVerificationRequest request() { return new TechnicalVerificationRequest(5L,Outcome.SUCCESS,volume); }
    @Test void reportOnlyAppendsAuditAndLeavesCommandUncertain() {
        service.submit(1L,request());
        verify(audit).record(eq(AuditAction.SUBMIT_TECHNICAL_VERIFICATION),eq("DISPENSE_COMMAND"),eq(1L),eq(3L),eq(7L),isNull(),argThat(m -> "SUCCESS".equals(m.get("verificationOutcome")) && Long.valueOf(5L).equals(m.get("evidenceId"))));
        assertEquals(DispenseCommandStatus.UNCERTAIN,command.getStatus());
        verify(commands,never()).saveAndFlush(any());
        verifyNoInteractions(orders);
    }
    @Test void wrongTenantRejected() {
        machine.setTenantId(9L); assertThrows(ResourceNotFoundException.class,()->service.submit(1L,request())); verifyNoInteractions(audit,logs);
    }
    @Test void wrongMachineRejected() {
        ticket.setMachineId(9L); assertThrows(ResourceNotFoundException.class,()->service.submit(1L,request())); verifyNoInteractions(audit);
    }
    @Test void wrongAuthorRejected() {
        log.setPerformedByUserId(9L); assertThrows(ResourceNotFoundException.class,()->service.submit(1L,request())); verifyNoInteractions(audit);
    }
    @Test void unrelatedLogRejected() {
        log.setDescription("{\"description\":\"[DISPENSE #11] Checked retained local records\"}");
        assertThrows(ResourceConflictException.class,()->service.submit(1L,request())); verifyNoInteractions(audit);
    }
    @Test void terminalCommandRejected() {
        command.setStatus(DispenseCommandStatus.SUCCESS); assertThrows(ResourceConflictException.class,()->service.submit(1L,request())); verifyNoInteractions(audit,logs);
    }
    @Test void invalidVolumeRejected() {
        assertThrows(ResourceConflictException.class,()->service.submit(1L,new TechnicalVerificationRequest(5L,Outcome.FAILED,volume))); verifyNoInteractions(audit);
    }
    @Test void unknownAndPartialReportsAreNotSettlement() {
        service.submit(1L,new TechnicalVerificationRequest(5L,Outcome.UNKNOWN,null));
        service.submit(1L,new TechnicalVerificationRequest(5L,Outcome.PARTIAL,new BigDecimal("0.05")));
        assertEquals(DispenseCommandStatus.UNCERTAIN,command.getStatus()); verify(audit,times(2)).record(any(),anyString(),anyLong(),anyLong(),anyLong(),isNull(),anyMap());
    }
    @Test void duplicateMaintenanceLogRejectedBeforeWriting() {
        when(audit.technicalReportExists(3L,1L,5L)).thenReturn(true);
        assertThrows(ResourceConflictException.class,()->service.submit(1L,request()));
        verify(audit,never()).record(any(),anyString(),anyLong(),anyLong(),anyLong(),isNull(),anyMap());
    }
    @Test void inventoryRoleRejected() {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"inventory",3L,"T",Set.of("INVENTORY_STAFF")));
        assertThrows(AccessDeniedException.class,()->service.submit(1L,request())); verifyNoInteractions(commands,audit);
    }
}
