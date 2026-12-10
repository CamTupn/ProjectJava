package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.dto.request.*;
import com.scentstation.dto.response.*;
import com.scentstation.entity.*;
import com.scentstation.service.MaintenanceTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/v1/maintenance-tickets")
@RequiredArgsConstructor
public class MaintenanceTicketController {
    private final MaintenanceTicketService service;
    private static final String READ="hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN')";
    private static final String MANAGE="hasRole('OPERATIONS_MANAGER')";
    private static final String WORK="hasRole('TECHNICIAN')";
    @PostMapping @PreAuthorize(MANAGE)
    public ResponseEntity<ApiResponse<MaintenanceTicketResponse>> create(@Valid @RequestBody CreateMaintenanceTicketRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Ticket created",service.create(req)));
    }
    @GetMapping @PreAuthorize(READ)
    public ApiResponse<Page<MaintenanceTicketResponse>> list(@RequestParam(required=false) Long tenantId, @RequestParam(required=false) Long machineId,
            @RequestParam(required=false) MaintenanceTicketStatus status, @RequestParam(required=false) Long technicianId,
            @RequestParam(required=false) MaintenancePriority priority,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime to, Pageable pageable) {
        return ApiResponse.success("Tickets retrieved",service.list(tenantId,machineId,status,technicianId,priority,from,to,pageable));
    }
    @GetMapping("/technicians") @PreAuthorize(MANAGE)
    public ApiResponse<List<MaintenanceTicketResponse.UserSummary>> technicianOptions() {
        return ApiResponse.success("Technicians retrieved",service.technicianOptions());
    }
    @GetMapping("/{id}") @PreAuthorize(READ)
    public ApiResponse<MaintenanceTicketResponse> detail(@PathVariable Long id) { return ApiResponse.success("Ticket retrieved",service.detail(id)); }
    @PatchMapping("/{id}/assign") @PreAuthorize(MANAGE)
    public ApiResponse<MaintenanceTicketResponse> assign(@PathVariable Long id,@Valid @RequestBody AssignMaintenanceRequest req) { return ApiResponse.success("Assigned",service.assign(id,req)); }
    @PatchMapping("/{id}/start") @PreAuthorize(WORK)
    public ApiResponse<MaintenanceTicketResponse> start(@PathVariable Long id) { return ApiResponse.success("Started",service.start(id)); }
    @PostMapping("/{id}/logs") @PreAuthorize(WORK)
    public ResponseEntity<ApiResponse<MaintenanceLogResponse>> addLog(@PathVariable Long id,@Valid @RequestBody MaintenanceLogRequest req) { return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Log added",service.addLog(id,req))); }
    @PatchMapping("/{id}/resolve") @PreAuthorize(WORK)
    public ApiResponse<MaintenanceTicketResponse> resolve(@PathVariable Long id,@Valid @RequestBody ResolveMaintenanceRequest req) { return ApiResponse.success("Resolved",service.resolve(id,req)); }
    @PatchMapping("/{id}/close") @PreAuthorize(MANAGE)
    public ApiResponse<MaintenanceTicketResponse> close(@PathVariable Long id,@Valid @RequestBody(required=false) CloseMaintenanceRequest req) { return ApiResponse.success("Closed",service.close(id,req)); }
    @PatchMapping("/{id}/cancel") @PreAuthorize(MANAGE)
    public ApiResponse<MaintenanceTicketResponse> cancel(@PathVariable Long id,@Valid @RequestBody CancelMaintenanceRequest req) { return ApiResponse.success("Cancelled",service.cancel(id,req)); }
    @GetMapping("/{id}/logs") @PreAuthorize(READ)
    public ApiResponse<Page<MaintenanceLogResponse>> history(@PathVariable Long id,Pageable pageable) { return ApiResponse.success("Logs retrieved",service.history(id,pageable)); }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> invalidBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error("Invalid request body",Map.of()));
    }
}
