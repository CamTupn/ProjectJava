package com.scentstation.service;

import com.scentstation.contract.InventoryPort;
import com.scentstation.dto.response.KioskProductResponse;
import com.scentstation.entity.Machine;
import com.scentstation.entity.MachineSlot;
import com.scentstation.entity.MachineSlotStatus;
import com.scentstation.entity.Order;
import com.scentstation.entity.Product;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.MachineRepository;
import com.scentstation.repository.MachineSlotRepository;
import com.scentstation.repository.OrderRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class KioskCatalogService {

    private final MachineRepository machineRepository;
    private final MachineSlotRepository machineSlotRepository;
    private final InventoryPort inventoryPort;
    private final OrderRepository orderRepository;

    public KioskCatalogService(
            MachineRepository machineRepository,
            MachineSlotRepository machineSlotRepository,
            InventoryPort inventoryPort,
            OrderRepository orderRepository
    ) {
        this.machineRepository = machineRepository;
        this.machineSlotRepository = machineSlotRepository;
        this.inventoryPort = inventoryPort;
        this.orderRepository = orderRepository;
    }

    public List<KioskProductResponse> getAvailableProducts(Long machineId) {
        return getCatalog(machineId).stream().filter(KioskProductResponse::available).toList();
    }

    public List<KioskProductResponse> getCatalog(Long machineId) {

        Machine machine = machineRepository.findById(machineId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Machine not found with id: " + machineId));

        if (!"ONLINE".equalsIgnoreCase(machine.getConnectionStatus())) {
            throw new ResourceConflictException("Machine is offline");
        }

        if (!"ACTIVE".equalsIgnoreCase(machine.getOperationalStatus())) {
            throw new ResourceConflictException(
                    "Machine is not operational");
        }

        List<MachineSlot> slots =
                machineSlotRepository
                        .findAllByMachine_IdOrderBySlotNumber(machineId);

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        return slots.stream()
                .filter(slot -> slot.getProduct() != null
                        && Objects.equals(slot.getProduct().getTenantId(), machine.getTenantId())
                        && "ACTIVE".equalsIgnoreCase(slot.getProduct().getStatus())
                        && slot.getProduct().getVolumePerSprayMl() != null
                        && slot.getProduct().getVolumePerSprayMl().signum() > 0
                        && slot.getProduct().getPrice() != null
                        && slot.getProduct().getPrice().signum() >= 0)
                .map(slot -> toKioskProductResponse(slot, isSlotOrderable(slot, machine.getTenantId(), now)))
                .toList();
    }

    private boolean isSlotOrderable(
            MachineSlot slot,
            Long machineTenantId,
            LocalDateTime now
    ) {

        if (slot.getStatus() != MachineSlotStatus.AVAILABLE
                && slot.getStatus() != MachineSlotStatus.LOW_STOCK) {
            return false;
        }

        Product product = slot.getProduct();

        if (product == null) {
            return false;
        }

        if (!Objects.equals(
                product.getTenantId(), machineTenantId)) {
            return false;
        }

        if (!"ACTIVE".equalsIgnoreCase(product.getStatus())) {
            return false;
        }

        BigDecimal volumePerSpray =
                product.getVolumePerSprayMl();

        BigDecimal currentVolume =
                slot.getCurrentVolumeMl();

        if (volumePerSpray == null
                || currentVolume == null
                || volumePerSpray.compareTo(BigDecimal.ZERO) <= 0
                || currentVolume.compareTo(volumePerSpray) < 0) {
            return false;
        }

        // TASK-025 / TASK-026:
        // Block slots with unresolved dispense commands.
        if (inventoryPort.hasUnreconciledCommands(slot.getId())) {
            return false;
        }

        // CONCURRENCY & STOCK PROTECTION:
        // Hide slots reserved by an active order.
        return orderRepository.countActiveOrdersBySlotId(
                slot.getId(), now
        ) == 0;
    }

    private KioskProductResponse toKioskProductResponse(
            MachineSlot slot, boolean available
    ) {

        Product product = slot.getProduct();

        return new KioskProductResponse(
                slot.getId(),
                slot.getSlotNumber(),
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getFragranceNotes(),
                product.getImageUrl(),
                product.getPrice(),
                Order.DEFAULT_CURRENCY,
                product.getVolumePerSprayMl(),
                available,
                available ? null : (slot.getCurrentVolumeMl() != null
                        && slot.getCurrentVolumeMl().compareTo(product.getVolumePerSprayMl()) < 0 ? "OUT_OF_STOCK" : "UNAVAILABLE")
        );
    }
}
