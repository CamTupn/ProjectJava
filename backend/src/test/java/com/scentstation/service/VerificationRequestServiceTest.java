package com.scentstation.service;

import com.scentstation.common.security.*;
import com.scentstation.entity.*;
import com.scentstation.exception.*;
import com.scentstation.repository.*;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VerificationRequestServiceTest {
    final CurrentUserService users=mock(CurrentUserService.class);
    final DispenseCommandRepository commands=mock(DispenseCommandRepository.class);
    final MachineRepository machines=mock(MachineRepository.class);
    final MaintenanceTicketService maintenance=mock(MaintenanceTicketService.class);
    final VerificationRequestService service=new VerificationRequestService(users,commands,machines,maintenance);
    final Machine machine=new Machine();
    final DispenseCommand command=new DispenseCommand();
    @BeforeEach void setup(){
        machine.setId(2L);machine.setTenantId(3L);
        command.setMachine(machine);command.setStatus(DispenseCommandStatus.UNCERTAIN);
        var candidate=mock(DispenseCommandRepository.DispatchCandidate.class);
        when(candidate.getMachineId()).thenReturn(2L);
        when(commands.findReconciliationCandidate(1L)).thenReturn(Optional.of(candidate));
        when(machines.findByIdForUpdate(2L)).thenReturn(Optional.of(machine));
        when(commands.findByIdForUpdate(1L)).thenReturn(Optional.of(command));
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"brand",3L,"T",Set.of("BRAND_ADMIN")));
    }
    @Test void brandCanRequestWithoutChangingCommand(){service.request(1L);verify(maintenance).requestVerification(1L,2L);assertEquals(DispenseCommandStatus.UNCERTAIN,command.getStatus());}
    @Test void crossTenantRejected(){machine.setTenantId(9L);assertThrows(ResourceNotFoundException.class,()->service.request(1L));verifyNoInteractions(maintenance);}
    @Test void completedRejected(){command.setStatus(DispenseCommandStatus.SUCCESS);assertThrows(ResourceConflictException.class,()->service.request(1L));verifyNoInteractions(maintenance);}
    @Test void technicianCannotRequest(){when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(7L,"tech",3L,"T",Set.of("TECHNICIAN")));assertThrows(AccessDeniedException.class,()->service.request(1L));verifyNoInteractions(maintenance,commands);}
}
