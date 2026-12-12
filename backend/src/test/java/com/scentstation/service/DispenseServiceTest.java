package com.scentstation.service;

import com.scentstation.contract.DispenseRequest;
import com.scentstation.contract.DispenseNotice;
import com.scentstation.contract.InventoryPort;
import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DispenseServiceTest {

    @Mock
    private DispenseCommandRepository commandRepository;

    @Mock
    private DispenseExecutionRepository executionRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private MachineRepository machineRepository;

    @Mock
    private MachineSlotRepository slotRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private CurrentUserPrincipal currentUser;

    @Mock
    private InventoryPort inventoryPort;

    private DispenseService service;

    private Order order;
    private Machine machine;
    private MachineSlot slot;
    private Product product;

    private static final BigDecimal VOLUME =
            new BigDecimal("1.00");

    @BeforeEach
    void setUp() {

        service = new DispenseService(
                commandRepository,
                executionRepository,
                orderRepository,
                machineRepository,
                slotRepository,
                currentUserService,
                inventoryPort
        );

        machine = new Machine();
        machine.setId(20L);
        machine.setTenantId(10L);
        machine.setDeviceIdentity("device-020");
        machine.setConnectionStatus("ONLINE");
        machine.setOperationalStatus("ACTIVE");

        product = new Product();
        ReflectionTestUtils.setField(product, "id", 100L);
        product.setTenantId(10L);
        product.setStatus("ACTIVE");
        product.setVolumePerSprayMl(VOLUME);

        slot = new MachineSlot();
        slot.setId(30L);
        slot.setMachine(machine);
        slot.setProduct(product);
        slot.setStatus(MachineSlotStatus.AVAILABLE);
        slot.setCurrentVolumeMl(
                new BigDecimal("10.00")
        );

        order = new Order();
        order.setId(40L);
        order.setTenantId(10L);
        order.setMachineId(20L);
        order.setSlotId(30L);
        order.setProductId(100L);
        order.setStatus("PAID");
    }

    private DispenseRequest request() {

        return new DispenseRequest(
                40L,
                20L,
                30L,
                VOLUME
        );
    }

    private void prepareCreation() {

        when(machineRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(machine));

        when(slotRepository.findByIdForUpdate(30L))
                .thenReturn(Optional.of(slot));

        when(orderRepository.findByIdForUpdate(40L))
                .thenReturn(Optional.of(order));
    }

    private DispenseCommand createCommand(
            DispenseCommandStatus status
    ) {

        DispenseCommand command =
                new DispenseCommand();

        command.setId(50L);
        command.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        command.setCommandToken("command-50");
        command.setMachine(machine);
        command.setSlot(slot);
        command.setOrder(order);
        command.setVolumeMl(VOLUME);
        command.setCommandType(
                DispenseCommandType.CUSTOMER_ORDER
        );
        command.setStatus(status);

        return command;
    }

    private void prepareToken(
            DispenseCommand command
    ) {

        when(commandRepository.findByTokenForUpdate(
                "command-50"
        )).thenReturn(Optional.of(command));
    }

    private void prepareResultCandidate(DispenseCommand command) {
        // A real projection avoids Mockito's default zero for nullable Long IDs.
        var candidate = new DispenseCommandRepository.DispatchCandidate() {
            public Long getMachineId() { return command.getMachine().getId(); }
            public Long getSlotId() { return command.getSlot().getId(); }
            public Long getOrderId() { return command.getOrder() == null ? null : command.getOrder().getId(); }
        };
        when(commandRepository.findResultCandidate("command-50")).thenReturn(Optional.of(candidate));
    }

    private void prepareResult(DispenseCommand command) {
        prepareResultCandidate(command);
        when(machineRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(machine));
        when(slotRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(slot));
        if (command.getOrder() != null) {
            when(orderRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(order));
        }
        prepareToken(command);
    }

    private void prepareCommandLock(
            DispenseCommand command
    ) {
        when(commandRepository.findByIdForUpdate(50L))
                .thenReturn(Optional.of(command));
    }

    private void prepareDispatch(DispenseCommand command) {

            DispenseCommandRepository.DispatchCandidate candidate = mock(
                            DispenseCommandRepository.DispatchCandidate.class);

            when(candidate.getMachineId()).thenReturn(20L);
            when(candidate.getSlotId()).thenReturn(30L);
            when(candidate.getOrderId()).thenReturn(40L);

            when(commandRepository.findDispatchCandidate(
                            50L, DispenseCommandStatus.PENDING))
                            .thenReturn(Optional.of(candidate));

            when(machineRepository.findByIdForUpdate(20L))
                            .thenReturn(Optional.of(machine));

            when(slotRepository.findByIdForUpdate(30L))
                            .thenReturn(Optional.of(slot));

            when(orderRepository.findByIdForUpdate(40L))
                            .thenReturn(Optional.of(order));

            prepareCommandLock(command);
    }

    private DispenseNotice notice(
            DispenseExecutionStatus status,
            BigDecimal volume
    ) {

        return new DispenseNotice(
                "command-50",
                20L,
                status,
                null,
                null,
                volume
        );
    }

    // ==========================================
    // COMMAND CREATION
    // ==========================================

    @Test
    void createsCommandWhenAllChecksPass() {

        prepareCreation();

        when(commandRepository.saveAndFlush(
                any(DispenseCommand.class)
        )).thenAnswer(invocation -> {
            DispenseCommand command =invocation.getArgument(0);
            command.setId(50L);
            return command;
        });

        var result = service.createCommand(request());
        assertEquals("PENDING", result.status());
        verify(commandRepository).saveAndFlush(any(DispenseCommand.class));}

    @Test
    void rejectsUnpaidOrder() {
        prepareCreation();
        order.setStatus("PENDING_PAYMENT");
        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
        verify(commandRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void rejectsOfflineMachine() {

        prepareCreation();
        machine.setConnectionStatus("OFFLINE");
        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsDisabledMachine() {
        prepareCreation();
        machine.setOperationalStatus("DISABLED");
        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
    }

    @Test
    void rejectsUnavailableSlot() {
        prepareCreation();
        slot.setStatus(MachineSlotStatus.ERROR);
        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
    }

    @Test
    void rejectsInsufficientVolume() {

        prepareCreation();
        slot.setCurrentVolumeMl(new BigDecimal("0.50"));
        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
    }

    @Test
    void rejectsWrongProduct() {
        prepareCreation();
        order.setProductId(999L);
        assertThrows(ResourceConflictException.class, () -> service.createCommand(request()));
    }

    @Test
    void rejectsInactiveProduct() {

        prepareCreation();
        product.setStatus("INACTIVE");
        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
    }

    @Test
    void rejectsIncorrectRequestedVolume() {

        prepareCreation();
        DispenseRequest invalid =
                new DispenseRequest(40L,20L,30L, new BigDecimal("2.00"));
        assertThrows(ResourceConflictException.class,() -> service.createCommand(invalid));
    }

    @Test
    void rejectsCrossTenantOrder() {

        prepareCreation();
        order.setTenantId(999L);
        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
    }

    @Test
    void rejectsDuplicateOrderCommand() {

        prepareCreation();
        when(commandRepository.findByOrder_Id(40L))
                .thenReturn(Optional.of( createCommand(DispenseCommandStatus.PENDING)));

        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsBusySlot() {

        prepareCreation();
        when(commandRepository.existsBySlot_IdAndStatusIn(eq(30L),anyCollection())).thenReturn(true);
        assertThrows(ResourceConflictException.class,() -> service.createCommand(request()));
        verify(commandRepository, never())
                .saveAndFlush(any());
    }

    // ==========================================
    // DISPATCH
    // ==========================================

    @Test
    void claimsPendingCommandWhenOrderIsDispensing() {

        order.setStatus("DISPENSING");

        DispenseCommand command =createCommand(DispenseCommandStatus.PENDING);
        prepareDispatch(command);
        when(commandRepository.saveAndFlush(command)).thenReturn(command);

        DispenseCommand result = service.claimForDispatch(50L);

        assertNotNull(result);
        assertEquals(DispenseCommandStatus.SENT,result.getStatus());
        assertNotNull(result.getSentAt());
    }

    @Test
    void doesNotClaimPaidOrderBeforeDispensing() {

        DispenseCommand command =createCommand(DispenseCommandStatus.PENDING);
        prepareDispatch(command);
        assertNull(service.claimForDispatch(50L));
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void doesNotClaimAlreadySentCommand() {

            when(commandRepository.findDispatchCandidate(
                            50L, DispenseCommandStatus.PENDING))
                            .thenReturn(Optional.empty());

            assertNull(service.claimForDispatch(50L));

            verify(commandRepository, never()).saveAndFlush(any());

            verifyNoInteractions(machineRepository,slotRepository,orderRepository);
    }

    // ==========================================
    // ACK
    // ==========================================

    @Test
    void acknowledgesCommandFromCorrectMachine() {

        DispenseCommand command =createCommand( DispenseCommandStatus.SENT);
        prepareToken(command);
        service.acknowledge("command-50", 20L);
        assertEquals(DispenseCommandStatus.ACKNOWLEDGED,command.getStatus());
        verify(commandRepository).save(command);
    }

    @Test
    void rejectsAckFromAnotherMachine() {

        DispenseCommand command = createCommand(DispenseCommandStatus.SENT);
        prepareToken(command);

        assertThrows(ResourceConflictException.class,
                () -> service.acknowledge("command-50",999L)
        );

        verify(commandRepository, never())
                .save(any());
    }

    @Test
    void ignoresDuplicateAck() {

        DispenseCommand command =createCommand(DispenseCommandStatus.ACKNOWLEDGED);
        prepareToken(command);
        service.acknowledge("command-50", 20L);
        verify(commandRepository, never())
                .save(any());
    }

    // ==========================================
    // RESULT
    // ==========================================

    @Test
    void recordsSuccessfulExecution() {

        DispenseCommand command =createCommand(DispenseCommandStatus.ACKNOWLEDGED);
        prepareResult(command);
        when(executionRepository.save(any(DispenseExecution.class)
        )).thenAnswer(
                invocation -> invocation.getArgument(0)
        );
        DispenseExecution execution =service.recordNotice(notice(DispenseExecutionStatus.SUCCESS,VOLUME));
        assertEquals(DispenseExecutionStatus.SUCCESS, execution.getExecutionStatus() );

        assertEquals(
                DispenseCommandStatus.SUCCESS,command.getStatus());

        assertNotNull(command.getCompletedAt());

        assertEquals(
                "{\"volumeDispensedMl\":1.00}",execution.getHardwareTelemetry());
    }

    @Test
    void resultLocksParentsBeforeCommand() {
        DispenseCommand command = createCommand(DispenseCommandStatus.SENT);
        prepareResult(command);
        when(executionRepository.save(any(DispenseExecution.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        service.recordNotice(notice(DispenseExecutionStatus.SUCCESS, VOLUME));
        var locks = inOrder(machineRepository, slotRepository, orderRepository, commandRepository);
        locks.verify(machineRepository).findByIdForUpdate(20L);
        locks.verify(slotRepository).findByIdForUpdate(30L);
        locks.verify(orderRepository).findByIdForUpdate(40L);
        locks.verify(commandRepository).findByTokenForUpdate("command-50");
    }

    @Test
    void diagnosticResultDoesNotLockOrder() {
        DispenseCommand command = createCommand(DispenseCommandStatus.SENT);
        command.setOrder(null);
        command.setCommandType(DispenseCommandType.DIAGNOSTIC);
        prepareResult(command);
        when(executionRepository.save(any(DispenseExecution.class)))
                .thenAnswer(invocation -> {
                    DispenseExecution execution = invocation.getArgument(0);
                    ReflectionTestUtils.setField(execution, "id", 91L);
                    return execution;
                });
        service.recordNotice(notice(DispenseExecutionStatus.SUCCESS, VOLUME));
        verifyNoInteractions(orderRepository);
        var writes = inOrder(executionRepository, inventoryPort);
        writes.verify(executionRepository).save(any(DispenseExecution.class));
        writes.verify(executionRepository).flush();
        writes.verify(inventoryPort).recordSuccessfulDispense(91L);
        assertEquals(DispenseCommandStatus.SUCCESS, command.getStatus());
    }

    @Test
    void diagnosticFailureDoesNotDeductStock() {
        DispenseCommand command = createCommand(DispenseCommandStatus.SENT);
        command.setOrder(null);
        command.setCommandType(DispenseCommandType.DIAGNOSTIC);
        prepareResult(command);
        when(executionRepository.save(any(DispenseExecution.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        service.recordNotice(notice(DispenseExecutionStatus.FAILED, BigDecimal.ZERO));
        verifyNoInteractions(inventoryPort);
        assertEquals(DispenseCommandStatus.FAILED, command.getStatus());
    }

    @Test
    void recordsFailedExecutionWithZeroVolume() {

        DispenseCommand command = createCommand(DispenseCommandStatus.SENT);
        prepareResult(command);
        when(executionRepository.save(any(DispenseExecution.class)
        )).thenAnswer(
                invocation -> invocation.getArgument(0)
        );

        DispenseExecution execution =
            service.recordNotice( notice(DispenseExecutionStatus.FAILED,BigDecimal.ZERO));

        assertEquals(DispenseExecutionStatus.FAILED, execution.getExecutionStatus());
        assertEquals(DispenseCommandStatus.FAILED, command.getStatus());
    }

    @Test
    void rejectsSuccessWithWrongVolume() {

        DispenseCommand command = createCommand(DispenseCommandStatus.SENT);

        prepareResult(command);
        assertThrows(ResourceConflictException.class,() -> service.recordNotice(
                notice(DispenseExecutionStatus.SUCCESS,new BigDecimal("0.50"))
            )
        );
        verifyNoInteractions(executionRepository);
    }

    @Test
    void rejectsFailedResultWithNonZeroVolume() {

        DispenseCommand command =
                createCommand(DispenseCommandStatus.SENT);

        prepareResult(command);
        assertThrows(ResourceConflictException.class,
                () -> service.recordNotice(
                        notice(DispenseExecutionStatus.FAILED, VOLUME))
        );
        verifyNoInteractions(executionRepository);
    }

    @Test
    void rejectsNegativeVolume() {

        DispenseCommand command =
                createCommand(DispenseCommandStatus.SENT);

        prepareResult(command);

        assertThrows(
                ResourceConflictException.class,
                () -> service.recordNotice(
                        notice(
                                DispenseExecutionStatus.UNCERTAIN,
                                new BigDecimal("-1.00")
                        )
                )
        );
    }

    @Test
    void rejectsResultFromAnotherMachine() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SENT
                );

        prepareResultCandidate(command);

        DispenseNotice invalid =
                new DispenseNotice(
                        "command-50",
                        999L,
                        DispenseExecutionStatus.SUCCESS,
                        null,
                        null,
                        VOLUME
                );

        assertThrows(
                ResourceConflictException.class,
                () -> service.recordNotice(invalid)
        );

        verifyNoInteractions(executionRepository);
    }

    @Test
    void rejectsResultBeforeDispatch() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.PENDING
                );

        prepareResult(command);

        assertThrows(
                ResourceConflictException.class,
                () -> service.recordNotice(
                        notice(
                                DispenseExecutionStatus.SUCCESS,
                                VOLUME
                        )
                )
        );
    }

    @Test
    void doesNotCreateDuplicateExecution() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SUCCESS
                );

        prepareResult(command);

        DispenseExecution existing =
                new DispenseExecution();

        existing.setCommand(command);

        existing.setExecutionStatus(
                DispenseExecutionStatus.SUCCESS
        );

        when(executionRepository.findByCommand_Id(50L))
                .thenReturn(Optional.of(existing));

        DispenseExecution result =
                service.recordNotice(
                        notice(
                                DispenseExecutionStatus.SUCCESS,
                                VOLUME
                        )
                );

        assertSame(existing, result);

        verify(executionRepository, never())
                .save(any());
    }

    @Test
    void acceptsLateResultAfterTimeout() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.UNCERTAIN
                );

        prepareResult(command);

        when(executionRepository.save(
                any(DispenseExecution.class)
        )).thenAnswer(
                invocation -> invocation.getArgument(0)
        );

        DispenseExecution result =
                service.recordNotice(
                        notice(
                                DispenseExecutionStatus.SUCCESS,
                                VOLUME
                        )
                );

        assertEquals(
                DispenseExecutionStatus.SUCCESS,
                result.getExecutionStatus()
        );

        assertEquals(
                DispenseCommandStatus.SUCCESS,
                command.getStatus()
        );
    }

    // ==========================================
    // TIMEOUT
    // ==========================================

    @Test
    void marksTimedOutCommandUncertain() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SENT
                );

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        command.setSentAt(now.minusSeconds(60));

        prepareCommandLock(command);

        service.markTimedOut(
                50L,
                now.minusSeconds(30)
        );

        assertEquals(
                DispenseCommandStatus.UNCERTAIN,
                command.getStatus()
        );

        assertNotNull(command.getCompletedAt());

        verify(commandRepository).save(command);

        verifyNoInteractions(executionRepository);
    }

    @Test
    void doesNotTimeoutRecentCommand() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SENT
                );

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        command.setSentAt(now);

        prepareCommandLock(command);

        service.markTimedOut(
                50L,
                now.minusSeconds(30)
        );

        assertEquals(
                DispenseCommandStatus.SENT,
                command.getStatus()
        );

        verify(commandRepository, never())
                .save(any());
    }

    @Test
    void doesNotOverwriteSuccessfulCommandOnTimeout() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SUCCESS
                );

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        command.setSentAt(now.minusSeconds(60));

        prepareCommandLock(command);

        service.markTimedOut(
                50L,
                now.minusSeconds(30)
        );

        assertEquals(
                DispenseCommandStatus.SUCCESS,
                command.getStatus()
        );

        verify(commandRepository, never())
                .save(any());
    }

    @Test
    void marksPublishFailureUncertainWithoutExecution() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SENT
                );

        prepareCommandLock(command);

        service.markUncertain(command);

        assertEquals(
                DispenseCommandStatus.UNCERTAIN,
                command.getStatus()
        );

        verify(commandRepository).save(command);

        verifyNoInteractions(executionRepository);
    }

    // ==========================================
    // TENANT ISOLATION
    // ==========================================

    @Test
    void allowsSameTenantCommandAccess() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SUCCESS
                );

        when(commandRepository.findById(50L))
                .thenReturn(Optional.of(command));

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        when(currentUser.tenantId())
                .thenReturn(10L);

        assertSame(
                command,
                service.getCommand(50L)
        );
    }

    @Test
    void rejectsCrossTenantCommandAccess() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SUCCESS
                );

        when(commandRepository.findById(50L))
                .thenReturn(Optional.of(command));

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        when(currentUser.tenantId())
                .thenReturn(999L);

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.getCommand(50L)
        );
    }

    @Test
    void rejectsCrossTenantExecutionAccess() {

        DispenseCommand command =
                createCommand(
                        DispenseCommandStatus.SUCCESS
                );

        when(commandRepository.findById(50L))
                .thenReturn(Optional.of(command));

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        when(currentUser.tenantId())
                .thenReturn(999L);

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.getExecution(50L)
        );

        verifyNoInteractions(executionRepository);
    }

    @Test
    void allowsPlatformSuperAdminAccess() {

        DispenseCommand command =
                createCommand(DispenseCommandStatus.SUCCESS);

        when(commandRepository.findById(50L)).thenReturn(Optional.of(command));

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        when(currentUser.isPlatformSuperAdmin())
                .thenReturn(true);

        assertSame(command,service.getCommand(50L));
    }

    @Test
    void rejectsDispatchWhenMachineBecomesOffline() {

            order.setStatus("DISPENSING");
            DispenseCommand command = createCommand(DispenseCommandStatus.PENDING);
            prepareDispatch(command);
            machine.setConnectionStatus("OFFLINE");
            assertThrows(ResourceConflictException.class,() -> service.claimForDispatch(50L));
            assertEquals(DispenseCommandStatus.PENDING, command.getStatus());
            verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsDispatchWhenSlotBecomesUnavailable() {

            order.setStatus("DISPENSING");
            DispenseCommand command = createCommand(DispenseCommandStatus.PENDING);
            prepareDispatch(command);
            slot.setStatus(MachineSlotStatus.ERROR);
            assertThrows(ResourceConflictException.class,() -> service.claimForDispatch(50L));
            verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsDispatchWhenProductBecomesInactive() {

            order.setStatus("DISPENSING");
            DispenseCommand command = createCommand(DispenseCommandStatus.PENDING);
            prepareDispatch(command);
            product.setStatus("INACTIVE");
            assertThrows(ResourceConflictException.class,() -> service.claimForDispatch(50L));
            verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void cancelsExpiredPendingCommand() {
            DispenseCommand command = createCommand(DispenseCommandStatus.PENDING);
            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
            command.setCreatedAt(now.minusMinutes(10));
            prepareCommandLock(command);
            service.cancelExpiredPending( 50L, now.minusMinutes(5));
            assertEquals( DispenseCommandStatus.CANCELLED,command.getStatus());
            assertNotNull(command.getCompletedAt());
            verify(commandRepository).save(command);
            verifyNoInteractions(executionRepository);
    }

    @Test
    void doesNotCancelRecentPendingCommand() {

            DispenseCommand command = createCommand(DispenseCommandStatus.PENDING);
            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
            command.setCreatedAt(now.minusMinutes(1));
            prepareCommandLock(command);
            service.cancelExpiredPending(50L,now.minusMinutes(5));
            assertEquals(DispenseCommandStatus.PENDING,command.getStatus());
            verify(commandRepository, never()).save(any());
    }

    @Test
    void doesNotCancelAlreadySentCommand() {
            DispenseCommand command = createCommand(DispenseCommandStatus.SENT);
            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
            command.setCreatedAt(now.minusMinutes(10));
            prepareCommandLock(command);
            service.cancelExpiredPending(50L,now.minusMinutes(5));
            assertEquals( DispenseCommandStatus.SENT,command.getStatus());
            verify(commandRepository, never()).save(any());
    }

    @Test
    void doesNotClaimExpiredPendingCommand() {

            order.setStatus("DISPENSING");

            DispenseCommand command = createCommand(DispenseCommandStatus.PENDING);

            command.setCreatedAt(
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(10));

            prepareDispatch(command);
            DispenseCommand result = service.claimForDispatch(50L);
            assertNull(result);
            assertEquals(DispenseCommandStatus.PENDING, command.getStatus());
            assertNull(command.getSentAt());
            verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void doesNotClaimCommandWithoutCreatedAt() {

            order.setStatus("DISPENSING");
            DispenseCommand command = createCommand(DispenseCommandStatus.PENDING);
            command.setCreatedAt(null);
            prepareDispatch(command);
            DispenseCommand result = service.claimForDispatch(50L);
            assertNull(result);
            assertEquals(DispenseCommandStatus.PENDING, command.getStatus());
            assertNull(command.getSentAt());
            verify(commandRepository, never()).saveAndFlush(any());
    }
    @Test
    void matchingLateDeviceResultDoesNotPublishApprovedTechnicalOutcome() {
        DispenseCommand command = createCommand(DispenseCommandStatus.SUCCESS);
        prepareResult(command);
        DispenseExecution existing = new DispenseExecution();
        existing.setCommand(command); existing.setExecutionStatus(DispenseExecutionStatus.SUCCESS);
        existing.setHardwareTelemetry("{\"volumeDispensedMl\":1.00,\"source\":\"APPROVED_TECHNICAL_VERIFICATION\",\"verificationId\":5}");
        when(executionRepository.findByCommand_Id(50L)).thenReturn(Optional.of(existing));
        var publisher = mock(org.springframework.context.ApplicationEventPublisher.class);
        service.setApplicationEventPublisher(publisher);
        assertSame(existing,service.recordNotice(notice(DispenseExecutionStatus.SUCCESS,VOLUME)));
        verifyNoInteractions(publisher);
        verify(executionRepository,never()).save(any());
    }
    @Test
    void conflictingLateDeviceResultCannotOverwriteApprovedTechnicalOutcome() {
        DispenseCommand command = createCommand(DispenseCommandStatus.SUCCESS);
        prepareResult(command);
        DispenseExecution existing = new DispenseExecution();
        existing.setCommand(command); existing.setExecutionStatus(DispenseExecutionStatus.SUCCESS);
        existing.setHardwareTelemetry("{\"volumeDispensedMl\":1.00,\"source\":\"APPROVED_TECHNICAL_VERIFICATION\",\"verificationId\":5}");
        when(executionRepository.findByCommand_Id(50L)).thenReturn(Optional.of(existing));
        var publisher = mock(org.springframework.context.ApplicationEventPublisher.class);
        service.setApplicationEventPublisher(publisher);
        assertThrows(ResourceConflictException.class,()->service.recordNotice(notice(DispenseExecutionStatus.FAILED,BigDecimal.ZERO)));
        assertEquals(DispenseCommandStatus.SUCCESS,command.getStatus());
        verifyNoInteractions(publisher);
        verify(executionRepository,never()).save(any());
    }
}
