package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.dto.request.TechnicalVerificationRequest;
import com.scentstation.dto.request.TechnicalVerificationDecisionRequest;
import com.scentstation.service.*;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dispense-commands/{id}/technical-verifications")
public class TechnicalVerificationController {
    private static final String MANAGERS = "hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER')";
    private static final String READ = "hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN')";
    private final TechnicalVerificationService submissions;
    private final TechnicalVerificationApprovalService approvals;
    private final TechnicalVerificationQueryService queries;

    public TechnicalVerificationController(TechnicalVerificationService submissions,
            TechnicalVerificationApprovalService approvals, TechnicalVerificationQueryService queries) {
        this.submissions = submissions; this.approvals = approvals; this.queries = queries;
    }

    @GetMapping
    @PreAuthorize(READ)
    public ApiResponse<Page<TechnicalVerificationQueryService.ReportView>> list(@PathVariable Long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success("Technical verification reports", queries.list(id, page, size));
    }

    @PostMapping
    @PreAuthorize("hasRole('TECHNICIAN')")
    public ApiResponse<TechnicalVerificationQueryService.SubmittedView> submit(@PathVariable Long id,
            @Valid @RequestBody TechnicalVerificationRequest request) {
        return ApiResponse.success("Technical verification submitted", queries.submitted(submissions.submit(id, request)));
    }

    @PostMapping("/{verificationId}/decision")
    @PreAuthorize(MANAGERS)
    public ApiResponse<TechnicalVerificationApprovalService.Result> decide(@PathVariable Long id,
            @PathVariable Long verificationId, @Valid @RequestBody TechnicalVerificationDecisionRequest request) {
        return ApiResponse.success("Technical verification decision", approvals.decide(id, verificationId, request));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> invalidBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error("Invalid verification request body", Map.of()));
    }
}
