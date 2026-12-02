
package com.scentstation.integration;

import com.scentstation.common.security.CurrentUserPrincipal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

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

import java.util.List;
import java.util.Set;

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
class PaymentIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        assertEquals(
                "scentstation_test",
                jdbc.queryForObject(
                        "SELECT DATABASE()",
                        String.class
                )
        );

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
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
                get("/api/v1/payments/1")
                        .with(authenticatedUser(
                                1L,
                                "brandadmin",
                                1L,
                                "SCENT-DEMO",
                                "BRAND_ADMIN"
                        ))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.orderId").value(1));
    }

    // IT-P02: Cross-tenant payment access is rejected

    @Test
    void brandAdminCannotReadOtherTenantPayment()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/payments/1")
                        .with(authenticatedUser(
                                6L,
                                "admin_aroma",
                                2L,
                                "AROMA-DEMO",
                                "BRAND_ADMIN"
                        ))
        )
                .andExpect(status().isNotFound());
    }

    // IT-P03: Operations Manager reads own tenant payment

    @Test
    void operationsManagerCanReadOwnTenantPayment()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/payments/1")
                        .with(authenticatedUser(
                                3L,
                                "ops_scent",
                                1L,
                                "SCENT-DEMO",
                                "OPERATIONS_MANAGER"
                        ))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.orderId").value(1));
    }

    // IT-P04: Platform Super Admin has global access

    @Test
    void platformAdminCanReadPayment()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/payments/1")
                        .with(authenticatedUser(
                                2L,
                                "platformadmin",
                                null,
                                null,
                                "PLATFORM_SUPER_ADMIN"
                        ))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    // IT-P05: Cross-tenant order filter returns no data

    @Test
    void brandAdminCannotListOtherTenantPayments()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/payments")
                        .param("orderId", "1")
                        .with(authenticatedUser(
                                6L,
                                "admin_aroma",
                                2L,
                                "AROMA-DEMO",
                                "BRAND_ADMIN"
                        ))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // IT-P06: Same-tenant order filter works correctly

    @Test
    void brandAdminCanListOwnTenantPayments()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/payments")
                        .param("orderId", "1")
                        .with(authenticatedUser(
                                1L,
                                "brandadmin",
                                1L,
                                "SCENT-DEMO",
                                "BRAND_ADMIN"
                        ))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].orderId").value(1));
    }
}
