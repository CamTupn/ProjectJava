package com.scentstation.controller;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.response.AlertResponse;
import com.scentstation.entity.AlertStatus;
import com.scentstation.entity.AlertType;
import com.scentstation.dto.response.AlertMachineOption;
import org.springframework.security.core.Authentication;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import com.scentstation.service.AlertService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;
    private final CurrentUserService currentUserService;

    @GetMapping
    @PreAuthorize("""
            hasAnyRole(
                'PLATFORM_SUPER_ADMIN',
            'BRAND_ADMIN',
                'OPERATIONS_MANAGER',
                'TECHNICIAN',
                'INVENTORY_STAFF'
            )
            """)
    public ResponseEntity<Page<AlertResponse>> listAlerts(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) AlertStatus status,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) AlertType type,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String search,
            Pageable pageable
    ) {

        if (locationId != null || type != null || severity != null || search != null) {
            return ResponseEntity.ok(alertService.searchAlerts(readTenantId(tenantId), status, machineId,
                    locationId, type, severity, search, pageable));
        }
        return ResponseEntity.ok(
                alertService.getAlerts(
                        readTenantId(tenantId),
                        status,
                        machineId,
                        pageable
                )
        );
    }

    @GetMapping("/machine-options")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN','INVENTORY_STAFF')")
    public List<AlertMachineOption> machineOptions(@RequestParam(required = false) Long tenantId) {
        return alertService.machineOptions(readTenantId(tenantId));
    }

    private Set<String> roles(Authentication authentication) {
        return authentication.getAuthorities().stream().map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5)).collect(Collectors.toSet());
    }

    @PostMapping("/{id}/acknowledge")
    @PreAuthorize("""
            hasAnyRole(
                'OPERATIONS_MANAGER',
                'TECHNICIAN',
                'INVENTORY_STAFF'
            )
            """)
    public ResponseEntity<AlertResponse> acknowledge(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                alertService.acknowledge(
                        id,
                        getCurrentTenantId(),
                        getCurrentUserId()
                )
        );
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("""
            hasAnyRole(
                'OPERATIONS_MANAGER',
                'TECHNICIAN',
                'INVENTORY_STAFF'
            )
            """)
    public ResponseEntity<AlertResponse> resolve(
            @PathVariable Long id, Authentication authentication
    ) {

        return ResponseEntity.ok(
                alertService.resolve(
                        id,
                        getCurrentTenantId(),
                        getCurrentUserId(), roles(authentication)
                )
        );
    }

    @PostMapping("/{id}/dismiss")
    @PreAuthorize("hasRole('OPERATIONS_MANAGER')")
    public ResponseEntity<AlertResponse> dismiss(
            @PathVariable Long id, Authentication authentication
    ) {

        return ResponseEntity.ok(
                alertService.dismiss(
                        id,
                        getCurrentTenantId(),
                        getCurrentUserId(), roles(authentication)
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

    private Long getCurrentUserId() {

        return currentUserService.getCurrentUserId();
    }
}
