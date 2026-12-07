package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.contract.DispensePort;
import com.scentstation.contract.DispenseRequest;
import com.scentstation.contract.DispenseResultEvent;
import com.scentstation.contract.InventoryPort;
import com.scentstation.contract.OrderPort;
import com.scentstation.contract.OrderSnapshot;
import com.scentstation.contract.PaymentResultEvent;
import com.scentstation.dto.request.CreateOrderRequest;
import com.scentstation.dto.response.CreateOrderResponse;
import com.scentstation.dto.response.OrderResponse;
import com.scentstation.entity.Machine;
import com.scentstation.entity.MachineSlot;
import com.scentstation.entity.MachineSlotStatus;
import com.scentstation.entity.Order;
import com.scentstation.entity.Product;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.mapper.OrderMapper;
import com.scentstation.repository.MachineRepository;
import com.scentstation.repository.MachineSlotRepository;
import com.scentstation.repository.OrderRepository;
import com.scentstation.security.KioskTokenService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import org.springframework.transaction.annotation.Isolation;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService implements OrderPort {

    private static final Set<String> MANAGEMENT_ROLES = Set.of(
            "PLATFORM_SUPER_ADMIN",
            "BRAND_ADMIN",
            "OPERATIONS_MANAGER"
    );

    private final OrderRepository orderRepository;
    private final MachineRepository machineRepository;
    private final MachineSlotRepository machineSlotRepository;
    private final OrderMapper orderMapper;
    private final KioskTokenService kioskTokenService;
    private final CurrentUserService currentUserService;
    private final DispensePort dispensePort;
    private final InventoryPort inventoryPort;
    private final long orderExpiryMinutes;

    public OrderService(
            OrderRepository orderRepository,
            MachineRepository machineRepository,
            MachineSlotRepository machineSlotRepository,
            OrderMapper orderMapper,
            KioskTokenService kioskTokenService,
            CurrentUserService currentUserService,
            DispensePort dispensePort,
            InventoryPort inventoryPort,
            @Value("${app.order.expiry-minutes:10}") long orderExpiryMinutes
    ) {
        this.orderRepository = orderRepository;
        this.machineRepository = machineRepository;
        this.machineSlotRepository = machineSlotRepository;
        this.orderMapper = orderMapper;
        this.kioskTokenService = kioskTokenService;
        this.currentUserService = currentUserService;
        this.dispensePort = dispensePort;
        this.inventoryPort = inventoryPort;
        if (orderExpiryMinutes <= 0) throw new IllegalArgumentException("Order expiry must be positive");
        this.orderExpiryMinutes = orderExpiryMinutes;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderSnapshot> findOrderById(Long orderId) {
        return orderRepository.findById(orderId).map(orderMapper::toSnapshot);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderSnapshot getOrderById(Long orderId) {
        return findOrderById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long orderId) {
        return orderRepository.existsById(orderId);
    }


    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CreateOrderResponse createOrder(CreateOrderRequest request) {

        // Lock order: Machine -> Slot
        Machine machine = machineRepository
                .findByIdForUpdate(request.getMachineId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Machine not found with id: "
                                + request.getMachineId()));

        validateMachineReady(machine);

        MachineSlot slot = machineSlotRepository
                .findByIdForUpdate(request.getSlotId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Machine slot not found with id: " + request.getSlotId()));

        if (slot.getMachine() == null|| !Objects.equals(slot.getMachine().getId(), machine.getId())) {
            throw new IllegalArgumentException(
                    "Slot does not belong to the specified machine");
        }

        validateSlotReady(slot);

        Product product = slot.getProduct();

        if (product == null) {
            throw new ResourceConflictException(
                    "Slot has no assigned product");
        }

        if (request.getProductId() != null&& !Objects.equals(product.getId(), request.getProductId())) {
            throw new IllegalArgumentException(
                    "Product does not match the specified slot");
        }

        if (!Objects.equals(product.getTenantId(),machine.getTenantId())) {
            throw new ResourceConflictException(
                    "Product does not belong to the machine tenant");
        }

        if (!"ACTIVE".equalsIgnoreCase(product.getStatus())) {
            throw new ResourceConflictException(
                    "Product is not active");
        }

        validateSufficientInventory(slot, product);

        if (inventoryPort.hasUnreconciledCommands(slot.getId())) {
            throw new ResourceConflictException(
                    "Slot has an unreconciled dispense command");
        }

        // CONCURRENCY & STOCK PROTECTION
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        if (orderRepository.countActiveOrdersBySlotId(slot.getId(), now) > 0) {
            throw new ResourceConflictException(
                    "Slot already has an active order");
        }

        Order order = new Order();

        order.setTenantId(machine.getTenantId());
        order.setMachineId(machine.getId());
        order.setSlotId(slot.getId());
        order.setProductId(product.getId());
        order.setProductNameSnapshot(product.getName());
        order.setUnitPrice(product.getPrice());
        order.setCurrency(Order.DEFAULT_CURRENCY);
        order.setStatus(Order.STATUS_PENDING_PAYMENT);

        order.setExpiresAt(now.plusMinutes(orderExpiryMinutes));

        Order saved = orderRepository.save(order);

        String accessToken = kioskTokenService.issue(saved.getId());

        return orderMapper.toKioskResponse(saved, accessToken);
    }


    @Transactional(readOnly = true)
    public CreateOrderResponse getKioskOrder(
            Long orderId,
            String orderToken) {
        if (!kioskTokenService.verify(orderToken, orderId)) {
            throw new ResourceNotFoundException("Order not found");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return orderMapper.toKioskResponse(order, null);
    }


    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(
            Long machineId,
            String status
    ) {
        CurrentUserPrincipal currentUser =
                requireManagementRole();

        Long scopedTenantId =
                currentUser.isPlatformSuperAdmin()
                        ? null
                        : currentUser.tenantId();

        if (!currentUser.isPlatformSuperAdmin()
                && scopedTenantId == null) {
            throw new ResourceNotFoundException(
                    "Orders not found"
            );
        }

        String normalizedStatus =
                (status == null || status.isBlank())
                        ? null
                        : status.trim().toUpperCase(Locale.ROOT);

        return orderRepository.searchEnrichedOrders(
                scopedTenantId,
                machineId,
                normalizedStatus,
                null
        );
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        CurrentUserPrincipal currentUser =
                requireManagementRole();

        Long scopedTenantId =
                currentUser.isPlatformSuperAdmin()
                        ? null
                        : currentUser.tenantId();

        if (!currentUser.isPlatformSuperAdmin()
                && scopedTenantId == null) {
            throw new ResourceNotFoundException(
                    "Order not found"
            );
        }

        return orderRepository.searchEnrichedOrders(
                scopedTenantId,
                null,
                null,
                orderId
        ).stream()
                .findFirst()
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Order not found"
                        )
                );
    }

    /**
     * Handles a payment result with pessimistic locking on the order.
     * Returns a dispatch plan only when the order transitions PENDING_PAYMENT -> PAID -> DISPENSING
     * and passes fresh machine/slot/product safety checks.
     * DispensePort is invoked outside the transaction to avoid holding DB locks while waiting on MQTT.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<DispenseDispatchPlan> processPaymentResult(PaymentResultEvent event) {
        if (event == null || event.orderId() == null) {
            return Optional.empty();
        }

        Order order = orderRepository.findByIdForUpdate(event.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + event.orderId()));

        if (PaymentResultEvent.STATUS_SUCCESS.equalsIgnoreCase(event.status())) {
            if (!Order.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
                if (Order.STATUS_EXPIRED.equals(order.getStatus())) {
                    // Late payment on an already-expired order: flag for reconciliation, never dispense
                    order.setStatus(Order.STATUS_REVIEW);
                    orderRepository.save(order);
                }
                // Duplicate or already-processed payment event: idempotent no-op
                return Optional.empty();
            }

            if (order.getExpiresAt() != null && !order.getExpiresAt().isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
                // Payment arrived after expiry deadline: flag for reconciliation, never dispense
                order.setStatus(Order.STATUS_REVIEW);
                orderRepository.save(order);
                return Optional.empty();
            }

            if (event.amount() == null
                    || event.amount().compareTo(order.getUnitPrice()) != 0
                    || event.currency() == null
                    || !order.getCurrency().equalsIgnoreCase(event.currency())) {
                // Amount or currency mismatch: flag for reconciliation, never dispense
                order.setStatus(Order.STATUS_REVIEW);
                orderRepository.save(order);
                return Optional.empty();
            }

            order.setStatus(Order.STATUS_PAID);
            orderRepository.save(order);

            return prepareDispenseInternal(order);
        }

        if (PaymentResultEvent.STATUS_EXPIRED.equalsIgnoreCase(event.status())
                && Order.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            order.setStatus(Order.STATUS_EXPIRED);
            orderRepository.save(order);
        }

        return Optional.empty();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void dispatchToIoT(DispenseDispatchPlan plan) {
        if (plan == null) return;
        OrderSnapshot snapshot = plan.orderSnapshot();
        // DispenseService acquires Machine -> Slot -> Order locks, and validates the current configuration.
        dispensePort.createCommand(new DispenseRequest(snapshot.id(), snapshot.machineId(),
                snapshot.slotId(), plan.volumeMl()));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markDispenseDispatchFailed(Long orderId) {
        if (orderId == null) return;
        orderRepository.findByIdForUpdate(orderId).ifPresent(order -> {
            if (Order.STATUS_DISPENSING.equals(order.getStatus())
                    || Order.STATUS_PAID.equals(order.getStatus())
                    || Order.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
                order.setStatus(Order.STATUS_REVIEW);
                orderRepository.save(order);
            }
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED)
    public void processDispenseResult(DispenseResultEvent event) {
        if (event == null || event.orderId() == null) return;
        boolean success = DispenseResultEvent.STATUS_SUCCESS.equals(event.executionStatus());
        if (success) {
            if (event.executionId() == null) throw new IllegalArgumentException("Execution ID is required");
            // Inventory locks the slot first, before the order lock. A duplicate execution is a safe no-op.
            inventoryPort.recordSuccessfulDispense(event.executionId());
        }
        Order order = orderRepository.findByIdForUpdate(event.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!Order.STATUS_DISPENSING.equals(order.getStatus())
                && !Order.STATUS_PAID.equals(order.getStatus())
                && !Order.STATUS_REVIEW.equals(order.getStatus())) return;
        if (success) {
            order.setStatus(Order.STATUS_DISPENSED);
        } else if (DispenseResultEvent.STATUS_FAILED.equals(event.executionStatus())) {
            order.setStatus(Order.STATUS_FAILED);
        } else if (DispenseResultEvent.STATUS_UNCERTAIN.equals(event.executionStatus())) {
            order.setStatus(Order.STATUS_REVIEW);
        } else {
            return;
        }
        orderRepository.save(order);
    }

    @Transactional
    public int expirePendingOrders(LocalDateTime now) {
        List<Order> expiredCandidates = orderRepository.findByStatusAndExpiresAtBefore(
                Order.STATUS_PENDING_PAYMENT, now);
        int count = 0;
        for (Order candidate : expiredCandidates) {
            Optional<Order> lockedOpt = orderRepository.findByIdForUpdate(candidate.getId());
            if (lockedOpt.isPresent()) {
                Order locked = lockedOpt.get();
                if (Order.STATUS_PENDING_PAYMENT.equals(locked.getStatus())
                        && locked.getExpiresAt() != null
                        && locked.getExpiresAt().isBefore(now)) {
                    locked.setStatus(Order.STATUS_EXPIRED);
                    orderRepository.save(locked);
                    count++;
                }
            }
        }
        return count;
    }


    private Optional<DispenseDispatchPlan> prepareDispenseInternal(Order order) {

        if (!Order.STATUS_PAID.equals(order.getStatus())) {
            return Optional.empty();
        }

        Machine machine = machineRepository
                .findById(order.getMachineId())
                .orElse(null);

        MachineSlot slot = machineSlotRepository
                .findById(order.getSlotId())
                .orElse(null);

        if (machine == null || slot == null || slot.getProduct() == null) {
            order.setStatus(Order.STATUS_REVIEW);
            orderRepository.save(order);
            return Optional.empty();
        }

        Product product = slot.getProduct();

        if (!Objects.equals(machine.getTenantId(), order.getTenantId())
                || slot.getMachine() == null
                || !Objects.equals(slot.getMachine().getId(), machine.getId())
                || !Objects.equals(product.getId(), order.getProductId())
                || !Objects.equals(product.getTenantId(), order.getTenantId())
                || !"ONLINE".equalsIgnoreCase(machine.getConnectionStatus())
                || !"ACTIVE".equalsIgnoreCase(machine.getOperationalStatus())
                || (slot.getStatus() != MachineSlotStatus.AVAILABLE
                        && slot.getStatus() != MachineSlotStatus.LOW_STOCK)
                || !"ACTIVE".equalsIgnoreCase(product.getStatus())
                || slot.getCurrentVolumeMl() == null
                || product.getVolumePerSprayMl() == null
                || product.getVolumePerSprayMl().signum() <= 0
                || slot.getCurrentVolumeMl()
                        .compareTo(product.getVolumePerSprayMl()) < 0) {

            order.setStatus(Order.STATUS_REVIEW);
            orderRepository.save(order);
            return Optional.empty();
        }

        // Recheck unresolved commands after payment.
        if (inventoryPort.hasUnreconciledCommands(slot.getId())) {
            order.setStatus(Order.STATUS_REVIEW);
            orderRepository.save(order);
            return Optional.empty();
        }

        order.setStatus(Order.STATUS_DISPENSING);

        Order saved = orderRepository.save(order);

        return Optional.of(new DispenseDispatchPlan(orderMapper.toSnapshot(saved),product.getVolumePerSprayMl()));
    }


    private CurrentUserPrincipal requireManagementRole() {
        CurrentUserPrincipal currentUser = currentUserService.getCurrentUser();
        boolean authorized = MANAGEMENT_ROLES.stream().anyMatch(currentUser::hasRole);
        if (!authorized) {
            throw new AccessDeniedException("You do not have permission to access orders");
        }
        return currentUser;
    }

    private void validateMachineReady(Machine machine) {
        if (!"ONLINE".equalsIgnoreCase(machine.getConnectionStatus())) {
            throw new ResourceConflictException("Machine is offline");
        }
        if (!"ACTIVE".equalsIgnoreCase(machine.getOperationalStatus())) {
            throw new ResourceConflictException("Machine is not operational");
        }
    }

    private void validateSlotReady(MachineSlot slot) {
        if (slot.getStatus() != MachineSlotStatus.AVAILABLE
                && slot.getStatus() != MachineSlotStatus.LOW_STOCK) {
            throw new ResourceConflictException("Machine slot is not available: " + slot.getStatus());
        }
    }

    private void validateSufficientInventory(MachineSlot slot, Product product) {
        BigDecimal volumePerSpray = product.getVolumePerSprayMl();
        BigDecimal currentVolume = slot.getCurrentVolumeMl();
        if (volumePerSpray == null
                || currentVolume == null
                || volumePerSpray.compareTo(BigDecimal.ZERO) <= 0
                || currentVolume.compareTo(volumePerSpray) < 0) {
            throw new ResourceConflictException("Insufficient slot inventory");
        }
    }

    public record DispenseDispatchPlan(OrderSnapshot orderSnapshot, BigDecimal volumeMl) {
    }
}
