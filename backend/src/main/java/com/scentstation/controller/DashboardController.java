package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.dto.response.*;
import com.scentstation.service.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN', 'INVENTORY_STAFF')")
    public ResponseEntity<ApiResponse<DashboardOverviewResponse>> getOverview(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                "Dashboard overview retrieved successfully",
                dashboardService.getOverview(tenantId, machineId, from, to, locationId)
        ));
    }

    @GetMapping("/machines")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')")
    public ResponseEntity<ApiResponse<MachineDashboardResponse>> getMachines(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Machine dashboard retrieved successfully",
                dashboardService.getMachines(tenantId, machineId, locationId)
        ));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')")
    public ResponseEntity<ApiResponse<OrderDashboardResponse>> getOrders(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                "Order dashboard retrieved successfully",
                dashboardService.getOrders(tenantId, machineId, from, to, locationId)
        ));
    }

    @GetMapping("/revenue")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')")
    public ResponseEntity<ApiResponse<RevenueDashboardResponse>> getRevenue(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                "Revenue dashboard retrieved successfully",
                dashboardService.getRevenue(tenantId, machineId, from, to, locationId)
        ));
    }

    @GetMapping("/dispense")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')")
    public ResponseEntity<ApiResponse<DispenseDashboardResponse>> getDispense(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                "Dispense dashboard retrieved successfully",
                dashboardService.getDispense(tenantId, machineId, from, to, locationId)
        ));
    }

    @GetMapping("/inventory")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'INVENTORY_STAFF')")
    public ResponseEntity<ApiResponse<InventoryDashboardResponse>> getInventory(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Inventory dashboard retrieved successfully",
                dashboardService.getInventory(tenantId, machineId, locationId)
        ));
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')")
    public ResponseEntity<ApiResponse<AlertDashboardResponse>> getAlerts(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Alert dashboard retrieved successfully",
                dashboardService.getAlerts(tenantId, machineId, locationId)
        ));
    }

    @GetMapping("/maintenance")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')")
    public ResponseEntity<ApiResponse<MaintenanceDashboardResponse>> getMaintenance(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Maintenance dashboard retrieved successfully",
                dashboardService.getMaintenance(tenantId, machineId, locationId)
        ));
    }
}
