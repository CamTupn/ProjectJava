
package com.scentstation.controller;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.response.*;
import com.scentstation.service.MonitoringService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/monitoring")
@RequiredArgsConstructor
@PreAuthorize("""
        hasAnyRole(
            'PLATFORM_SUPER_ADMIN',
            'BRAND_ADMIN',
            'OPERATIONS_MANAGER',
            'TECHNICIAN'
        )
        """)
public class MonitoringController {

    private final MonitoringService monitoringService;
    private final CurrentUserService currentUserService;

    @GetMapping("/overview")
    public ResponseEntity<MonitoringOverviewResponse> getOverview(@RequestParam(required = false) Long tenantId) {

        return ResponseEntity.ok(
                monitoringService.getOverview(
                        readTenantId(tenantId)
                )
        );
    }

    @GetMapping("/machines/{machineId}")
    public ResponseEntity<MachineMonitoringResponse> getMachineMonitoring(
            @PathVariable Long machineId,
            @RequestParam(required = false) Long tenantId
    ) {

        return ResponseEntity.ok(
                monitoringService.getMachineMonitoring(
                        machineId,
                        readTenantId(tenantId)
                )
        );
    }

    @GetMapping("/machines/{machineId}/sensor-readings")
    public ResponseEntity<Page<SensorReadingResponse>> getSensorReadings(
            @PathVariable Long machineId,
            @RequestParam(required = false) Long tenantId,
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                monitoringService.getSensorReadings(
                        machineId,
                        readTenantId(tenantId),
                        pageable
                )
        );
    }

    @GetMapping("/machines/{machineId}/device-events")
    public ResponseEntity<Page<DeviceEventResponse>> getDeviceEvents(
            @PathVariable Long machineId,
            @RequestParam(required = false) Long tenantId,
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                monitoringService.getDeviceEvents(
                        machineId,
                        readTenantId(tenantId),
                        pageable
                )
        );
    }

    private Long readTenantId(Long requestedTenantId) {
        if (currentUserService.isPlatformAdmin()) {
            if (requestedTenantId == null) {
                throw new AccessDeniedException("Select a tenant first");
            }
            if (requestedTenantId <= 0) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid tenantId");
            }
            return requestedTenantId;
        }
        Long ownTenantId = getCurrentTenantId();
        if (requestedTenantId != null && !ownTenantId.equals(requestedTenantId)) {
            throw new AccessDeniedException("Cannot access another tenant");
        }
        return ownTenantId;
    }

    private Long getCurrentTenantId() {

        Long tenantId =
                currentUserService.getCurrentTenantId();

        if (tenantId == null) {
            throw new AccessDeniedException(
                    "A tenant-scoped account is required"
            );
        }

        return tenantId;
    }
}
