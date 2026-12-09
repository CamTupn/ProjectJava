package com.scentstation.service;

import com.scentstation.common.security.*;
import com.scentstation.dto.request.*;
import com.scentstation.entity.*;
import com.scentstation.exception.*;
import com.scentstation.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static com.scentstation.entity.MaintenanceTicketStatus.*;

class MaintenanceTicketServiceTest {
    MaintenanceTicketRepository tickets=mock(MaintenanceTicketRepository.class);
    MaintenanceLogRepository logs=mock(MaintenanceLogRepository.class);
    MachineRepository machines=mock(MachineRepository.class);
    AlertRepository alerts=mock(AlertRepository.class);
    UserRepository users=mock(UserRepository.class);
    CurrentUserService current=mock(CurrentUserService.class);
    AuditLogService auditLogService=mock(AuditLogService.class);
    MaintenanceTicketService service=new MaintenanceTicketService(tickets,logs,machines,alerts,users,current,auditLogService);
    MaintenanceTicket t=new MaintenanceTicket();
    @BeforeEach void init() {
        t.setId(10L); t.setTenantId(1L); t.setMachineId(2L); t.setStatus(OPEN); t.setAssignedToUserId(4L);
        when(tickets.lockForManager(10L,1L)).thenReturn(Optional.of(t));
        when(tickets.lockForTechnician(10L,1L,4L)).thenReturn(Optional.of(t));
        when(logs.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    void actor(long id,String role) { when(current.getCurrentUser()).thenReturn(new CurrentUserPrincipal(id,"u",1L,"T",Set.of(role))); }
    @Test void startOnlyOnce() {
        actor(4,"TECHNICIAN"); assertEquals(IN_PROGRESS,service.start(10L).status()); assertNotNull(t.getStartedAt());
        assertThrows(ResourceConflictException.class,()->service.start(10L));
        verify(auditLogService).record(AuditAction.START_MAINTENANCE, AuditAction.ENTITY_MAINTENANCE_TICKET, 10L, 1L, 4L, Map.of("maintenanceStatus","OPEN"), Map.of("maintenanceStatus","IN_PROGRESS"));
        verify(logs,times(1)).save(argThat(l->l.getAction().equals("START") && l.getPerformedByUserId()==4L));
    }
    @Test void otherTechnicianDenied() {
        actor(5,"TECHNICIAN"); assertThrows(ResourceNotFoundException.class,()->service.start(10L));
        assertThrows(ResourceNotFoundException.class,()->service.detail(10L)); verifyNoInteractions(logs,auditLogService);
    }
    @Test void cancelOnlyOpenAndReasonRequired() {
        actor(3,"OPERATIONS_MANAGER"); assertThrows(IllegalArgumentException.class,()->service.cancel(10L,new CancelMaintenanceRequest(" ")));
        assertEquals(CANCELLED,service.cancel(10L,new CancelMaintenanceRequest("Duplicate")).status());
        assertThrows(ResourceConflictException.class,()->service.cancel(10L,new CancelMaintenanceRequest("Again")));
    }
    @Test void brandCannotCancel() { actor(3,"BRAND_ADMIN"); assertThrows(AccessDeniedException.class,()->service.cancel(10L,new CancelMaintenanceRequest("x"))); verifyNoInteractions(tickets,logs); }
    @Test void closeBeforeResolveRejected() { actor(3,"OPERATIONS_MANAGER"); assertThrows(ResourceConflictException.class,()->service.close(10L,null)); verifyNoInteractions(logs,auditLogService); }
    @Test void invalidResultNoLog() { actor(4,"TECHNICIAN"); t.setStatus(IN_PROGRESS); assertThrows(IllegalArgumentException.class,()->service.resolve(10L,new ResolveMaintenanceRequest("work",""))); assertEquals(IN_PROGRESS,t.getStatus()); verifyNoInteractions(logs,auditLogService); }
    @Test void createWithDefaultPriority() {
        actor(3,"OPERATIONS_MANAGER"); Machine m=new Machine(); m.setId(2L); m.setTenantId(1L); when(machines.findById(2L)).thenReturn(Optional.of(m));
        when(tickets.save(any())).thenAnswer(i->{MaintenanceTicket ticket=i.getArgument(0); ticket.setId(11L); return ticket;});
        var response=service.create(new CreateMaintenanceTicketRequest(2L,null,"Pump","Inspect",null));
        assertEquals(MaintenancePriority.MEDIUM,response.priority()); assertEquals(3L,response.reportedByUserId()); assertNull(response.assignedToUserId());
        verify(logs).save(argThat(l->l.getAction().equals("CREATE") && l.getPerformedByUserId()==3L));
    }
}
