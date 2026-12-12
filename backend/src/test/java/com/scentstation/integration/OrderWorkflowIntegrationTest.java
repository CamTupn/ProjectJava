package com.scentstation.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.scentstation.contract.PaymentNotice;
import com.scentstation.contract.PaymentView;
import com.scentstation.contract.DispenseNotice;
import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.dto.request.CreateRefillRequest;
import com.scentstation.dto.response.RefillResponse;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.service.RefillService;
import com.scentstation.service.KioskCatalogService;
import com.scentstation.dto.request.CreateOrderRequest;
import com.scentstation.dto.response.CreateOrderResponse;
import com.scentstation.entity.Order;
import com.scentstation.entity.PaymentStatus;
import com.scentstation.entity.DispenseExecutionStatus;
import com.scentstation.service.OrderService;
import com.scentstation.service.PaymentService;
import com.scentstation.service.DispenseService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
        "dispense.scheduler.enabled=false",
        "scentstation.mqtt.enabled=false",
        "spring.jpa.open-in-view=false"
})
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(
        named = "RUN_INTEGRATION_TESTS",
        matches = "true"
)
class OrderWorkflowIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private DispenseService dispenseService;

    @Autowired
    private RefillService refillService;
    
    @Autowired
    private KioskCatalogService kioskCatalogService;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;
    private long tenantId;
    private long productId;
    private long machineId;
    private long slotId;

    // =====================================================
    // TEST FIXTURE
    // =====================================================

    @BeforeEach
    void createFixture() {

        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        assertEquals(
                "scentstation_test",
                jdbc.queryForObject(
                        "SELECT DATABASE()",
                        String.class
                )
        );

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        tenantId = insert(
                "tenants",
                "name", "Workflow IT " + suffix,
                "code", "WF" + suffix,
                "status", "ACTIVE"
        );

        productId = insert(
                "products",
                "tenant_id", tenantId,
                "sku", "WF" + suffix,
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

        slotId = insert(
                "machine_slots",
                "machine_id", machineId,
                "slot_number", 1,
                "product_id", productId,
                "capacity_ml", new BigDecimal("100.00"),
                "current_volume_ml", new BigDecimal("30.00"),
                "low_stock_threshold_ml", new BigDecimal("10.00"),
                "status", "AVAILABLE"
        );
    }

    // =====================================================
    // CLEANUP
    // =====================================================

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        if (tenantId == 0) {
            return;
        }

        // Remove audit rows created by this test tenant before deleting its parent.
        jdbc.update("DELETE FROM audit_logs WHERE tenant_id = ?", tenantId);

        jdbc.update(
                "DELETE FROM inventory_transactions WHERE slot_id = ?",
                slotId
        );

        jdbc.update(
                "DELETE FROM refills WHERE slot_id = ?",
                slotId
        );

        jdbc.update(
                "DELETE FROM dispense_executions WHERE command_id IN "
                        + "(SELECT id FROM dispense_commands WHERE slot_id = ?)",
                slotId
        );

        jdbc.update(
                "DELETE FROM dispense_commands WHERE slot_id = ?",
                slotId
        );

        jdbc.update(
                "DELETE FROM payments WHERE order_id IN "
                        + "(SELECT id FROM orders WHERE tenant_id = ?)",
                tenantId
        );

        jdbc.update(
                "DELETE FROM orders WHERE tenant_id = ?",
                tenantId
        );

        jdbc.update(
                "DELETE FROM machine_slots WHERE id = ?",
                slotId
        );

        jdbc.update(
                "DELETE FROM machines WHERE id = ?",
                machineId
        );

        jdbc.update(
                "DELETE FROM products WHERE id = ?",
                productId
        );

        jdbc.update(
                "DELETE FROM tenants WHERE id = ?",
                tenantId
        );
    }

    // =====================================================
    // E2E-01: CREATE ORDER
    // =====================================================

    @Test
    void createOrderIssuesTokenAndPreservesInventory() {

        CreateOrderResponse order = createOrder();

        assertNotNull(order.id());

        assertNotNull(order.accessToken());

        assertEquals(
                Order.STATUS_PENDING_PAYMENT,
                order.status()
        );

        assertEquals(
                Order.STATUS_PENDING_PAYMENT,
                orderStatus(order.id())
        );

        assertVolume("30.00");

        assertEquals(
                0,
                countCommands(order.id())
        );

        assertEquals(
                0,
                countInventoryTransactions(order.id())
        );
    }

    // =====================================================
    // E2E-02: PAYMENT SUCCESS CREATES COMMAND
    // =====================================================

    @Test
    void successfulPaymentAutomaticallyCreatesDispenseCommand() {

        CreateOrderResponse order = createOrder();

        PaymentView payment =
                paymentService.createPayment(order.id());

        assertEquals(
                PaymentStatus.PENDING,
                payment.status()
        );

        PaymentView result =
                paymentService.processCallback(
                        successfulNotice(payment)
                );

        assertEquals(
                PaymentStatus.SUCCESS,
                result.status()
        );

        assertEquals(
                Order.STATUS_DISPENSING,
                orderStatus(order.id())
        );

        assertEquals(
                1,
                countCommands(order.id())
        );

        assertEquals(
                "PENDING",
                commandStatus(order.id())
        );

        assertVolume("30.00");

        assertEquals(
                0,
                countInventoryTransactions(order.id())
        );
    }

    // =====================================================
    // E2E-03: COMPLETE ORDER WORKFLOW
    // =====================================================

    @Test
    void completeWorkflowDeductsInventoryAndCompletesOrder() {

        CreateOrderResponse order = createOrder();

        PaymentView payment =
                paymentService.createPayment(order.id());

        paymentService.processCallback(
                successfulNotice(payment)
        );

        assertEquals(
                Order.STATUS_DISPENSING,
                orderStatus(order.id())
        );

        Long commandId = commandId(order.id());

        assertNotNull(
                dispenseService.claimForDispatch(commandId)
        );

        String token = commandToken(commandId);

        dispenseService.acknowledge(token, machineId);

        assertEquals(
                "ACKNOWLEDGED",
                commandStatus(order.id())
        );

        dispenseService.recordNotice(
                successfulDispenseNotice(token)
        );

        assertEquals(
                Order.STATUS_DISPENSED,
                orderStatus(order.id())
        );

        assertVolume("28.00");

        assertEquals(
                1,
                countCommands(order.id())
        );

        assertEquals(
                1,
                countExecutions(commandId)
        );

        assertEquals(
                1,
                countInventoryTransactions(order.id())
        );

        assertEquals(
                0,
                new BigDecimal("-2.00").compareTo(
                        inventoryVolumeChange(order.id())
                )
        );
    }

    // =====================================================
    // E2E-04: DUPLICATE PAYMENT CALLBACK
    // =====================================================

    @Test
    void duplicatePaymentCallbackDoesNotCreateSecondCommand() {

        CreateOrderResponse order = createOrder();

        PaymentView payment =
                paymentService.createPayment(order.id());

        PaymentNotice notice =
                successfulNotice(payment);

        paymentService.processCallback(notice);

        paymentService.processCallback(notice);

        assertEquals(
                Order.STATUS_DISPENSING,
                orderStatus(order.id())
        );

        assertEquals(
                1,
                countCommands(order.id())
        );

        assertEquals(
                1,
                count(
                        "payments WHERE order_id = ?",
                        order.id()
                )
        );

        assertVolume("30.00");

        assertEquals(
                0,
                countInventoryTransactions(order.id())
        );
    }

    // =====================================================
    // E2E-05: DUPLICATE DISPENSE RESULT
    // =====================================================

    @Test
    void duplicateDispenseResultDoesNotDeductInventoryTwice() {

        CreateOrderResponse order = createOrder();

        PaymentView payment =
                paymentService.createPayment(order.id());

        paymentService.processCallback(
                successfulNotice(payment)
        );

        Long commandId = commandId(order.id());

        assertNotNull(
                dispenseService.claimForDispatch(commandId)
        );

        String token = commandToken(commandId);

        dispenseService.acknowledge(token, machineId);

        DispenseNotice notice =
                successfulDispenseNotice(token);

        dispenseService.recordNotice(notice);
        assertVolume("28.00");
        dispenseService.recordNotice(notice);
        assertVolume("28.00");
        assertEquals(Order.STATUS_DISPENSED, orderStatus(order.id()));
        assertEquals(1, countExecutions(commandId));
        assertEquals( 1,countInventoryTransactions(order.id()));
    }


    @Test
    void failedPaymentDoesNotCreateDispenseCommand() {

        CreateOrderResponse order = createOrder();

        PaymentView payment = paymentService.createPayment(order.id());

        PaymentNotice notice = new PaymentNotice(
                payment.paymentRef(),
                payment.orderId(),
                payment.amount(),
                payment.currency(),
                PaymentStatus.FAILED,
                "GW-FAILED-" + UUID.randomUUID(),
                null,
                null,
                false);

        PaymentView result = paymentService.processCallback(notice);

        assertEquals(PaymentStatus.FAILED,result.status());
        assertEquals(Order.STATUS_PENDING_PAYMENT, orderStatus(order.id()));
        assertEquals(0, countCommands(order.id()));
        assertEquals(0, countInventoryTransactions(order.id()));
        assertVolume("30.00");
    }


    @Test
    void lateSuccessfulPaymentMovesOrderToReview() {

        CreateOrderResponse order = createOrder();

        PaymentView payment = paymentService.createPayment(order.id());

        // Simulate an expired order.
        jdbc.update(
                "UPDATE orders SET expires_at = ?, status = ? "
                        + "WHERE id = ?",
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusMinutes(5),
                Order.STATUS_EXPIRED,
                order.id());

        PaymentView result = paymentService.processCallback(successfulNotice(payment));

        assertEquals(PaymentStatus.SUCCESS, result.status());

        assertEquals(Order.STATUS_REVIEW, orderStatus(order.id()));

        assertEquals(0, countCommands(order.id()));

        assertEquals(0, countInventoryTransactions(order.id()));

        assertVolume("30.00");
    }


    @Test
    void failedDispenseDoesNotDeductInventory() {

        CreateOrderResponse order = createOrder();

        PaymentView payment = paymentService.createPayment(order.id());

        paymentService.processCallback(
                successfulNotice(payment));

        assertEquals(Order.STATUS_DISPENSING, orderStatus(order.id()));

        Long commandId = commandId(order.id());

        assertNotNull(dispenseService.claimForDispatch(commandId));

        String token = commandToken(commandId);

        dispenseService.acknowledge(token, machineId);

        DispenseNotice notice = new DispenseNotice(
                token,
                machineId,
                DispenseExecutionStatus.FAILED,
                "PUMP_FAILURE",
                null,
                BigDecimal.ZERO);

        dispenseService.recordNotice(notice);

        assertEquals(Order.STATUS_FAILED, orderStatus(order.id()));

        assertEquals("FAILED", commandStatus(order.id()));

        assertEquals(1, countCommands(order.id()));

        assertEquals(1, countExecutions(commandId));

        assertEquals(0, countInventoryTransactions(order.id()));

        assertVolume("30.00");
    }


    @Test
    void uncertainDispenseMovesOrderToReviewWithoutDeduction() {

        CreateOrderResponse order = createOrder();

        PaymentView payment = paymentService.createPayment(order.id());

        paymentService.processCallback(
                successfulNotice(payment));

        Long commandId = commandId(order.id());

        assertNotNull(
                dispenseService.claimForDispatch(commandId));

        String token = commandToken(commandId);

        dispenseService.acknowledge(token, machineId);

        DispenseNotice notice = new DispenseNotice(
                token,
                machineId,
                DispenseExecutionStatus.UNCERTAIN,
                "DEVICE_TIMEOUT",
                null,
                BigDecimal.ZERO);

        dispenseService.recordNotice(notice);

        assertEquals(Order.STATUS_REVIEW, orderStatus(order.id()));

        assertEquals("UNCERTAIN", commandStatus(order.id()));

        assertEquals(1, countCommands(order.id()));

        assertEquals(1, countExecutions(commandId));

        assertEquals(0, countInventoryTransactions(order.id()));

        assertVolume("30.00");
    }


    // =====================================================
    // E2E-10: HTTP KIOSK ACCESS TOKEN SECURITY
    // =====================================================

    @Test
    void validKioskTokenAllowsReadingOwnOrder()
            throws Exception {

        CreateOrderResponse order = createOrder();

        mockMvc.perform(
                get("/api/v1/kiosk/orders/" + order.id())
                        .header(
                                "X-Order-Token",
                                order.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id")
                        .value(order.id().intValue()))
                .andExpect(jsonPath("$.data.machineId")
                        .value((int) machineId))
                .andExpect(jsonPath("$.data.slotId")
                        .value((int) slotId))
                .andExpect(jsonPath("$.data.status")
                        .value(Order.STATUS_PENDING_PAYMENT))
                .andExpect(jsonPath("$.data.accessToken")
                        .doesNotExist());
    }

    @Test
    void missingKioskTokenCannotReadOrder()
            throws Exception {

        CreateOrderResponse order = createOrder();

        mockMvc.perform(
                get("/api/v1/kiosk/orders/" + order.id()))
                .andExpect(status().isNotFound());
    }

    @Test
    void tamperedKioskTokenCannotReadOrder()
            throws Exception {

        CreateOrderResponse order = createOrder();

        String tamperedToken = order.accessToken() + "x";

        mockMvc.perform(
                get("/api/v1/kiosk/orders/" + order.id())
                        .header("X-Order-Token", tamperedToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void tokenForAnotherOrderCannotReadExistingOrder()
            throws Exception {

        CreateOrderResponse orderA = createOrder();

        jdbc.update(
                "UPDATE orders SET status = ? WHERE id = ?",
                Order.STATUS_EXPIRED,
                orderA.id());

        CreateOrderResponse orderB = createOrder();

        assertNotEquals(orderA.id(), orderB.id());

        mockMvc.perform(
                get("/api/v1/kiosk/orders/" + orderB.id())
                        .header(
                                "X-Order-Token",
                                orderA.accessToken()))
                .andExpect(status().isNotFound());

        // Verify that Order B actually exists.
        mockMvc.perform(
                get("/api/v1/kiosk/orders/" + orderB.id())
                        .header(
                                "X-Order-Token",
                                orderB.accessToken()))
                .andExpect(status().isOk());
    }

    @Test
    void validKioskTokenAllowsCreatingPayment()
            throws Exception {

        CreateOrderResponse order = createOrder();

        mockMvc.perform(
                post("/api/v1/kiosk/orders/"
                        + order.id() + "/payments")
                        .header(
                                "X-Order-Token",
                                order.accessToken()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId")
                        .value(order.id().intValue()))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"));

        assertEquals(
                1,
                count(
                        "payments WHERE order_id = ?",
                        order.id()));

        assertEquals(0, countCommands(order.id()));

        assertVolume("30.00");
    }

    @Test
    void validKioskTokenAllowsReadingOwnPayments()
            throws Exception {

        CreateOrderResponse order = createOrder();

        paymentService.createPayment(order.id());

        mockMvc.perform(
                get("/api/v1/kiosk/orders/"
                        + order.id() + "/payments")
                        .header(
                                "X-Order-Token",
                                order.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].orderId")
                        .value(order.id().intValue()))
                .andExpect(jsonPath("$[0].status")
                        .value("PENDING"));
    }

    @Test
    void tokenForAnotherOrderCannotAccessPayments()
            throws Exception {

        CreateOrderResponse orderA = createOrder();

        jdbc.update(
                "UPDATE orders SET status = ? WHERE id = ?",
                Order.STATUS_EXPIRED,
                orderA.id());

        CreateOrderResponse orderB = createOrder();

        String url = "/api/v1/kiosk/orders/"
                + orderB.id() + "/payments";

        // Invalid token must not create a payment.
        mockMvc.perform(
                post(url)
                        .header(
                                "X-Order-Token",
                                orderA.accessToken()))
                .andExpect(status().isNotFound());

        assertEquals(
                0,
                count(
                        "payments WHERE order_id = ?",
                        orderB.id()));

        // Create a real payment for Order B.
        paymentService.createPayment(orderB.id());

        // Order A token must not read Order B payment.
        mockMvc.perform(
                get(url)
                        .header(
                                "X-Order-Token",
                                orderA.accessToken()))
                .andExpect(status().isNotFound());

        // Missing token must also be rejected.
        mockMvc.perform(get(url))
                .andExpect(status().isNotFound());

        // Correct token can read the payment.
        mockMvc.perform(
                get(url)
                        .header(
                                "X-Order-Token",
                                orderB.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        assertEquals(0, countCommands(orderB.id()));

        assertVolume("30.00");
    }

    @Test
    void anonymousUserCannotAccessManagementApis()
            throws Exception {

        CreateOrderResponse order = createOrder();

        mockMvc.perform(
                get("/api/v1/orders/" + order.id()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                get("/api/v1/orders/" + order.id())
                        .header(
                                "X-Order-Token",
                                order.accessToken()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                get("/api/v1/payments"))
                .andExpect(status().isUnauthorized());
    }


    @Test
    void refillAfterCompletedOrderPreservesInventoryConsistency() {
        // Initial inventory.
        assertVolume("30.00");

        assertEquals(
                1,
                kioskCatalogService
                        .getAvailableProducts(machineId)
                        .size());

        // Customer creates an order.
        CreateOrderResponse order = createOrder();

        assertTrue(
                kioskCatalogService
                        .getAvailableProducts(machineId)
                        .isEmpty());

        // Successful payment.
        PaymentView payment = paymentService.createPayment(order.id());

        paymentService.processCallback(
                successfulNotice(payment));

        assertEquals(
                Order.STATUS_DISPENSING,
                orderStatus(order.id()));

        // Device dispatch and acknowledgement.
        Long commandId = commandId(order.id());

        assertNotNull(
                dispenseService.claimForDispatch(commandId));

        String token = commandToken(commandId);

        dispenseService.acknowledge(token, machineId);

        // Successful dispense.
        dispenseService.recordNotice(
                successfulDispenseNotice(token));

        assertEquals(Order.STATUS_DISPENSED,orderStatus(order.id()));
        assertVolume("28.00");

        assertEquals(1, countInventoryTransactions(order.id()));

        // Product becomes available again.
        assertEquals(1, kioskCatalogService 
            .getAvailableProducts(machineId)
            .size());

        // Inventory staff adds 10 ml.
        authenticateAsInventoryStaff();

        RefillResponse refill = refillService.createRefill(
                refillRequest("10.00"));

        assertNotNull(refill.id());

        assertVolume("38.00");

        assertEquals(1, countRefills());

        assertEquals(1, countRefillTransactions());

        // Refill transaction must record +10 ml.
        assertEquals(
                0,
                new BigDecimal("10.00").compareTo(
                        refillVolumeChange(refill.id())));

        // Original sale transaction must remain unchanged.
        assertEquals(
                0,
                new BigDecimal("-2.00").compareTo(
                        inventoryVolumeChange(order.id())));

        assertEquals(
                1,
                countInventoryTransactions(order.id()));

        assertEquals(
                2,
                count(
                        "inventory_transactions WHERE slot_id = ?",
                        slotId));

        assertEquals(
                Order.STATUS_DISPENSED,
                orderStatus(order.id()));

        assertEquals(1, countCommands(order.id()));

        assertEquals(1, countExecutions(commandId));
    }


    @Test
    void refillDuringDispensingIsRejectedWithoutInventoryChanges() {
        CreateOrderResponse order = createOrder();

        PaymentView payment = paymentService.createPayment(order.id());
        paymentService.processCallback(
                successfulNotice(payment));

        assertEquals(
                Order.STATUS_DISPENSING,
                orderStatus(order.id()));
        assertEquals(
                1,
                countCommands(order.id()));
        authenticateAsInventoryStaff();
        assertThrows(
                ResourceConflictException.class,
                () -> refillService.createRefill(
                        refillRequest("10.00")));

        assertVolume("30.00");
        assertEquals(0, countRefills());
        assertEquals(0, countRefillTransactions());
        assertEquals(
                0,
                countInventoryTransactions(order.id()));
        assertEquals(
                Order.STATUS_DISPENSING,
                orderStatus(order.id()));
        assertEquals(
                1,
                countCommands(order.id()));
    }


    @Test
    void uncertainDispenseBlocksRefillAndNewCustomerOrder() {
        CreateOrderResponse order = createOrder();

        PaymentView payment = paymentService.createPayment(order.id());

        paymentService.processCallback(
                successfulNotice(payment));

        Long commandId = commandId(order.id());

        assertNotNull(dispenseService.claimForDispatch(commandId));
        String token = commandToken(commandId);

        dispenseService.acknowledge(token, machineId);
        dispenseService.recordNotice(
                new DispenseNotice(
                        token,
                        machineId,
                        DispenseExecutionStatus.UNCERTAIN,
                        "DEVICE_TIMEOUT",
                        null,
                        BigDecimal.ZERO));

        assertEquals(Order.STATUS_REVIEW, orderStatus(order.id()));
        assertEquals("UNCERTAIN", commandStatus(order.id()));
        assertVolume("30.00");

        // Product must not appear in the catalog.
        assertTrue(
                kioskCatalogService
                        .getAvailableProducts(machineId)
                        .isEmpty());

        // A new customer order must be rejected.
        assertThrows(
                ResourceConflictException.class,
                () -> createOrder());

        // Inventory staff must not refill the unresolved slot.
        authenticateAsInventoryStaff();

        assertThrows(
                ResourceConflictException.class,
                () -> refillService.createRefill(
                        refillRequest("10.00")));

        assertEquals(0, countRefills());

        assertEquals(0, countRefillTransactions());

        assertEquals(
                0,
                countInventoryTransactions(order.id()));

        assertEquals(
                1,
                count("orders WHERE slot_id = ?", slotId));

        assertEquals(
                1,
                countCommands(order.id()));

        assertEquals(
                1,
                countExecutions(commandId));

        assertVolume("30.00");
    }

    // =====================================================
    // WORKFLOW HELPERS
    // =====================================================

    private CreateOrderResponse createOrder() {

        return orderService.createOrder(
                new CreateOrderRequest(
                        machineId,
                        slotId,
                        productId
                )
        );
    }

    private PaymentNotice successfulNotice(
            PaymentView payment
    ) {

        return new PaymentNotice(
                payment.paymentRef(),
                payment.orderId(),
                payment.amount(),
                payment.currency(),
                PaymentStatus.SUCCESS,
                "GW-" + UUID.randomUUID(),
                LocalDateTime.now(ZoneOffset.UTC),
                null,
                false
        );
    }

    private DispenseNotice successfulDispenseNotice(
            String token
    ) {

        return new DispenseNotice(
                token,
                machineId,
                DispenseExecutionStatus.SUCCESS,
                null,
                null,
                new BigDecimal("2.00")
        );
    }

    // =====================================================
    // DATABASE ASSERTION HELPERS
    // =====================================================

    private String orderStatus(Long orderId) {

        return jdbc.queryForObject(
                "SELECT status FROM orders WHERE id = ?",
                String.class,
                orderId
        );
    }

    private Long commandId(Long orderId) {

        return jdbc.queryForObject(
                "SELECT id FROM dispense_commands WHERE order_id = ?",
                Long.class,
                orderId
        );
    }

    private String commandToken(Long commandId) {

        return jdbc.queryForObject(
                "SELECT command_token FROM dispense_commands WHERE id = ?",
                String.class,
                commandId
        );
    }

    private String commandStatus(Long orderId) {

        return jdbc.queryForObject(
                "SELECT status FROM dispense_commands WHERE order_id = ?",
                String.class,
                orderId
        );
    }

    private int countCommands(Long orderId) {

        return count(
                "dispense_commands WHERE order_id = ?",
                orderId
        );
    }

    private int countExecutions(Long commandId) {

        return count(
                "dispense_executions WHERE command_id = ?",
                commandId
        );
    }

    private int countInventoryTransactions(Long orderId) {

        return count(
                "inventory_transactions WHERE order_id = ?",
                orderId
        );
    }

    private BigDecimal inventoryVolumeChange(Long orderId) {

        return jdbc.queryForObject(
                "SELECT volume_change_ml FROM inventory_transactions "
                        + "WHERE order_id = ? "
                        + "AND transaction_type = 'DISPENSE_SALE'",
                BigDecimal.class,
                orderId
        );
    }

    private void assertVolume(String expected) {

        BigDecimal current = jdbc.queryForObject(
                "SELECT current_volume_ml FROM machine_slots WHERE id = ?",
                BigDecimal.class,
                slotId
        );

        assertNotNull(current);

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(current),
                "Unexpected inventory volume"
        );
    }

    private int count(String fromAndWhere, Object... args) {

        Integer result = jdbc.queryForObject(
                "SELECT COUNT(*) FROM " + fromAndWhere,
                Integer.class,
                args
        );

        return result == null ? 0 : result;
    }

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


    private void authenticateAsInventoryStaff() {

        CurrentUserPrincipal principal = new CurrentUserPrincipal(
            null,
            "workflow-inventory",
            tenantId,
            "WF",
            Set.of("INVENTORY_STAFF"));

        SecurityContextHolder.getContext()
            .setAuthentication(
                new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(
                        new SimpleGrantedAuthority("ROLE_INVENTORY_STAFF"))));
    }

    private CreateRefillRequest refillRequest(String volume) {

        CreateRefillRequest request = new CreateRefillRequest();
        request.setSlotId(slotId);
        request.setVolumeMl(new BigDecimal(volume));
        request.setNotes("Workflow integration test");
        return request;
    }

    private int countRefills() {

        return count(
                "refills WHERE slot_id = ?",
                slotId);
    }

    private int countRefillTransactions() {

        return count(
                "inventory_transactions WHERE slot_id = ? "
                        + "AND transaction_type = 'REFILL'",
                slotId);
    }

    private BigDecimal refillVolumeChange(Long refillId) {

        return jdbc.queryForObject(
                "SELECT volume_change_ml "
                        + "FROM inventory_transactions "
                        + "WHERE refill_id = ? "
                        + "AND transaction_type = 'REFILL'",
                BigDecimal.class,
                refillId);
    }

}
