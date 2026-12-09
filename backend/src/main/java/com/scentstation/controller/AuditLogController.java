package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.dto.request.AuditLogFilterRequest;
import com.scentstation.dto.response.AuditLogResponse;
import com.scentstation.service.AuditLogService;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
public class AuditLogController {

    private static final String AUDIT_READ_ROLES =
            "hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')";

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize(AUDIT_READ_ROLES)
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> getAuditLogs(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) Long actorUserId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) Long entityId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        AuditLogFilterRequest filter = new AuditLogFilterRequest(
                tenantId,
                actorUserId,
                action,
                entityType,
                entityId,
                from,
                to,
                page,
                size,
                sort
        );
        return ResponseEntity.ok(
                ApiResponse.success("Audit logs retrieved successfully", auditLogService.getAuditLogs(filter))
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize(AUDIT_READ_ROLES)
    public ResponseEntity<ApiResponse<AuditLogResponse>> getAuditLogById(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success("Audit log retrieved successfully", auditLogService.getAuditLogById(id))
        );
    }
}
