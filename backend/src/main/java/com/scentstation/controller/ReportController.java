package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.dto.request.ReportGroupBy;
import com.scentstation.dto.response.*;
import com.scentstation.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/revenue")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')")
    public ResponseEntity<ApiResponse<RevenueReportResponse>> getRevenueReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") ReportGroupBy groupBy,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) Long tenantId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Revenue report retrieved successfully",
                reportService.getRevenueReport(from, to, groupBy, machineId, tenantId, locationId)
        ));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')")
    public ResponseEntity<ApiResponse<OrderReportResponse>> getOrderReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") ReportGroupBy groupBy,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) Long tenantId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Order report retrieved successfully",
                reportService.getOrderReport(from, to, groupBy, machineId, tenantId, locationId)
        ));
    }

    @GetMapping("/dispense")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')")
    public ResponseEntity<ApiResponse<DispenseReportResponse>> getDispenseReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") ReportGroupBy groupBy,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) Long tenantId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Dispense report retrieved successfully",
                reportService.getDispenseReport(from, to, groupBy, machineId, tenantId, locationId)
        ));
    }

    @GetMapping("/machines")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')")
    public ResponseEntity<ApiResponse<PageResponse<MachinePerformanceItemResponse>>> getMachinePerformanceReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) Long tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {
        return ResponseEntity.ok(ApiResponse.success(
                "Machine performance report retrieved successfully",
                reportService.getMachinePerformanceReport(
                        from, to, machineId, tenantId, page, size, sortBy, sortDir, locationId)
        ));
    }

    @GetMapping("/tenants")
    @PreAuthorize("hasRole('PLATFORM_SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<TenantReportItemResponse>>> getTenantReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Tenant report retrieved successfully",
                reportService.getTenantReport(from, to, tenantId, page, size)
        ));
    }
}
