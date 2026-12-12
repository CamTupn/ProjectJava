package com.scentstation.service;

import com.scentstation.common.security.*;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class TechnicalVerificationQueryServiceTest {
    final DispenseService dispense=mock(DispenseService.class);
    final AuditLogRepository records=mock(AuditLogRepository.class);
    final CurrentUserService users=mock(CurrentUserService.class);
    final TechnicalVerificationQueryService service=new TechnicalVerificationQueryService(dispense,records,mock(MaintenanceLogRepository.class),mock(MaintenanceTicketRepository.class),users,mock(UserRepository.class));
    void actor(String role, Long tenant) {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"user",tenant,"T",Set.of(role)));
    }
    void command() {
        Machine machine=new Machine(); machine.setId(2L); machine.setTenantId(3L);
        DispenseCommand c=new DispenseCommand(); c.setId(1L); c.setMachine(machine);
        when(dispense.getCommand(1L)).thenReturn(c);
    }
    @Test void technicianSeesOwnReportsOnly() {
        actor("TECHNICIAN",3L); command();
        when(records.search(eq(3L),eq(7L),eq("SUBMIT_TECHNICAL_VERIFICATION"),eq("DISPENSE_COMMAND"),eq(1L),isNull(),isNull(),any(Pageable.class))).thenReturn(Page.empty());
        assertTrue(service.list(1L,0,20).isEmpty());
        verify(records).search(eq(3L),eq(7L),eq("SUBMIT_TECHNICAL_VERIFICATION"),eq("DISPENSE_COMMAND"),eq(1L),isNull(),isNull(),any(Pageable.class));
    }
    @Test void managerSeesCommandTenantReports() {
        actor("BRAND_ADMIN",3L); command();
        when(records.search(eq(3L),isNull(),eq("SUBMIT_TECHNICAL_VERIFICATION"),eq("DISPENSE_COMMAND"),eq(1L),isNull(),isNull(),any(Pageable.class))).thenReturn(Page.empty());
        assertTrue(service.list(1L,0,20).isEmpty());
        verify(records).search(eq(3L),isNull(),eq("SUBMIT_TECHNICAL_VERIFICATION"),eq("DISPENSE_COMMAND"),eq(1L),isNull(),isNull(),any(Pageable.class));
    }
    @Test void wrongTenantCannotQueryAudit() {
        actor("BRAND_ADMIN",9L); command();
        assertThrows(ResourceNotFoundException.class,()->service.list(1L,0,20)); verifyNoInteractions(records);
    }
    @Test void wrongRoleDenied() {
        actor("INVENTORY_STAFF",3L);
        assertThrows(AccessDeniedException.class,()->service.list(1L,0,20)); verifyNoInteractions(dispense,records);
    }
    @Test void oversizedPageDenied() {
        actor("BRAND_ADMIN",3L);
        assertThrows(IllegalArgumentException.class,()->service.list(1L,0,51)); verifyNoInteractions(dispense,records);
    }
}
