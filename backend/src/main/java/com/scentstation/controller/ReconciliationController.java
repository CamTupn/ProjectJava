package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.dto.request.DispenseReconciliationRequest;
import com.scentstation.dto.request.OrderReconciliationRequest;
import com.scentstation.dto.response.AuditLogResponse;
import com.scentstation.service.*;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ReconciliationController {
    private static final String MANAGERS = "hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER')";
    private static final String READ_DISPENSE = "hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN')";
    private final ReconciliationQueryService queries;
    private final OrderReconciliationService orders;
    private final DispenseReconciliationService dispense;
    private final AuditLogService audit;

    public ReconciliationController(ReconciliationQueryService queries, OrderReconciliationService orders,
            DispenseReconciliationService dispense, AuditLogService audit) {
        this.queries = queries; this.orders = orders; this.dispense = dispense; this.audit = audit;
    }

    @GetMapping("/orders/{id}/reconciliation")
    @PreAuthorize(MANAGERS)
    public ApiResponse<ReconciliationQueryService.OrderContext> order(@PathVariable Long id) {
        return ApiResponse.success("Order reconciliation context", queries.order(id));
    }

    @PostMapping("/orders/{id}/reconcile")
    @PreAuthorize(MANAGERS)
    public ApiResponse<OrderReconciliationService.Result> reconcileOrder(@PathVariable Long id,
            @Valid @RequestBody OrderReconciliationRequest request) {
        return ApiResponse.success("Order reconciliation result", orders.reconcile(id, request));
    }

    @GetMapping("/dispense-commands/{id}/reconciliation")
    @PreAuthorize(READ_DISPENSE)
    public ApiResponse<ReconciliationQueryService.CommandContext> command(@PathVariable Long id) {
        return ApiResponse.success("Dispense reconciliation context", queries.command(id));
    }

    @PostMapping("/dispense-commands/{id}/reconcile")
    @PreAuthorize(MANAGERS)
    public ApiResponse<DispenseReconciliationService.Result> reconcileCommand(@PathVariable Long id,
            @Valid @RequestBody DispenseReconciliationRequest request) {
        return ApiResponse.success("Dispense reconciliation result", dispense.reconcile(id, request));
    }

    @GetMapping("/reconciliations")
    @PreAuthorize(READ_DISPENSE)
    public ApiResponse<Page<AuditLogResponse>> history(@RequestParam String type,
            @RequestParam(required = false) Long entityId, @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success("Reconciliation history", audit.getReconciliationHistory(type, entityId, page, size));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> invalidBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error("Invalid reconciliation request body", Map.of()));
    }
}
