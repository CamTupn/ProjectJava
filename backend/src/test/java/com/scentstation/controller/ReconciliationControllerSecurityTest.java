package com.scentstation.controller;

import com.scentstation.config.SecurityConfig;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.UserRepository;
import com.scentstation.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReconciliationController.class)
@Import(SecurityConfig.class)
class ReconciliationControllerSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean ReconciliationQueryService queries;
    @MockitoBean OrderReconciliationService orders;
    @MockitoBean DispenseReconciliationService dispense;
    @MockitoBean AuditLogService audit;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserRepository userRepository;

    private static final String ORDER = "/api/v1/orders/10";
    private static final String COMMAND = "/api/v1/dispense-commands/20";
    private static final String HISTORY = "/api/v1/reconciliations";
    private static final String ORDER_BODY = """
            {"reasonCode":"DEVICE_RESULT_VERIFIED","evidenceType":"DISPENSE_EXECUTION","evidenceId":30}
            """;
    private static final String COMMAND_BODY = """
            {"outcome":"SUCCESS","actualVolumeMl":0.150,"reasonCode":"DEVICE_RESULT_VERIFIED","evidenceType":"DEVICE_EVENT","evidenceId":40}
            """;

    @ParameterizedTest
    @ValueSource(strings={"PLATFORM_SUPER_ADMIN","BRAND_ADMIN","OPERATIONS_MANAGER"})
    void managersCanReadAndReconcile(String role) throws Exception {
        when(orders.reconcile(eq(10L), any())).thenReturn(new OrderReconciliationService.Result(10L,"DISPENSED",true,false,"RESOLVED"));
        when(dispense.reconcile(eq(20L), any())).thenReturn(new DispenseReconciliationService.Result(20L,30L,"SUCCESS",true,false));
        mvc.perform(get(ORDER+"/reconciliation").with(user("manager").roles(role))).andExpect(status().isOk());
        mvc.perform(get(COMMAND+"/reconciliation").with(user("manager").roles(role))).andExpect(status().isOk());
        mvc.perform(get(HISTORY).param("type","ORDER").with(user("manager").roles(role))).andExpect(status().isOk());
        mvc.perform(post(ORDER+"/reconcile").with(user("manager").roles(role)).contentType(MediaType.APPLICATION_JSON).content(ORDER_BODY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.disposition").value("RESOLVED"));
        mvc.perform(post(COMMAND+"/reconcile").with(user("manager").roles(role)).contentType(MediaType.APPLICATION_JSON).content(COMMAND_BODY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUCCESS"));
        verify(orders).reconcile(eq(10L),any()); verify(dispense).reconcile(eq(20L),any());
    }

    @Test void anonymousCannotAccessAnyEndpoint() throws Exception {
        mvc.perform(get(ORDER+"/reconciliation")).andExpect(status().isUnauthorized());
        mvc.perform(get(COMMAND+"/reconciliation")).andExpect(status().isUnauthorized());
        mvc.perform(get(HISTORY).param("type","ORDER")).andExpect(status().isUnauthorized());
        mvc.perform(post(ORDER+"/reconcile").contentType(MediaType.APPLICATION_JSON).content(ORDER_BODY)).andExpect(status().isUnauthorized());
        mvc.perform(post(COMMAND+"/reconcile").contentType(MediaType.APPLICATION_JSON).content(COMMAND_BODY)).andExpect(status().isUnauthorized());
        verifyNoInteractions(queries,orders,dispense,audit);
    }

    @Test void inventoryCannotAccessAnyEndpoint() throws Exception {
        var inventory = user("inventory").roles("INVENTORY_STAFF");
        mvc.perform(get(ORDER+"/reconciliation").with(inventory)).andExpect(status().isForbidden());
        mvc.perform(get(COMMAND+"/reconciliation").with(inventory)).andExpect(status().isForbidden());
        mvc.perform(get(HISTORY).param("type","ORDER").with(inventory)).andExpect(status().isForbidden());
        mvc.perform(post(ORDER+"/reconcile").with(inventory).contentType(MediaType.APPLICATION_JSON).content(ORDER_BODY)).andExpect(status().isForbidden());
        mvc.perform(post(COMMAND+"/reconcile").with(inventory).contentType(MediaType.APPLICATION_JSON).content(COMMAND_BODY)).andExpect(status().isForbidden());
        verifyNoInteractions(queries,orders,dispense,audit);
    }

    @Test void technicianCanReadCommandButCannotSettle() throws Exception {
        var technician = user("tech").roles("TECHNICIAN");
        mvc.perform(get(COMMAND+"/reconciliation").with(technician)).andExpect(status().isOk());
        mvc.perform(get(ORDER+"/reconciliation").with(technician)).andExpect(status().isForbidden());
        mvc.perform(post(ORDER+"/reconcile").with(technician).contentType(MediaType.APPLICATION_JSON).content(ORDER_BODY)).andExpect(status().isForbidden());
        mvc.perform(post(COMMAND+"/reconcile").with(technician).contentType(MediaType.APPLICATION_JSON).content(COMMAND_BODY)).andExpect(status().isForbidden());
        verifyNoInteractions(orders,dispense);
    }

    @Test void invalidBodiesReturnBadRequestWithoutCallingWrites() throws Exception {
        var manager = user("manager").roles("BRAND_ADMIN");
        mvc.perform(post(ORDER+"/reconcile").with(manager).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        mvc.perform(post(COMMAND+"/reconcile").with(manager).contentType(MediaType.APPLICATION_JSON).content(COMMAND_BODY.replace("0.150","-1"))).andExpect(status().isBadRequest());
        mvc.perform(post(COMMAND+"/reconcile").with(manager).contentType(MediaType.APPLICATION_JSON).content(COMMAND_BODY.replace("SUCCESS","UNKNOWN"))).andExpect(status().isBadRequest());
        verifyNoInteractions(orders,dispense);
    }

    @Test void serviceNotFoundAndConflictAreMapped() throws Exception {
        var manager = user("manager").roles("BRAND_ADMIN");
        when(queries.order(10L)).thenThrow(new ResourceNotFoundException("Not found"));
        when(dispense.reconcile(eq(20L),any())).thenThrow(new ResourceConflictException("Evidence mismatch"));
        mvc.perform(get(ORDER+"/reconciliation").with(manager)).andExpect(status().isNotFound());
        mvc.perform(post(COMMAND+"/reconcile").with(manager).contentType(MediaType.APPLICATION_JSON).content(COMMAND_BODY)).andExpect(status().isConflict());
    }
}
