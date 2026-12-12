package com.scentstation.service;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.response.MaintenanceTicketResponse;
import com.scentstation.entity.DispenseCommandStatus;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.DispenseCommandRepository;
import com.scentstation.repository.MachineRepository;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificationRequestService {
    private final CurrentUserService current;
    private final DispenseCommandRepository commands;
    private final MachineRepository machines;
    private final MaintenanceTicketService maintenance;
    public VerificationRequestService(CurrentUserService current, DispenseCommandRepository commands, MachineRepository machines, MaintenanceTicketService maintenance) {
        this.current=current; this.commands=commands; this.machines=machines; this.maintenance=maintenance;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public MaintenanceTicketResponse request(Long id) {
        var actor=current.getCurrentUser();
        if(actor==null || actor.userId()==null || actor.tenantId()==null || actor.isPlatformSuperAdmin() || (!actor.hasRole("BRAND_ADMIN") && !actor.hasRole("OPERATIONS_MANAGER"))) throw new AccessDeniedException("Tenant manager required");
        var candidate=commands.findReconciliationCandidate(id).orElseThrow(this::missing);
        var machine=machines.findByIdForUpdate(candidate.getMachineId()).orElseThrow(this::missing);
        if(!Objects.equals(machine.getTenantId(),actor.tenantId())) throw missing();
        var command=commands.findByIdForUpdate(id).orElseThrow(this::missing);
        if(!Objects.equals(command.getMachine().getId(),machine.getId())) throw missing();
        if(command.getStatus()!=DispenseCommandStatus.UNCERTAIN) throw new ResourceConflictException("Command is no longer uncertain");
        return maintenance.requestVerification(id,machine.getId());
    }
    private ResourceNotFoundException missing() { return new ResourceNotFoundException("Dispense command not found"); }
}
