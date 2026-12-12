package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Release a stock lock without inventing a terminal outcome for an old command. */
@Service
public class SlotRecoveryService {
    private final DispenseCommandRepository commands;
    private final DispenseExecutionRepository executions;
    private final MachineRepository machines;
    private final MachineSlotRepository slots;
    private final OrderRepository orders;
    private final InventoryLockRepository inventory;
    private final SensorReadingRepository sensors;
    private final DeviceEventRepository events;
    private final AuditLogService audit;
    private final AuditLogRepository logs;
    private final CurrentUserService users;

    public SlotRecoveryService(DispenseCommandRepository commands, DispenseExecutionRepository executions,
            MachineRepository machines, MachineSlotRepository slots, OrderRepository orders,
            InventoryLockRepository inventory, SensorReadingRepository sensors, DeviceEventRepository events,
            AuditLogService audit, AuditLogRepository logs, CurrentUserService users) {
        this.commands=commands; this.executions=executions; this.machines=machines; this.slots=slots;
        this.orders=orders; this.inventory=inventory; this.sensors=sensors; this.events=events;
        this.audit=audit; this.logs=logs; this.users=users;
    }

    public record Request(Long readingId, BigDecimal expectedVolumeMl, Boolean deviceChecked,
            Boolean oldCommandCannotExecute, String note) {}
    public record State(Long commandId, Long slotId, String commandStatus, String operationalStatus,
            BigDecimal backendVolumeMl, Long readingId, BigDecimal measuredVolumeMl,
            boolean fresh, boolean recovered, boolean slotLocked, Long auditId, String blockedReason) {}

    @Transactional(readOnly=true)
    public State inspect(Long id) {
        var actor=actor();
        var cmd=commands.findById(id).orElseThrow(this::missing);
        var machine=cmd.getMachine();
        requireScope(actor,machine);
        return state(cmd,machine,cmd.getSlot());
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public State recover(Long id, Request r) {
        var actor=actor();
        if(r==null || r.readingId()==null || r.readingId()<=0 || r.expectedVolumeMl()==null
                || !Boolean.TRUE.equals(r.deviceChecked()) || !Boolean.TRUE.equals(r.oldCommandCannotExecute())
                || r.note()==null || r.note().trim().length()<10 || r.note().trim().length()>500)
            throw conflict("Confirm device inspection, old command safety, reading and inspection note");
        var c=commands.findReconciliationCandidate(id).orElseThrow(this::missing);
        var machine=machines.findByIdForUpdate(c.getMachineId()).orElseThrow(this::missing);
        requireScope(actor,machine);
        var slot=slots.findByIdForUpdate(c.getSlotId()).orElseThrow(this::missing);
        var order=c.getOrderId()==null?null:orders.findByIdForUpdate(c.getOrderId()).orElseThrow(this::missing);
        var cmd=commands.findByIdForUpdate(id).orElseThrow(this::missing);
        if(!Objects.equals(cmd.getMachine().getId(),machine.getId()) || !Objects.equals(cmd.getSlot().getId(),slot.getId())
                || !Objects.equals(slot.getMachine().getId(),machine.getId())
                || !Objects.equals(cmd.getOrder()==null?null:cmd.getOrder().getId(),c.getOrderId())
                || (order!=null && (!Objects.equals(order.getTenantId(),machine.getTenantId())
                   || !Objects.equals(order.getSlotId(),slot.getId()) || !Objects.equals(order.getMachineId(),machine.getId()))))
            throw conflict("Command scope changed");
        State s=state(cmd,machine,slot);
        if(s.recovered()) return s;
        if(s.blockedReason()!=null) throw conflict(s.blockedReason());
        // A newer heartbeat with the same measured volume must not invalidate confirmation.
        // Validate the originally inspected reading as well as the fresh latest reading in state().
        var inspected=sensors.findById(r.readingId()).orElseThrow(() -> conflict("Inspection reading missing; refresh and confirm again"));
        var now=LocalDateTime.now(ZoneOffset.UTC);
        if(inspected.getMachine()==null || inspected.getSlot()==null
                || !Objects.equals(inspected.getMachine().getId(),machine.getId())
                || !Objects.equals(inspected.getSlot().getId(),slot.getId())
                || inspected.getSensorType()==null || !List.of("VOLUME","VOLUME_ML","LIQUID_LEVEL","LIQUID_VOLUME","MEASURED_VOLUME_ML","REMAINING_VOLUME_ML").contains(inspected.getSensorType().trim().toUpperCase(java.util.Locale.ROOT))
                || !"ml".equalsIgnoreCase(inspected.getUnit())
                || inspected.getRecordedAt()==null || inspected.getRecordedAt().isBefore(now.minusSeconds(60))
                || inspected.getRecordedAt().isAfter(now.plusSeconds(5))
                || (cmd.getCompletedAt()!=null && inspected.getRecordedAt().isBefore(cmd.getCompletedAt()))
                || inspected.getSensorValue()==null || inspected.getSensorValue().compareTo(r.expectedVolumeMl())!=0
                || s.backendVolumeMl().compareTo(r.expectedVolumeMl())!=0)
            throw conflict("Reading or stock changed; refresh and confirm again");
        var entry=audit.record(AuditAction.RECOVER_UNCERTAIN_SLOT,"DISPENSE_COMMAND",id,machine.getTenantId(),actor.userId(),
                Map.of("commandStatus","UNCERTAIN","volumeMl",s.backendVolumeMl()),
                Map.of("commandStatus","UNCERTAIN","volumeMl",s.backendVolumeMl(),"machineId",machine.getId(),
                       "slotId",slot.getId(),"evidenceId",s.readingId(),"recoveryNote",r.note().trim()));
        return new State(id,slot.getId(),cmd.getStatus().name(),machine.getOperationalStatus(),s.backendVolumeMl(),
                s.readingId(),s.measuredVolumeMl(),s.fresh(),true,inventory.countUnreconciledCommands(slot.getId())>0,
                entry.getId(),null);
    }

    private State state(DispenseCommand cmd, Machine machine, MachineSlot slot) {
        var records=logs.findByTenantIdAndEntityTypeAndEntityIdAndActionInOrderByIdDesc(machine.getTenantId(),
                "DISPENSE_COMMAND",cmd.getId(),List.of(AuditAction.RECOVER_UNCERTAIN_SLOT.name()));
        boolean recovered=!records.isEmpty();
        var reading=sensors.findLatestVolume(machine.getId(),slot.getId(),PageRequest.of(0,1)).stream().findFirst().orElse(null);
        var now=LocalDateTime.now(ZoneOffset.UTC);
        boolean fresh=reading!=null && reading.getSensorValue()!=null && reading.getRecordedAt()!=null
                && !reading.getRecordedAt().isBefore(now.minusSeconds(60)) && !reading.getRecordedAt().isAfter(now.plusSeconds(5));
        String reason=recovered?null:blocked(cmd,machine,slot,reading,fresh,now);
        return new State(cmd.getId(),slot.getId(),cmd.getStatus().name(),machine.getOperationalStatus(),slot.getCurrentVolumeMl(),
                reading==null?null:reading.getId(),reading==null?null:reading.getSensorValue(),fresh,recovered,
                inventory.countUnreconciledCommands(slot.getId())>0,recovered?records.get(0).getId():null,reason);
    }
    private String blocked(DispenseCommand cmd,Machine machine,MachineSlot slot,SensorReading reading,boolean fresh,LocalDateTime now) {
        if(cmd.getStatus()!=DispenseCommandStatus.UNCERTAIN) return "NOT_UNCERTAIN";
        if(cmd.getOrder()!=null && !Order.STATUS_REVIEW.equals(cmd.getOrder().getStatus())) return "ORDER_NOT_IN_REVIEW";
        var execution=executions.findByCommand_Id(cmd.getId()).orElse(null);
        if(execution!=null && execution.getExecutionStatus()!=DispenseExecutionStatus.UNCERTAIN) return "TERMINAL_EXECUTION_EXISTS";
        String prefix="Command result ["+cmd.getCommandToken()+"]: ";
        if(events.findReconciliationEvidence(machine.getId(),prefix+"SUCCESS",prefix+"FAILED",PageRequest.of(0,1)).hasContent())
            return "DEVICE_RESULT_EXISTS";
        if(!"ONLINE".equals(machine.getConnectionStatus())) return "MACHINE_OFFLINE";
        if(!"MAINTENANCE".equals(machine.getOperationalStatus())) return "MAINTENANCE_REQUIRED";
        if(slot.getProduct()==null || !Objects.equals(slot.getProduct().getTenantId(),machine.getTenantId())
                || !"ACTIVE".equals(slot.getProduct().getStatus()) || slot.getStatus()==MachineSlotStatus.ERROR
                || slot.getStatus()==MachineSlotStatus.DISABLED) return "SLOT_UNAVAILABLE";
        if(cmd.getOrder()!=null && !Objects.equals(cmd.getOrder().getProductId(),slot.getProduct().getId())) return "PRODUCT_CHANGED";
        if(orders.countActiveOrdersBySlotId(slot.getId(),now)>0 || commands.existsBySlot_IdAndStatusIn(slot.getId(),
                List.of(DispenseCommandStatus.PENDING,DispenseCommandStatus.SENT,DispenseCommandStatus.ACKNOWLEDGED))) return "ACTIVE_ORDER_OR_COMMAND";
        if(!fresh || (cmd.getCompletedAt()!=null && reading.getRecordedAt().isBefore(cmd.getCompletedAt()))) return "FRESH_TELEMETRY_REQUIRED";
        var volume=slot.getCurrentVolumeMl();
        if(volume==null || volume.signum()<0 || slot.getCapacityMl()==null || volume.compareTo(slot.getCapacityMl())>0
                || volume.compareTo(reading.getSensorValue())!=0) return "STOCK_MISMATCH";
        return null;
    }
    private CurrentUserPrincipal actor(){
        var a=users.getCurrentUser();
        if(a==null || a.userId()==null || !(a.isPlatformSuperAdmin() || a.hasRole("BRAND_ADMIN") || a.hasRole("OPERATIONS_MANAGER")))
            throw new AccessDeniedException("Slot recovery requires a manager");
        return a;
    }
    private void requireScope(CurrentUserPrincipal a,Machine m){
        if(!a.isPlatformSuperAdmin() && (a.tenantId()==null || !Objects.equals(a.tenantId(),m.getTenantId()))) throw missing();
    }
    private ResourceNotFoundException missing(){return new ResourceNotFoundException("Slot recovery resource not found");}
    private ResourceConflictException conflict(String message){return new ResourceConflictException(message);}
}
