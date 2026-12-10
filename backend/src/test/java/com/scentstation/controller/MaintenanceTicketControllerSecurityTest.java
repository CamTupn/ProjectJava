package com.scentstation.controller;

import com.scentstation.config.SecurityConfig;
import com.scentstation.repository.UserRepository;
import com.scentstation.service.JwtService;
import com.scentstation.service.MaintenanceTicketService;
import org.junit.jupiter.api.Test;
import java.util.List;
import com.scentstation.dto.response.MaintenanceTicketResponse;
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

@WebMvcTest(MaintenanceTicketController.class)
@Import(SecurityConfig.class)
class MaintenanceTicketControllerSecurityTest {
    private static final String BASE="/api/v1/maintenance-tickets";
    @Autowired MockMvc mvc;
    @MockitoBean MaintenanceTicketService service;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserRepository userRepository;

    @Test void platformCanFilterByTenant() throws Exception {
        when(service.list(eq(1L),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),any())).thenReturn(Page.empty());
        mvc.perform(get(BASE).param("tenantId","1").with(user("admin").roles("PLATFORM_SUPER_ADMIN")))
                .andExpect(status().isOk());
        verify(service).list(eq(1L),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),any());
    }
    @Test void operationsCanLoadTechnicianOptions() throws Exception {
        when(service.technicianOptions()).thenReturn(List.of(new MaintenanceTicketResponse.UserSummary(4L,"Scent Technician")));
        mvc.perform(get(BASE+"/technicians").with(user("ops").roles("OPERATIONS_MANAGER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value(4))
                .andExpect(jsonPath("$.data[0].fullName").value("Scent Technician"));
    }
    @ParameterizedTest @ValueSource(strings={"PLATFORM_SUPER_ADMIN","BRAND_ADMIN","TECHNICIAN","INVENTORY_STAFF"})
    void otherRolesCannotLoadTechnicianOptions(String role) throws Exception {
        mvc.perform(get(BASE+"/technicians").with(user("u").roles(role))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
    @Test void anonymousTechnicianOptionsDenied() throws Exception {
        mvc.perform(get(BASE+"/technicians")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
    @Test void anonymous401() throws Exception { mvc.perform(get(BASE)).andExpect(status().isUnauthorized()); }
    @ParameterizedTest @ValueSource(strings={"INVENTORY_STAFF"})
    void deniedReaders(String role) throws Exception {
        mvc.perform(get(BASE).with(user("u").roles(role))).andExpect(status().isForbidden());
        mvc.perform(get(BASE+"/1/logs").with(user("u").roles(role))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
    @ParameterizedTest @ValueSource(strings={"PLATFORM_SUPER_ADMIN","BRAND_ADMIN","OPERATIONS_MANAGER","TECHNICIAN"})
    void readers(String role) throws Exception {
        when(service.list(isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),any())).thenReturn(Page.empty());
        mvc.perform(get(BASE).with(user("u").roles(role))).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
    }
    @Test void platformAdminCannotWrite() throws Exception {
        var admin=user("u").roles("PLATFORM_SUPER_ADMIN");
        mvc.perform(post(BASE).with(admin).contentType(MediaType.APPLICATION_JSON).content("{\"machineId\":1,\"title\":\"Pump\",\"description\":\"Inspect\"}")).andExpect(status().isForbidden());
        mvc.perform(patch(BASE+"/1/start").with(user("u").roles("PLATFORM_SUPER_ADMIN"))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
    @Test void wrongRoleCannotStartOrAssign() throws Exception {
        mvc.perform(patch(BASE+"/1/start").with(user("u").roles("OPERATIONS_MANAGER"))).andExpect(status().isForbidden());
        mvc.perform(patch(BASE+"/1/assign").with(user("u").roles("TECHNICIAN")).contentType(MediaType.APPLICATION_JSON).content("{\"technicianId\":2}")).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
    @Test void invalidCreate400() throws Exception {
        mvc.perform(post(BASE).with(user("u").roles("OPERATIONS_MANAGER")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"machineId\":1,\"title\":\"\",\"description\":\"check\",\"priority\":\"WRONG\"}")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
    @Test void invalidResolve400() throws Exception {
        mvc.perform(patch(BASE+"/1/resolve").with(user("u").roles("TECHNICIAN")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"work\"}")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
    @Test void malformedJson400() throws Exception {
        mvc.perform(post(BASE).with(user("u").roles("OPERATIONS_MANAGER")).contentType(MediaType.APPLICATION_JSON).content("{")).andExpect(status().isBadRequest());
    }
}
