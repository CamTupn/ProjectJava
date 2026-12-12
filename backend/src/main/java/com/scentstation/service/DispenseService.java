package com.scentstation.service;

import com.scentstation.contract.CommandView;
import com.scentstation.contract.DispenseNotice;
import com.scentstation.contract.DispensePort;
import com.scentstation.contract.InventoryPort;
import com.scentstation.contract.DispenseRequest;
import com.scentstation.contract.DispenseResultEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.entity.DispenseCommand;
import com.scentstation.entity.DispenseCommandStatus;
import com.scentstation.entity.DispenseCommandType;
import com.scentstation.entity.DispenseExecution;
import com.scentstation.entity.DispenseExecutionStatus;
import com.scentstation.entity.Machine;
import com.scentstation.entity.MachineSlot;
import com.scentstation.entity.Order;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.DispenseCommandRepository;
import com.scentstation.repository.DispenseExecutionRepository;
import com.scentstation.repository.MachineRepository;
import com.scentstation.repository.MachineSlotRepository;
import com.scentstation.repository.OrderRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.util.Objects;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.time.ZoneOffset;
import java.math.BigDecimal;

@Service
@Transactional
public class DispenseService implements DispensePort, ApplicationEventPublisherAware {
    private ApplicationEventPublisher eventPublisher;

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher publisher) {
        this.eventPublisher = publisher;
    }
    private final DispenseCommandRepository commandRepository;
    private final DispenseExecutionRepository executionRepository;
    private final OrderRepository orderRepository;
    private final MachineRepository machineRepository;
    private final MachineSlotRepository slotRepository;
    private final CurrentUserService currentUserService;
    private final InventoryPort inventoryPort;

    public DispenseService(DispenseCommandRepository commandRepository,
                           DispenseExecutionRepository executionRepository,
                           OrderRepository orderRepository,
                           MachineRepository machineRepository,
                           MachineSlotRepository slotRepository,
                           CurrentUserService currentUserService,
                           InventoryPort inventoryPort) {
        this.commandRepository = commandRepository;
        this.executionRepository = executionRepository;
        this.orderRepository = orderRepository;
        this.machineRepository = machineRepository;
        this.slotRepository = slotRepository;
        this.currentUserService = currentUserService;
        this.inventoryPort = inventoryPort;
    }

    @Override
    public CommandView createCommand(DispenseRequest request) {

        if (request == null || request.orderId() == null
                || request.machineId() == null || request.slotId() == null
                || request.volumeMl() == null || request.orderId() <= 0
                || request.machineId() <= 0 || request.slotId() <= 0 || request.volumeMl().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Dispense request is invalid");
        }
        // Lock order: Machine -> Slot -> Order
        Machine machine = machineRepository
                .findByIdForUpdate(request.machineId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Machine not found"));

        MachineSlot slot = slotRepository
                .findByIdForUpdate(request.slotId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Slot not found"));

        Order order = orderRepository
                .findByIdForUpdate(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"));

        validateRequest(order, machine, slot, request);

        if (commandRepository.findByOrder_Id(
                order.getId()).isPresent()) {

            throw new ResourceConflictException(
                    "A dispense command already exists for this order");
        }

        boolean slotBusy = commandRepository.existsBySlot_IdAndStatusIn(
                slot.getId(),
                List.of(DispenseCommandStatus.PENDING, DispenseCommandStatus.SENT, DispenseCommandStatus.ACKNOWLEDGED, DispenseCommandStatus.UNCERTAIN));

        if (slotBusy || commandRepository.countSuccessfulWithoutInventory(slot.getId()) > 0) {
            throw new ResourceConflictException(
                    "Slot has an active or unreconciled dispense command");
        }

        DispenseCommand command = new DispenseCommand();

        command.setCommandToken(UUID.randomUUID().toString());

        command.setOrder(order);
        command.setMachine(machine);
        command.setSlot(slot);
        command.setCommandType(
                DispenseCommandType.CUSTOMER_ORDER);

        command.setVolumeMl(request.volumeMl());

        command.setStatus(
                DispenseCommandStatus.PENDING);

        command.setCreatedAt(
                LocalDateTime.now(ZoneOffset.UTC));

        try {
            command = commandRepository.saveAndFlush(command);

        } catch (DataIntegrityViolationException ex) {

            throw new ResourceConflictException(
                    "Unable to create dispense command",
                    ex);
        }

        return new CommandView(command.getId(), command.getCommandToken(), command.getStatus().name());
    }

    private void validateRequest(Order order, Machine machine, MachineSlot slot, DispenseRequest request) {
        if (!"PAID".equals(order.getStatus()) && !"DISPENSING".equals(order.getStatus())) {
            throw new ResourceConflictException("Order must be PAID before dispensing");
        }
        if (!machine.getId().equals(order.getMachineId()) || !slot.getId().equals(order.getSlotId())
                || !machine.getId().equals(slot.getMachine().getId())) {
            throw new ResourceConflictException("Order, machine and slot do not match");
        }
        if (!"ONLINE".equals(machine.getConnectionStatus()) || !"ACTIVE".equals(machine.getOperationalStatus())) {
            throw new ResourceConflictException("Machine is not ready for dispensing");
        }
        if (slot.getStatus() == null ||
                !(slot.getStatus().name().equals("AVAILABLE") || slot.getStatus().name().equals("LOW_STOCK"))) {
            throw new ResourceConflictException("Slot is not available for dispensing");
        }
        if (slot.getProduct() == null || !"ACTIVE".equals(slot.getProduct().getStatus())
                || !slot.getMachine().getTenantId().equals(slot.getProduct().getTenantId())
                || !slot.getMachine().getTenantId().equals(order.getTenantId())) {
            throw new ResourceConflictException("Slot product is not active or is outside the tenant scope");
        }
        if (order.getProductId() == null || !order.getProductId().equals( slot.getProduct().getId())) {
            throw new ResourceConflictException(
                    "Order product does not match slot product");
        }

        if (slot.getProduct().getVolumePerSprayMl() == null
                || request.volumeMl().compareTo( slot.getProduct().getVolumePerSprayMl()) != 0) {
            throw new ResourceConflictException( "Requested volume does not match product configuration");
        }
        if (slot.getCurrentVolumeMl().compareTo(request.volumeMl()) < 0) {
            throw new ResourceConflictException("Slot does not have enough volume");
        }
    }

    public List<DispenseCommand> findCommands(Long machineId, DispenseCommandStatus status) {
        List<DispenseCommand> commands;
        if (machineId != null && status != null) {
            commands = commandRepository.findByMachine_IdAndStatus(machineId, status);
        } else if (machineId != null) {
            commands = commandRepository.findByMachine_Id(machineId);
        } else if (status != null) {
            commands = commandRepository.findByStatus(status);
        } else {
            commands = commandRepository.findAllByOrderByCreatedAtDesc();
        }
        CurrentUserPrincipal current = currentUserService.getCurrentUser();
        if (current.isPlatformSuperAdmin()) return commands;
        return commands.stream()
                .filter(command -> command.getMachine().getTenantId().equals(current.tenantId()))
                .toList();
    }

    public DispenseCommand getCommand(Long id) {
        DispenseCommand command = commandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Dispense command not found with ID: " + id));

        validateTenantAccess(command);

        return command;
    }

    public LocalDateTime getAcknowledgedAt(Long id) {
        DispenseCommand command = getCommand(id);
        return commandRepository.findFirstAckTime(command.getMachine().getId(),
                "Command acknowledged: " + command.getCommandToken());
    }

    public DispenseExecution getExecution(Long commandId) {
        getCommand(commandId);

        return executionRepository.findByCommand_Id(commandId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Dispense execution not found"));
    }

    public DispenseCommand claimForDispatch(Long id) {

        DispenseCommandRepository.DispatchCandidate candidate =
                commandRepository.findDispatchCandidate(id, DispenseCommandStatus.PENDING).orElse(null);

        if (candidate == null) {
            return null;
        }

        Machine machine = machineRepository
                .findByIdForUpdate(candidate.getMachineId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Machine not found"));

        MachineSlot slot = slotRepository
                .findByIdForUpdate(candidate.getSlotId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Slot not found"));

        Order order = orderRepository
                .findByIdForUpdate(candidate.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"));

        DispenseCommand command = commandRepository
                .findByIdForUpdate(id)
                .orElse(null);

        if (command == null
                || command.getStatus()
                        != DispenseCommandStatus.PENDING) {
            return null;
        }

        // Never dispatch an expired pending command.
        LocalDateTime cutoff = LocalDateTime
                .now(ZoneOffset.UTC)
                .minusMinutes(5);

        if (command.getCreatedAt() == null
                || !command.getCreatedAt().isAfter(cutoff)) {
            return null;
        }

        if (!Order.STATUS_DISPENSING.equals(
                order.getStatus())) {
            return null;
        }

        DispenseRequest request = new DispenseRequest(
                order.getId(),
                machine.getId(),
                slot.getId(),
                command.getVolumeMl()
        );

        validateRequest(order, machine, slot, request);

        command.setStatus(DispenseCommandStatus.SENT);

        command.setSentAt(
                LocalDateTime.now(ZoneOffset.UTC)
        );

        command.getMachine().getDeviceIdentity();
        command.getSlot().getId();

        return commandRepository.saveAndFlush(command);
    }

    public void acknowledge(String token, Long machineId) {

        DispenseCommand command = findByToken(token);

        if (!command.getMachine().getId().equals(machineId)) {
            throw new ResourceConflictException(
                    "Dispense ACK belongs to another machine");
        }

        if (command.getStatus() == DispenseCommandStatus.SENT) {
            command.setStatus(
                    DispenseCommandStatus.ACKNOWLEDGED);

            commandRepository.save(command);
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DispenseExecution recordNotice(DispenseNotice notice) {
        // Do not lock the command before its FK parents: reconciliation and dispatch
        // already hold machine -> slot -> order when they acquire the command lock.
        var candidate = commandRepository.findResultCandidate(notice.commandToken())
                .orElseThrow(() -> new ResourceNotFoundException("Dispense command not found"));
        if (!Objects.equals(candidate.getMachineId(), notice.machineId())) {
            throw new ResourceConflictException("Dispense result belongs to another machine");
        }
        Machine machine = machineRepository.findByIdForUpdate(candidate.getMachineId())
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found"));
        MachineSlot slot = slotRepository.findByIdForUpdate(candidate.getSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("Slot not found"));
        Order order = candidate.getOrderId() == null ? null : orderRepository
                .findByIdForUpdate(candidate.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        DispenseCommand command = findByToken(notice.commandToken());
        if (!Objects.equals(command.getMachine().getId(), machine.getId())
                || !Objects.equals(command.getSlot().getId(), slot.getId())
                || !Objects.equals(command.getOrder() == null ? null : command.getOrder().getId(),
                        order == null ? null : order.getId())) {
            throw new ResourceConflictException("Dispense command scope changed");
        }
        if (!command.getMachine().getId().equals(notice.machineId())) {
            throw new ResourceConflictException("Dispense result belongs to another machine");
        }
        if (command.getStatus() == DispenseCommandStatus.PENDING || command.getStatus() == DispenseCommandStatus.CANCELLED) {
            throw new ResourceConflictException("Command has not been dispatched");
        }
        BigDecimal actualVolume = notice.volumeDispensedMl();
        if (notice.status() == null || actualVolume == null || actualVolume.signum() < 0) {
            throw new ResourceConflictException( "Invalid dispense result");
        }

        if (notice.status() == DispenseExecutionStatus.SUCCESS && actualVolume.compareTo(command.getVolumeMl()) != 0) {
            throw new ResourceConflictException("Dispensed volume does not match requested volume");
        }

        if (notice.status() == DispenseExecutionStatus.FAILED && actualVolume.signum() != 0) {
            throw new ResourceConflictException("Failed dispense must report zero volume");
        }
        DispenseExecution existing = executionRepository.findByCommand_Id(command.getId()).orElse(null);
        // Recovery established a new stock baseline, not the old execution outcome.
        // Keep the late device event available to MonitoringService without changing stock/order.
        if (commandRepository.isSlotRecoveryRecorded(command.getId(), machine.getTenantId())) {
            return existing;
        }
        if (existing != null && existing.getExecutionStatus() != DispenseExecutionStatus.UNCERTAIN) {
            if (isApprovedTechnicalResult(existing)) {
                // A later device message must not bypass REC-04 payment review or overwrite
                // the approved physical decision. Conflicting results require investigation.
                if (existing.getExecutionStatus() != notice.status()) {
                    throw new ResourceConflictException("Device result conflicts with approved technical verification");
                }
                return existing;
            }
            if (notice.status() == DispenseExecutionStatus.SUCCESS) {
                deductDiagnosticStock(command, existing);
            }
            publishOutcome(command, existing.getExecutionStatus().name(), existing.getErrorCode(), existing.getId());
            return existing;
        }
        if (existing == null) {
            existing = new DispenseExecution();
            existing.setCommand(command);
            existing.setRecordedAt(LocalDateTime.now(ZoneOffset.UTC));
        }
        existing.setExecutionStatus(notice.status());
        existing.setErrorCode(notice.errorCode());
        existing.setHardwareTelemetry("{\"volumeDispensedMl\":" + actualVolume.toPlainString()+ "}");
        command.setStatus(toCommandStatus(notice.status()));
        command.setCompletedAt(LocalDateTime.now(ZoneOffset.UTC));
        commandRepository.save(command);
        DispenseExecution saved = executionRepository.save(existing);
        if (saved != null) {
            if (command.getCommandType() == DispenseCommandType.DIAGNOSTIC
                    && saved.getExecutionStatus() == DispenseExecutionStatus.SUCCESS) {
                // Inventory uses native queries; flush the command and execution first.
                executionRepository.flush();
                deductDiagnosticStock(command, saved);
            }
            publishOutcome(command, notice.status().name(), notice.errorCode(), saved.getId());
        }
        return saved;
    }

    private void deductDiagnosticStock(DispenseCommand command, DispenseExecution execution) {
        if (command.getCommandType() == DispenseCommandType.DIAGNOSTIC
                && command.getOrder() == null
                && execution.getExecutionStatus() == DispenseExecutionStatus.SUCCESS) {
            inventoryPort.recordSuccessfulDispense(execution.getId());
        }
    }

    public void markUncertain(DispenseCommand command) {
        DispenseCommand locked =
                commandRepository.findByIdForUpdate(
                        command.getId()
                ).orElse(null);

        if (locked == null) {
            return;
        }
        if (locked.getStatus() == DispenseCommandStatus.SENT
                || locked.getStatus()
                        == DispenseCommandStatus.ACKNOWLEDGED) {

            locked.setStatus(
                    DispenseCommandStatus.UNCERTAIN
            );

            locked.setCompletedAt(
                    LocalDateTime.now(ZoneOffset.UTC)
            );

            commandRepository.save(locked);
            publishOutcome(locked, "UNCERTAIN", "PUBLISH_UNCERTAIN", null);
        }
    }

    public void cancelExpiredPending(Long id,LocalDateTime cutoff)
    {
        DispenseCommand command = commandRepository.findByIdForUpdate(id)
                .orElse(null);

        if (command == null
                || command.getStatus() != DispenseCommandStatus.PENDING
                || command.getCreatedAt() == null
                || command.getCreatedAt().isAfter(cutoff)) {
            return;
        }

        command.setStatus(
                DispenseCommandStatus.CANCELLED);

        command.setCompletedAt(
                LocalDateTime.now(ZoneOffset.UTC));

        commandRepository.save(command);
        publishOutcome(command, "UNCERTAIN", "PENDING_CANCELLED", null);
    }

    public void markTimedOut(Long id,LocalDateTime cutoff)
    {
        DispenseCommand command =
                commandRepository.findByIdForUpdate(id)
                        .orElse(null);
        if (command == null) {
            return;
        }
        boolean waitingForResult =
                command.getStatus()
                        == DispenseCommandStatus.SENT
                || command.getStatus()
                        == DispenseCommandStatus.ACKNOWLEDGED;
        if (!waitingForResult
                || command.getSentAt() == null
                || command.getSentAt().isAfter(cutoff)) {
            return;
        }
        command.setStatus(
                DispenseCommandStatus.UNCERTAIN
        );
        command.setCompletedAt(
                LocalDateTime.now(ZoneOffset.UTC)
        );

        commandRepository.save(command);
        publishOutcome(command, "UNCERTAIN", "TIMEOUT", null);
    }

    private boolean isApprovedTechnicalResult(DispenseExecution execution) {
        String telemetry = execution.getHardwareTelemetry();
        if (telemetry == null) return false;
        try {
            return "APPROVED_TECHNICAL_VERIFICATION".equals(new com.fasterxml.jackson.databind.ObjectMapper()
                    .readTree(telemetry).path("source").asText());
        } catch (Exception ex) {
            throw new ResourceConflictException("Stored execution telemetry is invalid");
        }
    }

    private void publishOutcome(DispenseCommand command, String status, String error, Long executionId) {
        if (eventPublisher != null && command.getOrder() != null) {
            eventPublisher.publishEvent(new DispenseResultEvent(command.getOrder().getId(),
                    command.getId(), status, error, executionId));
        }
    }

    private DispenseCommand findByToken(String token) {
        return commandRepository.findByTokenForUpdate(token)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Dispense command not found"
                        )
                );
    }

    private DispenseCommandStatus toCommandStatus(DispenseExecutionStatus status) {
        return switch (status) {
            case SUCCESS -> DispenseCommandStatus.SUCCESS;
            case FAILED -> DispenseCommandStatus.FAILED;
            case UNCERTAIN -> DispenseCommandStatus.UNCERTAIN;
        };
    }

    private void validateTenantAccess(DispenseCommand command) {
        CurrentUserPrincipal current = currentUserService.getCurrentUser();

        if (current.isPlatformSuperAdmin()) {
            return;
        }

        if (current.tenantId() == null
                || !current.tenantId().equals(
                        command.getMachine().getTenantId())) {
            throw new ResourceNotFoundException(
                    "Dispense command not found");
        }
    }
}
