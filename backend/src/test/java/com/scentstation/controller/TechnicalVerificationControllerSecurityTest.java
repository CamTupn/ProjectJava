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
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TechnicalVerificationController.class)
@Import(SecurityConfig.class)
class TechnicalVerificationControllerSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean TechnicalVerificationService submissions;
    @MockitoBean TechnicalVerificationApprovalService approvals;
    @MockitoBean TechnicalVerificationQueryService queries;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserRepository userRepository;
    private static final String URL = "/api/v1/dispense-commands/20/technical-verifications";
    private static final String BODY = "{\"maintenanceLogId\":5,\"outcome\":\"SUCCESS\",\"actualVolumeMl\":0.12}";
    private static final String DECISION = "{\"decision\":\"APPROVE\"}";
    @Test void anonymousDenied() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isUnauthorized());
        mvc.perform(post(URL+"/5/decision").contentType(MediaType.APPLICATION_JSON).content(DECISION)).andExpect(status().isUnauthorized());
        verifyNoInteractions(submissions,approvals,queries);
    }
    @ParameterizedTest @ValueSource(strings={"PLATFORM_SUPER_ADMIN","BRAND_ADMIN","OPERATIONS_MANAGER"})
    void managersCanReadAndDecideNotSubmit(String role) throws Exception {
        when(queries.list(20L,0,20)).thenReturn(Page.empty());
        var principal=user("manager").roles(role);
        mvc.perform(get(URL).with(principal)).andExpect(status().isOk());
        mvc.perform(post(URL+"/5/decision").with(principal).contentType(MediaType.APPLICATION_JSON).content(DECISION)).andExpect(status().isOk());
        mvc.perform(post(URL).with(principal).contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isForbidden());
        verify(approvals).decide(eq(20L),eq(5L),any()); verifyNoInteractions(submissions);
    }
    @Test void technicianCanSubmitAndReadNotDecide() throws Exception {
        when(queries.list(20L,0,20)).thenReturn(Page.empty());
        var principal=user("tech").roles("TECHNICIAN");
        mvc.perform(get(URL).with(principal)).andExpect(status().isOk());
        mvc.perform(post(URL).with(principal).contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isOk());
        mvc.perform(post(URL+"/5/decision").with(principal).contentType(MediaType.APPLICATION_JSON).content(DECISION)).andExpect(status().isForbidden());
        verify(submissions).submit(eq(20L),any()); verifyNoInteractions(approvals);
    }
    @Test void inventoryDenied() throws Exception {
        var principal=user("inventory").roles("INVENTORY_STAFF");
        mvc.perform(get(URL).with(principal)).andExpect(status().isForbidden());
        mvc.perform(post(URL).with(principal).contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isForbidden());
        mvc.perform(post(URL+"/5/decision").with(principal).contentType(MediaType.APPLICATION_JSON).content(DECISION)).andExpect(status().isForbidden());
        verifyNoInteractions(submissions,approvals,queries);
    }
    @Test void badInputRejected() throws Exception {
        mvc.perform(post(URL).with(user("tech").roles("TECHNICIAN")).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        mvc.perform(post(URL+"/5/decision").with(user("manager").roles("BRAND_ADMIN")).contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"UNKNOWN\"}")).andExpect(status().isBadRequest());
        verifyNoInteractions(submissions,approvals);
    }
    @Test void serviceErrorsMapped() throws Exception {
        when(queries.list(20L,0,20)).thenThrow(new ResourceNotFoundException("Not found"));
        when(submissions.submit(eq(20L),any())).thenThrow(new ResourceConflictException("Duplicate"));
        mvc.perform(get(URL).with(user("manager").roles("BRAND_ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(post(URL).with(user("tech").roles("TECHNICIAN")).contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isConflict());
    }
}
