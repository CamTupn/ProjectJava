package com.scentstation.controller;

import com.scentstation.config.SecurityConfig;
import com.scentstation.repository.UserRepository;
import com.scentstation.security.KioskTokenService;
import com.scentstation.service.JwtService;
import com.scentstation.service.PaymentService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(PaymentController.class)
@Import(SecurityConfig.class)
class PaymentControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private KioskTokenService kioskTokenService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void operationsManagerCanReadPayments() throws Exception {

        when(paymentService.findPayments(null, null))
                .thenReturn(java.util.List.of());

        mockMvc.perform(get("/api/v1/payments")
                        .with(user("ops")
                                .roles("OPERATIONS_MANAGER")))
                .andExpect(status().isOk());

        verify(paymentService).findPayments(null, null);
    }

    @Test
    void unauthorizedRoleCannotReadPayments()
            throws Exception {

        mockMvc.perform(get("/api/v1/payments")
                        .with(user("tech")
                                .roles("TECHNICIAN")))
                .andExpect(status().isForbidden());

        verify(paymentService, never())
                .findPayments(null, null);
    }

    @Test
    void invalidKioskTokenReturnsNotFound()
            throws Exception {

        when(kioskTokenService.verify("bad", 10L))
                .thenReturn(false);

        mockMvc.perform(
                post("/api/v1/kiosk/orders/10/payments")
                        .header("X-Order-Token", "bad"))
                .andExpect(status().isNotFound());

        verify(paymentService, never())
                .createPayment(10L);
    }

    @Test
    void missingKioskTokenReturnsNotFound()
            throws Exception {

        mockMvc.perform(
                post("/api/v1/kiosk/orders/10/payments"))
                .andExpect(status().isNotFound());

        verify(paymentService, never())
                .createPayment(10L);
    }

    @Test
    void validKioskTokenAllowsAnonymousRead()
            throws Exception {

        when(kioskTokenService.verify("valid-token", 10L))
                .thenReturn(true);

        when(paymentService.findPaymentsForKiosk(10L, null))
                .thenReturn(java.util.List.of());

        mockMvc.perform(
                get("/api/v1/kiosk/orders/10/payments")
                        .header("X-Order-Token", "valid-token"))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedUserCannotReadManagementPayments()
            throws Exception {

        mockMvc.perform(get("/api/v1/payments"))
                .andExpect(status().isUnauthorized());
    }


    // =====================================================
    // KIOSK PAYMENT SECURITY HARDENING
    // =====================================================

    @Test
    void tokenForAnotherOrderCannotCreatePayment()
                    throws Exception {

            KioskTokenService realTokenService = new KioskTokenService(
                            "unit-test-only-secret-0123456789abcdef");

            String token = realTokenService.issue(10L);

            when(kioskTokenService.verify(token, 11L))
                            .thenReturn(realTokenService.verify(token, 11L));

            mockMvc.perform(
                            post("/api/v1/kiosk/orders/11/payments")
                                            .header("X-Order-Token", token))
                            .andExpect(status().isNotFound());

            verifyNoInteractions(paymentService);
    }

    @Test
    void tokenForAnotherOrderCannotReadPayments()
                    throws Exception {

            KioskTokenService realTokenService = new KioskTokenService(
                            "unit-test-only-secret-0123456789abcdef");

            String token = realTokenService.issue(10L);

            when(kioskTokenService.verify(token, 11L))
                            .thenReturn(realTokenService.verify(token, 11L));

            mockMvc.perform(
                            get("/api/v1/kiosk/orders/11/payments")
                                            .header("X-Order-Token", token))
                            .andExpect(status().isNotFound());

            verifyNoInteractions(paymentService);
    }

    @Test
    void missingKioskTokenCannotReadPayments()
                    throws Exception {

            mockMvc.perform(
                            get("/api/v1/kiosk/orders/10/payments"))
                            .andExpect(status().isNotFound());

            verifyNoInteractions(paymentService);
    }
}