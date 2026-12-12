package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.dto.response.MaintenanceTicketResponse;
import com.scentstation.service.VerificationRequestService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dispense-commands/{id}/technical-verifications/request")
public class VerificationRequestController {
    private final VerificationRequestService service;
    public VerificationRequestController(VerificationRequestService service) { this.service = service; }
    @PostMapping
    @PreAuthorize("hasAnyRole('BRAND_ADMIN','OPERATIONS_MANAGER')")
    public ApiResponse<MaintenanceTicketResponse> request(@PathVariable Long id) {
        return ApiResponse.success("Verification requested", service.request(id));
    }
}
