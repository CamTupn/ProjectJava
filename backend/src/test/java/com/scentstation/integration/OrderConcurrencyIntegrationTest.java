package com.scentstation.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.scentstation.dto.request.CreateOrderRequest;
import com.scentstation.dto.response.CreateOrderResponse;
import com.scentstation.entity.Order;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.service.OrderService;
import com.scentstation.service.KioskCatalogService;
import com.scentstation.dto.response.KioskProductResponse;
import com.scentstation.repository.OrderRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.data.domain.PageRequest;

@SpringBootTest
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(
        named = "RUN_INTEGRATION_TESTS",
        matches = "true"
)
class OrderConcurrencyIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OrderService orderService;

    @Autowired
    private KioskCatalogService kioskCatalogService;

    @Autowired
    private OrderRepository orderRepository;

    private long tenantId;
    private long productId;
    private long machineId;
    private long slotId;
    private long secondSlotId;

    // =====================================================
    // TEST FIXTURE
    // =====================================================

    @BeforeEach
    void createFixture() {

        assertEquals(
                "scentstation_test",
                jdbc.queryForObject(
                        "SELECT DATABASE()", String.class),
                "Integration tests must use scentstation_test"
        );

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        tenantId = insert(
                "tenants",
                "name", "Order IT " + suffix,
                "code", "ORD" + suffix,
                "status", "ACTIVE"
        );

        productId = insert(
                "products",
                "tenant_id", tenantId,
                "sku", "SKU" + suffix,
                "name", "Ocean Mist",
                "price", new BigDecimal("15000.00"),
                "volume_per_spray_ml", new BigDecimal("2.00"),
                "status", "ACTIVE"
        );

        machineId = insert(
                "machines",
                "tenant_id", tenantId,
                "machine_code", "M" + suffix,
                "serial_number", "S" + suffix,
                "device_identity", "D" + suffix,
                "connection_status", "ONLINE",
                "operational_status", "ACTIVE"
        );

        slotId = createSlot(1);
        secondSlotId = createSlot(2);
    }

    private long createSlot(int slotNumber) {

        return insert(
                "machine_slots",
                "machine_id", machineId,
                "slot_number", slotNumber,
                "product_id", productId,
                "capacity_ml", new BigDecimal("50.00"),
                "current_volume_ml", new BigDecimal("2.00"),
                "low_stock_threshold_ml", new BigDecimal("10.00"),
                "status", "LOW_STOCK"
        );
    }

    // =====================================================
    // CLEANUP
    // =====================================================

    @AfterEach
    void cleanUp() {

            if (tenantId == 0) {
                    return;
            }

            jdbc.update(
                "DELETE FROM dispense_commands WHERE order_id IN "
                + "(SELECT id FROM orders WHERE tenant_id = ?)",
                tenantId);

        jdbc.update(
            "DELETE FROM orders WHERE tenant_id = ?",
             tenantId);

        jdbc.update(
             "DELETE FROM machine_slots WHERE machine_id = ?",
              machineId);

        jdbc.update(
             "DELETE FROM machines WHERE id = ?",
              machineId);

        jdbc.update(
              "DELETE FROM products WHERE id = ?",
               productId);

        jdbc.update(
             "DELETE FROM tenants WHERE id = ?",
              tenantId);
    }

    // =====================================================
    // CONCURRENCY TESTS
    // =====================================================

    @Test
    void concurrentOrdersOnSameSlotOnlyOneSucceeds()
            throws Exception {

        List<Boolean> results = runConcurrently(
                () -> tryCreateOrder(slotId),
                () -> tryCreateOrder(slotId)
        );

        long successes = results.stream()
                .filter(Boolean::booleanValue)
                .count();

        assertEquals(
                1L,
                successes,
                "Only one active order may be created"
        );

        assertEquals(1, countOrders(slotId));

        assertEquals(
                1,
                countOrdersByStatus(
                        slotId,
                        Order.STATUS_PENDING_PAYMENT
                )
        );

        assertEquals(
                new BigDecimal("2.00"),
                currentVolume(slotId),
                "Creating an order must not deduct inventory"
        );
    }

    @Test
    void activePendingOrderBlocksAnotherOrder() {

        createExistingOrder(
                slotId,
                Order.STATUS_PENDING_PAYMENT,
                now().plusMinutes(5)
        );

        assertThrows(
                ResourceConflictException.class,
                () -> createOrder(slotId)
        );

        assertEquals(1, countOrders(slotId));
    }

    @Test
    void paidOrderBlocksAnotherOrder() {

        createExistingOrder(
                slotId,
                Order.STATUS_PAID,
                now().minusMinutes(5)
        );

        assertThrows(
                ResourceConflictException.class,
                () -> createOrder(slotId)
        );

        assertEquals(1, countOrders(slotId));
    }

    @Test
    void dispensingOrderBlocksAnotherOrder() {

        createExistingOrder(
                slotId,
                Order.STATUS_DISPENSING,
                now().minusMinutes(5)
        );

        assertThrows(
                ResourceConflictException.class,
                () -> createOrder(slotId)
        );

        assertEquals(1, countOrders(slotId));
    }

    @Test
    void expiredPendingOrderDoesNotBlockNewOrder() {

        createExistingOrder(
                slotId,
                Order.STATUS_PENDING_PAYMENT,
                now().minusMinutes(5));

        CreateOrderResponse response = createOrder(slotId);

        assertNotNull(response.id());

        assertEquals(
                Order.STATUS_PENDING_PAYMENT,
                response.status());

        assertNotNull(response.accessToken());

        assertEquals(2, countOrders(slotId));
    }

    @Test
    void completedOrderDoesNotBlockNewOrder() {

        createExistingOrder(
                slotId,
                Order.STATUS_DISPENSED,
                now().minusMinutes(5)
        );

        CreateOrderResponse response = createOrder(slotId);

        assertNotNull(response.id());

        assertEquals(
                Order.STATUS_PENDING_PAYMENT,
                response.status()
        );

        assertEquals(2, countOrders(slotId));
    }

    @Test
    void concurrentOrdersOnDifferentSlotsBothSucceed()
            throws Exception {

        List<Boolean> results = runConcurrently(
                () -> tryCreateOrder(slotId),
                () -> tryCreateOrder(secondSlotId)
        );

        long successes = results.stream()
                .filter(Boolean::booleanValue)
                .count();

        assertEquals(2L, successes);

        assertEquals(1, countOrders(slotId));
        assertEquals(1, countOrders(secondSlotId));

        assertEquals(
                new BigDecimal("2.00"),
                currentVolume(slotId)
        );

        assertEquals(
                new BigDecimal("2.00"),
                currentVolume(secondSlotId)
        );
    }


    @Test
    void catalogHidesSlotAfterOrderCreated() {

        List<KioskProductResponse> before = kioskCatalogService.getAvailableProducts(machineId);

        assertEquals(2, before.size());

        createOrder(slotId);

        List<KioskProductResponse> after = kioskCatalogService.getAvailableProducts(machineId);

        assertEquals(1, after.size());
        assertEquals(secondSlotId, after.get(0).slotId());
    }

    @Test
    void catalogShowsSlotWhenPendingOrderExpired() {

        createExistingOrder(
                slotId,
                Order.STATUS_PENDING_PAYMENT,
                now().minusMinutes(5));

        List<KioskProductResponse> result = kioskCatalogService.getAvailableProducts(machineId);

        assertEquals(2, result.size());

        assertTrue(result.stream().anyMatch(
                item -> item.slotId() == slotId));
    }

    @Test
    void catalogShowsSlotWhenOrderCompleted() {

        createExistingOrder(
                slotId,
                Order.STATUS_DISPENSED,
                now().minusMinutes(5));

        List<KioskProductResponse> result = kioskCatalogService.getAvailableProducts(machineId);

        assertEquals(2, result.size());

        assertTrue(result.stream().anyMatch(
                item -> item.slotId() == slotId));
    }


    // ORDER RECOVERY INTEGRATION TESTS
    @Test
    void recoveryDetectsStalledPaidOrder() {

            long orderId = createRecoveryOrder(
                            Order.STATUS_PAID,
                            10);

            List<Order> result = findStalledOrders();

            assertTrue(
                            containsOrder(result, orderId),
                            "Stalled PAID order must be detected");

            assertEquals(
                            Order.STATUS_PAID,
                            currentOrderStatus(orderId));
    }

    @Test
    void recoveryDetectsStalledDispensingOrder() {

            long orderId = createRecoveryOrder(
                            Order.STATUS_DISPENSING,
                            10);

            List<Order> result = findStalledOrders();

            assertTrue(
                            containsOrder(result, orderId),
                            "Stalled DISPENSING order must be detected");

            assertEquals(
                            Order.STATUS_DISPENSING,
                            currentOrderStatus(orderId));
    }

    @Test
    void recoveryIgnoresRecentlyPaidOrder() {

            long orderId = createRecoveryOrder(
                            Order.STATUS_PAID,
                            1);

            List<Order> result = findStalledOrders();

            assertFalse(
                            containsOrder(result, orderId),
                            "Recently paid order must not be reported");
    }

    @Test
    void recoveryIgnoresOrderWithDispenseCommand() {

            long orderId = createRecoveryOrder(
                            Order.STATUS_DISPENSING,
                            10);

            createRecoveryDispenseCommand(orderId);

            List<Order> result = findStalledOrders();

            assertFalse(
                            containsOrder(result, orderId),
                            "Order with existing command must not be reported");
    }

    @Test
    void recoveryIgnoresTerminalAndReviewOrders() {

            long pendingId = createRecoveryOrder(
                            Order.STATUS_PENDING_PAYMENT,
                            10);

            long completedId = createRecoveryOrder(
                            Order.STATUS_DISPENSED,
                            10);

            long expiredId = createRecoveryOrder(
                            Order.STATUS_EXPIRED,
                            10);

            long failedId = createRecoveryOrder(
                            Order.STATUS_FAILED,
                            10);

            long reviewId = createRecoveryOrder(
                            Order.STATUS_REVIEW,
                            10);

            List<Order> result = findStalledOrders();

            assertFalse(containsOrder(result, pendingId));
            assertFalse(containsOrder(result, completedId));
            assertFalse(containsOrder(result, expiredId));
            assertFalse(containsOrder(result, failedId));
            assertFalse(containsOrder(result, reviewId));
    }

    @Test
    void recoveryDetectionDoesNotModifyBusinessData() {

            long orderId = createRecoveryOrder(
                            Order.STATUS_PAID,
                            10);

            BigDecimal volumeBefore = currentVolume(slotId);

            int ordersBefore = countOrders(slotId);

            List<Order> firstScan = findStalledOrders();
            List<Order> secondScan = findStalledOrders();

            assertTrue(containsOrder(firstScan, orderId));
            assertTrue(containsOrder(secondScan, orderId));

            assertEquals(
                            Order.STATUS_PAID,
                            currentOrderStatus(orderId));

            assertEquals(
                            volumeBefore,
                            currentVolume(slotId));

            assertEquals(
                            ordersBefore,
                            countOrders(slotId));

            Integer commandCount = jdbc.queryForObject(
                            """
                                            SELECT COUNT(*)
                                            FROM dispense_commands
                                            WHERE order_id = ?
                                            """,
                            Integer.class,
                            orderId);

            assertEquals(0, commandCount);

            Integer transactionCount = jdbc.queryForObject(
                            """
                                            SELECT COUNT(*)
                                            FROM inventory_transactions
                                            WHERE order_id = ?
                                            """,
                            Integer.class,
                            orderId);

            assertEquals(0, transactionCount);
    }

    // =====================================================
    // ORDER HELPERS
    // =====================================================

    private CreateOrderResponse createOrder(long targetSlotId) {

        return orderService.createOrder(
                new CreateOrderRequest(
                        machineId,
                        targetSlotId,
                        productId
                )
        );
    }

    private boolean tryCreateOrder(long targetSlotId) {

        try {

            createOrder(targetSlotId);
            return true;

        } catch (ResourceConflictException ex) {

            assertEquals(
                    "Slot already has an active order",
                    ex.getMessage()
            );

            return false;
        }
    }

    private long createExistingOrder(
            long targetSlotId,
            String status,
            LocalDateTime expiresAt
    ) {

        return insert(
                "orders",
                "tenant_id", tenantId,
                "machine_id", machineId,
                "slot_id", targetSlotId,
                "product_id", productId,
                "product_name_snapshot", "Ocean Mist",
                "unit_price", new BigDecimal("15000.00"),
                "currency", "VND",
                "status", status,
                "expires_at", expiresAt
        );
    }

    private LocalDateTime now() {

        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private int countOrders(long targetSlotId) {

        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE slot_id = ?",
                Integer.class,
                targetSlotId
        );

        return count == null ? 0 : count;
    }

    private int countOrdersByStatus(
            long targetSlotId,
            String status
    ) {

        Integer count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM orders
                WHERE slot_id = ?
                  AND status = ?
                """,
                Integer.class,
                targetSlotId,
                status
        );

        return count == null ? 0 : count;
    }

    private BigDecimal currentVolume(long targetSlotId) {

        return jdbc.queryForObject(
                """
                SELECT current_volume_ml
                FROM machine_slots
                WHERE id = ?
                """,
                BigDecimal.class,
                targetSlotId
        );
    }

    // =====================================================
    // CONCURRENCY HELPER
    // =====================================================

    private <T> List<T> runConcurrently(
            Callable<T> first,
            Callable<T> second
    ) throws Exception {

        ExecutorService pool =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {

            Future<T> firstFuture = pool.submit(() -> {

                ready.countDown();

                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Start signal timed out"
                    );
                }

                return first.call();
            });

            Future<T> secondFuture = pool.submit(() -> {

                ready.countDown();

                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Start signal timed out"
                    );
                }

                return second.call();
            });

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both workers must be ready"
            );

            start.countDown();

            return List.of(
                    firstFuture.get(30, TimeUnit.SECONDS),
                    secondFuture.get(30, TimeUnit.SECONDS)
            );

        } finally {

            start.countDown();
            pool.shutdownNow();

            assertTrue(
                    pool.awaitTermination(30, TimeUnit.SECONDS),
                    "Worker threads must terminate before cleanup"
            );
        }
    }

    // =====================================================
    // DATABASE HELPER
    // =====================================================

    private long insert(
            String table,
            Object... columnsAndValues
    ) {

        Map<String, Object> values = new LinkedHashMap<>();

        for (int i = 0; i < columnsAndValues.length; i += 2) {

            values.put(
                    (String) columnsAndValues[i],
                    columnsAndValues[i + 1]
            );
        }

        return new SimpleJdbcInsert(jdbc)
                .withTableName(table)
                .usingColumns(
                        values.keySet().toArray(new String[0])
                )
                .usingGeneratedKeyColumns("id")
                .executeAndReturnKey(values)
                .longValue();
    }


    // RECOVERY TEST HELPERS
    private long createRecoveryOrder(
                    String status,
                    long minutesAgo) {

            long orderId = createExistingOrder(
                            slotId,
                            status,
                            now().plusMinutes(5));

            jdbc.update("""
                            UPDATE orders
                            SET updated_at = ?
                            WHERE id = ?
                            """,
                            now().minusMinutes(minutesAgo),
                            orderId);

            return orderId;
    }

    private List<Order> findStalledOrders() {

            return orderRepository.findStalledOrdersWithoutCommand(
                            now().minusMinutes(5),
                            PageRequest.of(0, 100));
    }

    private boolean containsOrder(
                    List<Order> orders,
                    long orderId) {

            return orders.stream()
                            .anyMatch(order -> order.getId().equals(orderId));
    }

    private long createRecoveryDispenseCommand(long orderId) {

            return insert(
                            "dispense_commands",
                            "command_token", UUID.randomUUID().toString(),
                            "order_id", orderId,
                            "machine_id", machineId,
                            "slot_id", slotId,
                            "command_type", "CUSTOMER_ORDER",
                            "volume_ml", new BigDecimal("2.00"),
                            "status", "PENDING",
                            "created_at", now().minusMinutes(10));
    }

    private String currentOrderStatus(long orderId) {

            return jdbc.queryForObject(
                            "SELECT status FROM orders WHERE id = ?",
                            String.class,
                            orderId);
    }

}
