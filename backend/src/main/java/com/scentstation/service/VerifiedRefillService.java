package com.scentstation.service;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.request.CreateRefillRequest;
import com.scentstation.dto.request.VerifiedRefillRequest;
import com.scentstation.dto.response.RefillResponse;
import com.scentstation.entity.MachineSlot;
import com.scentstation.entity.MachineSlotStatus;
import com.scentstation.entity.SensorReading;
import com.scentstation.entity.User;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.InventoryLockRepository;
import com.scentstation.repository.OrderRepository;
import com.scentstation.repository.SensorReadingRepository;
import com.scentstation.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerifiedRefillService {
    private final InventoryLockRepository slots;
    private final SensorReadingRepository sensors;
    private final OrderRepository orders;
    private final CurrentUserService users;
    private final UserRepository userRepository;
    private final RefillService refills;
    private final AuditLogService audit;

    public VerifiedRefillService(InventoryLockRepository slots, SensorReadingRepository sensors,
            OrderRepository orders, CurrentUserService users, UserRepository userRepository,
            RefillService refills, AuditLogService audit) {
        this.slots = slots; this.sensors = sensors; this.orders = orders;
        this.users = users; this.userRepository = userRepository; this.refills = refills; this.audit = audit;
    }

    public record Evidence(Long slotId, Long productId, BigDecimal currentVolumeMl,
            BigDecimal capacityMl, String connectionStatus, Long readingId,
            BigDecimal measuredVolumeMl, LocalDateTime recordedAt, boolean fresh,
            String blockedReason, boolean refillLocked) {}
    public record HistoryEntry(RefillResponse refill, String performerName) {}

    private boolean lockedForRefill(MachineSlot slot) {
        return slot.getStatus() == MachineSlotStatus.DISABLED
                && audit.hasRefillLock(slot.getMachine().getTenantId(), slot.getId());
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void lockForRefill(Long slotId) {
        MachineSlot slot = accessible(slotId, true);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String reason = safetyBlock(slot, now);
        if (reason != null) throw new ResourceConflictException(reason);
        if (lockedForRefill(slot)) return;
        if (slot.getCurrentVolumeMl().signum() <= 0)
            throw new ResourceConflictException("Empty slot is already blocked from sale");
        if (slot.getCurrentVolumeMl().compareTo(slot.getCapacityMl()) >= 0)
            throw new ResourceConflictException("Slot is already full");
        changeRefillStatus(slot, MachineSlotStatus.DISABLED, true);
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void cancelRefill(Long slotId) {
        MachineSlot slot = accessible(slotId, true);
        if (!lockedForRefill(slot)) throw new ResourceConflictException("Slot is not locked for refill");
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String reason = safetyBlock(slot, now);
        if (reason != null) throw new ResourceConflictException(reason);
        SensorReading reading = latest(slot);
        if (!fresh(reading, now) || reading.getSensorValue().compareTo(slot.getCurrentVolumeMl()) != 0)
            throw new ResourceConflictException("Cannot cancel: fresh device volume must equal recorded stock");
        release(slot);
    }

    private void release(MachineSlot slot) {
        changeRefillStatus(slot, InventoryService.statusAfterChange(MachineSlotStatus.AVAILABLE,
                slot.getCurrentVolumeMl(), slot.getLowStockThresholdMl()), false);
    }

    private void changeRefillStatus(MachineSlot slot, MachineSlotStatus next, boolean locked) {
        MachineSlotStatus previous = slot.getStatus();
        slot.setStatus(next);
        audit.record(com.scentstation.entity.AuditAction.CHANGE_SLOT_STATUS,
                com.scentstation.entity.AuditAction.ENTITY_MACHINE_SLOT, slot.getId(),
                slot.getMachine().getTenantId(), users.getCurrentUser().userId(),
                java.util.Map.of("slotStatus", previous.name()),
                java.util.Map.of("slotStatus", next.name(), "refillLock", locked));
    }

    @Transactional(readOnly=true)
    public Evidence getEvidence(Long slotId) {
        MachineSlot slot = accessible(slotId, false);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        SensorReading reading = latest(slot);
        return new Evidence(slotId, slot.getProduct() == null ? null : slot.getProduct().getId(),
                slot.getCurrentVolumeMl(), slot.getCapacityMl(), slot.getMachine().getConnectionStatus(),
                reading == null ? null : reading.getId(), reading == null ? null : reading.getSensorValue(),
                reading == null ? null : reading.getRecordedAt(), fresh(reading, now), blocked(slot, now), lockedForRefill(slot));
    }

    @Transactional(readOnly=true)
    public List<HistoryEntry> history(Long slotId, Integer limit) {
        MachineSlot slot = accessible(slotId, false);
        Long tenantId = slot.getMachine().getTenantId();
        return refills.getRefillsBySlot(slotId, limit).stream().map(row -> {
            String name = row.performedByUserId() == null ? null : userRepository
                    .findByIdAndTenant_Id(row.performedByUserId(), tenantId)
                    .map(User::getFullName).orElse(null);
            return new HistoryEntry(row, name);
        }).toList();
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public RefillResponse record(VerifiedRefillRequest request) {
        if (!Boolean.TRUE.equals(request.physicallyRefilled())) {
            throw new ResourceConflictException("Confirm physical refill first");
        }
        MachineSlot slot = accessible(request.slotId(), true);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String reason = blocked(slot, now);
        if (reason != null) throw new ResourceConflictException(reason);
        if (!Objects.equals(slot.getProduct().getId(), request.expectedProductId())
                || slot.getCurrentVolumeMl().compareTo(request.expectedCurrentVolumeMl()) != 0) {
            throw new ResourceConflictException("Slot stock or product changed; refresh before recording refill");
        }
        BigDecimal target = slot.getCurrentVolumeMl().add(request.volumeMl());
        if (request.volumeMl().signum() <= 0 || target.compareTo(slot.getCapacityMl()) > 0) {
            throw new ResourceConflictException("Invalid refill volume or capacity exceeded");
        }
        SensorReading reading = latest(slot);
        if (!fresh(reading, now) || reading.getSensorValue().compareTo(target) != 0) {
            throw new ResourceConflictException("Latest fresh device volume must match the expected total");
        }
        CreateRefillRequest command = new CreateRefillRequest();
        command.setSlotId(slot.getId());
        command.setVolumeMl(request.volumeMl());
        String notes = request.notes() == null ? "" : request.notes().trim();
        command.setNotes("[DEVICE_VOLUME reading=" + reading.getId() + ", ml="
                + reading.getSensorValue().toPlainString() + ", UTC=" + reading.getRecordedAt() + "] " + notes);
        // Same transaction and slot lock: existing service rechecks order/dispense guards and writes audit/history.
        if (lockedForRefill(slot)) release(slot);
        return refills.createRefill(command);
    }

    private MachineSlot accessible(Long slotId, boolean lock) {
        var current = users.getCurrentUser();
        if (RefillService.REFILL_ROLES.stream().noneMatch(current::hasRole)) {
            throw new AccessDeniedException("Refill access denied");
        }
        MachineSlot slot = (lock ? slots.lockById(slotId) : slots.findDetailedById(slotId))
                .orElseThrow(() -> new ResourceNotFoundException("Machine slot not found with ID: " + slotId));
        InventoryService.ensureTenantAccess(slot, current);
        return slot;
    }

    private SensorReading latest(MachineSlot slot) {
        return sensors.findLatestVolume(slot.getMachine().getId(), slot.getId(), PageRequest.of(0, 1))
                .stream().findFirst().orElse(null);
    }

    private static boolean fresh(SensorReading reading, LocalDateTime now) {
        return reading != null && reading.getRecordedAt() != null && reading.getSensorValue() != null
                && reading.getSensorValue().signum() >= 0
                && !reading.getRecordedAt().isBefore(now.minusSeconds(60))
                && !reading.getRecordedAt().isAfter(now.plusSeconds(5));
    }

    private String blocked(MachineSlot slot, LocalDateTime now) {
        String reason = safetyBlock(slot, now);
        if (reason != null) return reason;
        if (slot.getCurrentVolumeMl().signum() > 0 && !lockedForRefill(slot)) return "REFILL_LOCK_REQUIRED";
        return null;
    }

    private String safetyBlock(MachineSlot slot, LocalDateTime now) {
        if (slot.getProduct() == null || !"ACTIVE".equals(slot.getProduct().getStatus())
                || !Objects.equals(slot.getProduct().getTenantId(), slot.getMachine().getTenantId())) return "PRODUCT_UNAVAILABLE";
        if ((slot.getStatus() == MachineSlotStatus.DISABLED && !lockedForRefill(slot)) || slot.getStatus() == MachineSlotStatus.ERROR
                || !("ACTIVE".equals(slot.getMachine().getOperationalStatus())
                || "MAINTENANCE".equals(slot.getMachine().getOperationalStatus()))) return "SLOT_UNAVAILABLE";
        if (!"ONLINE".equals(slot.getMachine().getConnectionStatus())) return "MACHINE_OFFLINE";
        if (slots.countUnreconciledCommands(slot.getId()) > 0) return "UNRECONCILED_COMMAND";
        if (orders.countActiveOrdersBySlotId(slot.getId(), now) > 0) return "ACTIVE_ORDER";
        return null;
    }
}
