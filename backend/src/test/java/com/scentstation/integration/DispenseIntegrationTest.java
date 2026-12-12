package com.scentstation.integration;

import com.scentstation.contract.CommandView;
import com.scentstation.contract.DispenseRequest;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.service.DispenseService;
import com.scentstation.service.DispenseDispatchWorker;
import com.scentstation.service.DispenseTimeoutJob;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "dispense.scheduler.enabled=false",
        "scentstation.mqtt.enabled=false"
})
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named = "RUN_INTEGRATION_TESTS",matches = "true")
class DispenseIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DispenseService service;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long machineId;
    private Long slotId;
    private Long productId;
    private Long tenantId;

    private Map<String, Object> machineBefore;
    private Map<String, Object> slotBefore;

    private String productName;
    private BigDecimal price;
    private BigDecimal volume;

    private final List<Long> createdOrders =
            new ArrayList<>();

    private <T> List<T> runConcurrently(
            Callable<T> first,
            Callable<T> second
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<T> firstFuture = executor.submit(() -> {
                ready.countDown();

                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Start timeout"
                    );
                }

                return first.call();
            });

            Future<T> secondFuture = executor.submit(() -> {
                ready.countDown();

                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Start timeout"
                    );
                }

                return second.call();
            });

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS)
            );

            start.countDown();

            return List.of(
                    firstFuture.get(30, TimeUnit.SECONDS),
                    secondFuture.get(30, TimeUnit.SECONDS)
            );

        } finally {
            start.countDown();
            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            60, TimeUnit.SECONDS
                    ),
                    "Concurrent workers did not terminate"
            );
        }
    }

    private boolean tryCreateCommand(Long orderId) {

        try {
            service.createCommand(request(orderId));
            return true;

        } catch (ResourceConflictException ex) {
            return false;
        }
    }

    @BeforeEach
    void setUp() {

        assertEquals(
                "scentstation_test",
                jdbc.queryForObject(
                        "SELECT DATABASE()",
                        String.class
                )
        );

        List<Map<String, Object>> candidates =
                jdbc.queryForList("""
                    SELECT
                        m.id AS machine_id,
                        m.tenant_id,
                        s.id AS slot_id,
                        p.id AS product_id,
                        p.name AS product_name,
                        p.price,
                        p.volume_per_spray_ml
                    FROM machines m
                    JOIN machine_slots s
                        ON s.machine_id = m.id
                    JOIN products p
                        ON p.id = s.product_id
                    WHERE m.operational_status = 'ACTIVE'
                      AND s.status IN (
                          'AVAILABLE', 'LOW_STOCK'
                      )
                      AND p.status = 'ACTIVE'
                      AND p.tenant_id = m.tenant_id
                      AND p.volume_per_spray_ml > 0
                      AND s.current_volume_ml
                          >= p.volume_per_spray_ml
                      AND NOT EXISTS (
                          SELECT 1
                          FROM dispense_commands dc
                          WHERE dc.slot_id = s.id
                            AND dc.status IN (
                                'PENDING',
                                'SENT',
                                'ACKNOWLEDGED',
                                'UNCERTAIN'
                            )
                      )
                    ORDER BY m.id, s.id
                    LIMIT 1
                    """);

        assertFalse(
                candidates.isEmpty(),
                "No eligible machine slot in test database"
        );

        Map<String, Object> row = candidates.get(0);

        machineId = number(row, "machine_id");
        slotId = number(row, "slot_id");
        productId = number(row, "product_id");
        tenantId = number(row, "tenant_id");

        // Save original machine state.
        machineBefore = jdbc.queryForMap("""
                        SELECT connection_status, last_ping_at
                        FROM machines
                        WHERE id = ?
                        """, machineId);

        // Save original slot state.
        slotBefore = jdbc.queryForMap("""
                        SELECT current_volume_ml, status
                        FROM machine_slots
                        WHERE id = ?
                        """, slotId);

        // Prepare an online machine for dispense testing.
        jdbc.update("""
                        UPDATE machines
                        SET connection_status = 'ONLINE',
                            last_ping_at = UTC_TIMESTAMP()
                        WHERE id = ?
                        """, machineId);

        productName =
                (String) row.get("product_name");

        price =
                (BigDecimal) row.get("price");

        volume =
                (BigDecimal) row.get(
                        "volume_per_spray_ml"
                );
    }

    private Long number(
            Map<String, Object> row,
            String key
    ) {
        return ((Number) row.get(key)).longValue();
    }

    private Long createPaidOrder() {

        KeyHolder keyHolder =
                new GeneratedKeyHolder();

        jdbc.update(connection -> {

            PreparedStatement ps =
                    connection.prepareStatement("""
                        INSERT INTO orders (
                            tenant_id,
                            machine_id,
                            slot_id,
                            product_id,
                            product_name_snapshot,
                            unit_price,
                            currency,
                            status,
                            expires_at
                        )
                        VALUES (
                            ?, ?, ?, ?, ?, ?,
                            'VND',
                            'PAID',
                            DATE_ADD(
                                UTC_TIMESTAMP(),
                                INTERVAL 5 MINUTE
                            )
                        )
                        """,
                        Statement.RETURN_GENERATED_KEYS
                    );

            ps.setLong(1, tenantId);
            ps.setLong(2, machineId);
            ps.setLong(3, slotId);
            ps.setLong(4, productId);
            ps.setString(5, productName);
            ps.setBigDecimal(6, price);

            return ps;

        }, keyHolder);

        assertNotNull(keyHolder.getKey());

        Long orderId =
                keyHolder.getKey().longValue();

        createdOrders.add(orderId);

        return orderId;
    }

    private DispenseRequest request(Long orderId) {

        return new DispenseRequest(
                orderId,
                machineId,
                slotId,
                volume
        );
    }

    private int countCommands(Long orderId) {

        return jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM dispense_commands
                WHERE order_id = ?
                """,
                Integer.class,
                orderId
        );
    }

    @AfterEach
    void cleanUp() {
        for (Long orderId : createdOrders) {
                jdbc.update("""
                        DELETE FROM inventory_transactions
                        WHERE execution_id IN (
                        SELECT id
                        FROM dispense_executions
                        WHERE command_id IN (
                        SELECT id
                        FROM dispense_commands
                        WHERE order_id = ?
                        )
                        )
                        """, orderId);

                jdbc.update("""
                        DELETE FROM dispense_executions
                        WHERE command_id IN (
                        SELECT id
                        FROM dispense_commands
                        WHERE order_id = ?
                        )
                        """, orderId);

                jdbc.update("""
                        DELETE FROM dispense_commands
                        WHERE order_id = ?
                        """, orderId);

                jdbc.update("""
                        DELETE FROM orders
                        WHERE id = ?
                        """, orderId);
        }
        createdOrders.clear();
        // Restore original slot state.
        if (slotBefore != null && slotId != null) {
                jdbc.update("""
                                UPDATE machine_slots
                                SET current_volume_ml = ?,
                                    status = ?
                                WHERE id = ?
                                """,
                                slotBefore.get("current_volume_ml"),
                                slotBefore.get("status"),
                                slotId);
        }

        // Restore original machine state.
        if (machineBefore != null && machineId != null) {
                jdbc.update("""
                                UPDATE machines
                                SET connection_status = ?,
                                    last_ping_at = ?
                                WHERE id = ?
                                """,
                                machineBefore.get("connection_status"),
                                machineBefore.get("last_ping_at"),
                                machineId);
        }
    }

    // 1. Verify test environment

    @Test
    void shouldUseTestDatabaseAndDisableScheduler() {

        assertEquals(
                "scentstation_test",
                jdbc.queryForObject(
                        "SELECT DATABASE()",
                        String.class
                )
        );

        assertTrue(
                context.getBeansOfType(
                        DispenseDispatchWorker.class
                ).isEmpty()
        );

        assertTrue(
                context.getBeansOfType(
                        DispenseTimeoutJob.class
                ).isEmpty()
        );
    }

    // 2. Persist a command in MySQL

    @Test
    void shouldPersistDispenseCommand() {

        Long orderId = createPaidOrder();

        CommandView command =
                service.createCommand(request(orderId));

        assertNotNull(command.commandId());
        assertNotNull(command.commandToken());

        assertEquals("PENDING", command.status());
        assertEquals(1, countCommands(orderId));

        String storedStatus = jdbc.queryForObject("""
                SELECT status
                FROM dispense_commands
                WHERE id = ?
                """,
                String.class,
                command.commandId()
        );

        assertEquals("PENDING", storedStatus);

        BigDecimal storedVolume =
                jdbc.queryForObject("""
                    SELECT volume_ml
                    FROM dispense_commands
                    WHERE id = ?
                    """,
                    BigDecimal.class,
                    command.commandId()
                );

        assertNotNull(storedVolume);
        assertEquals(
                0,
                volume.compareTo(storedVolume)
        );
    }

    // 3. Reject duplicate command for same order

    @Test
    void shouldRejectDuplicateOrderCommand() {

        Long orderId = createPaidOrder();

        service.createCommand(request(orderId));

        assertThrows(
                ResourceConflictException.class,
                () -> service.createCommand(
                        request(orderId)
                )
        );

        assertEquals(1, countCommands(orderId));
    }

    // 4. Reject another order using a busy slot

    @Test
    void shouldRejectSecondOrderOnBusySlot() {

        Long firstOrder = createPaidOrder();
        Long secondOrder = createPaidOrder();

        service.createCommand(request(firstOrder));

        assertThrows(
                ResourceConflictException.class,
                () -> service.createCommand(
                        request(secondOrder)
                )
        );

        assertEquals(1, countCommands(firstOrder));
        assertEquals(0, countCommands(secondOrder));
    }

    // 5. Verify transaction rollback

    @Test
    void shouldRollbackCommandCreation() {

        Long orderId = createPaidOrder();

        TransactionTemplate transaction =
                new TransactionTemplate(
                        transactionManager
                );

        transaction.executeWithoutResult(status -> {

            service.createCommand(request(orderId));

            assertEquals(
                    1,
                    countCommands(orderId)
            );

            status.setRollbackOnly();
        });

        assertEquals(0, countCommands(orderId));
    }

    @Test
    void shouldPreventConcurrentDuplicateOrderCommands()
            throws Exception {

        Long orderId = createPaidOrder();
        List<Boolean> results = runConcurrently(
                () -> tryCreateCommand(orderId),
                () -> tryCreateCommand(orderId)
        );
        long successfulRequests = results.stream()
                .filter(Boolean::booleanValue)
                .count();

        assertEquals(1L, successfulRequests);
        assertEquals(1, countCommands(orderId));
    }

    @Test
    void shouldPreventConcurrentOrdersOnSameSlot()
            throws Exception {

        Long firstOrder = createPaidOrder();
        Long secondOrder = createPaidOrder();
        List<Boolean> results = runConcurrently(() -> tryCreateCommand(firstOrder),() -> tryCreateCommand(secondOrder) );

        long successfulRequests = results.stream()
                .filter(Boolean::booleanValue)
                .count();

        assertEquals(1L, successfulRequests);
        assertEquals( 1, countCommands(firstOrder)+ countCommands(secondOrder));
    }

    @Test
    void shouldAllowOnlyOneWorkerToClaimCommand()
            throws Exception {

        Long orderId = createPaidOrder();

        CommandView command = service.createCommand(request(orderId));

        jdbc.update("""
                UPDATE orders
                SET status = 'DISPENSING'
                WHERE id = ?
                """, orderId);

        Long commandId = command.commandId();
        List<Boolean> results = runConcurrently(
                () -> service.claimForDispatch(commandId)
                        != null,

                () -> service.claimForDispatch(commandId)
                        != null
        );

        long successfulClaims = results.stream()
                .filter(Boolean::booleanValue)
                .count();

        assertEquals(1L,successfulClaims,"Only one worker may claim a command");
        String storedStatus = jdbc.queryForObject("""
                SELECT status
                FROM dispense_commands
                WHERE id = ?
                """,
                String.class,
                commandId
        );
        assertEquals("SENT", storedStatus);
    }

}