package com.scentstation.integration;

import com.scentstation.common.security.CurrentUserPrincipal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.AfterEach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;

import java.util.List;
import java.util.Set;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
class PaymentIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mockMvc;
    private Long testOrderId;
    private Long testPaymentId;


    @BeforeEach
    void setUp() {
            assertEquals("scentstation_test",
                jdbc.queryForObject("SELECT DATABASE()",String.class));
            mockMvc = MockMvcBuilders
                            .webAppContextSetup(context)
                            .apply(springSecurity())
                            .build();
            createPaymentFixture();
    }

    private void createPaymentFixture() {

            String suffix = UUID.randomUUID().toString();

            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

            Map<String, Object> orderValues = Map.of(
                            "tenant_id", 1L,
                            "machine_id", 1L,
                            "slot_id", 1L,
                            "product_id", 1L,
                            "product_name_snapshot", "Citrus Morning",
                            "unit_price", new BigDecimal("5000.00"),
                            "currency", "VND",
                            "status", "PAID");

            testOrderId = new SimpleJdbcInsert(jdbc)
                            .withTableName("orders")
                            .usingColumns(
                                            orderValues.keySet()
                                                            .toArray(new String[0]))
                            .usingGeneratedKeyColumns("id")
                            .executeAndReturnKey(orderValues)
                            .longValue();

            Map<String, Object> paymentValues = Map.of(
                            "order_id", testOrderId,
                            "payment_ref", "PAY-IT-" + suffix,
                            "provider", "DEMO_GATEWAY",
                            "amount", new BigDecimal("5000.00"),
                            "currency", "VND",
                            "status", "SUCCESS",
                            "gateway_transaction_id", "GW-IT-" + suffix,
                            "paid_at", now);

            testPaymentId = new SimpleJdbcInsert(jdbc)
                            .withTableName("payments")
                            .usingColumns(
                                            paymentValues.keySet()
                                                            .toArray(new String[0]))
                            .usingGeneratedKeyColumns("id")
                            .executeAndReturnKey(paymentValues)
                            .longValue();
    }

    @AfterEach
    void cleanUp() {
        if (testPaymentId != null) {
            jdbc.update("DELETE FROM payments WHERE id = ?",testPaymentId);
        }
        if (testOrderId != null) {
            jdbc.update("DELETE FROM orders WHERE id = ?",testOrderId);
        }
    }

    private RequestPostProcessor authenticatedUser(
            Long userId,
            String username,
            Long tenantId,
            String tenantCode,
            String role
    ) {

        CurrentUserPrincipal principal =
                new CurrentUserPrincipal(
                        userId,
                        username,
                        tenantId,
                        tenantCode,
                        Set.of(role)
                );

        UsernamePasswordAuthenticationToken token =
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + role
                                )
                        )
                );

        return authentication(token);
    }


    // IT-P01: Brand Admin accesses own tenant payment

    @Test
    void brandAdminCanReadOwnTenantPayment()
                    throws Exception {
            mockMvc.perform(
                get("/api/v1/payments/" + testPaymentId)
                        .with(authenticatedUser(
                                1L,
                                "brandadmin",
                                1L,
                                "SCENT-DEMO",
                                "BRAND_ADMIN")))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.id").value(testPaymentId.intValue()))
                        .andExpect(jsonPath("$.orderId").value(testOrderId.intValue()));
    }
    // IT-P02: Cross-tenant payment access is rejected

    @Test
    void brandAdminCannotReadOtherTenantPayment()
                    throws Exception {

            mockMvc.perform(
                get("/api/v1/payments/" + testPaymentId)
                        .with(authenticatedUser(
                                6L,
                                "admin_aroma",
                                2L,
                                "AROMA-DEMO",
                                "BRAND_ADMIN")))
                .andExpect(status().isNotFound());
    }

    // IT-P03: Operations Manager reads own tenant payment

    @Test
    void operationsManagerCanReadOwnTenantPayment()
                    throws Exception {

            mockMvc.perform(
                get("/api/v1/payments/" + testPaymentId)
                        .with(authenticatedUser(
                                3L,
                                "ops_scent",
                                1L,
                                "SCENT-DEMO",
                                "OPERATIONS_MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                               .value(testPaymentId.intValue()))
                .andExpect(jsonPath("$.orderId")
                .value(testOrderId.intValue()));
    }

    // IT-P04: Platform Super Admin has global access

    @Test
    void platformAdminCanReadPayment()
                    throws Exception {

            mockMvc.perform(
                get("/api/v1/payments/" + testPaymentId)
                        .with(authenticatedUser(
                                2L,
                                "platformadmin",
                                null,
                                null,
                                 "PLATFORM_SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                .value(testPaymentId.intValue()));
    }

    // IT-P05: Cross-tenant order filter returns no data

    @Test
    void brandAdminCannotListOtherTenantPayments()
                    throws Exception {

            mockMvc.perform(
                            get("/api/v1/payments")
                                            .param("orderId", testOrderId.toString())
                                            .with(authenticatedUser(
                                                            6L,
                                                            "admin_aroma",
                                                            2L,
                                                            "AROMA-DEMO",
                                                            "BRAND_ADMIN")))
                            .andExpect(status().isOk())
                            .andExpect(jsonPath("$.length()").value(0));
    }

    // IT-P06: Same-tenant order filter works correctly

    @Test
    void brandAdminCanListOwnTenantPayments()
                    throws Exception {

            mockMvc.perform(
                get("/api/v1/payments")
                                .param("orderId", testOrderId.toString())
                                .with(authenticatedUser(
                                                1L,
                                                "brandadmin",
                                                1L,
                                                "SCENT-DEMO",
                                                "BRAND_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                                .value(testPaymentId.intValue()))
                .andExpect(jsonPath("$[0].orderId")
                                .value(testOrderId.intValue()));
    }
}
