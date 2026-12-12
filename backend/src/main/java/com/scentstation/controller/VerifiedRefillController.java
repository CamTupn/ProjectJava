package com.scentstation.controller;

import com.scentstation.dto.request.VerifiedRefillRequest;
import com.scentstation.dto.response.RefillResponse;
import com.scentstation.service.VerifiedRefillService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory/refill-evidence")
@PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','INVENTORY_STAFF')")
public class VerifiedRefillController {
    private final VerifiedRefillService service;
    public VerifiedRefillController(VerifiedRefillService service) { this.service = service; }

    @GetMapping("/{slotId}")
    public VerifiedRefillService.Evidence evidence(@PathVariable Long slotId) {
        return service.getEvidence(slotId);
    }

    @GetMapping("/{slotId}/history")
    public List<VerifiedRefillService.HistoryEntry> history(@PathVariable Long slotId,
            @RequestParam(required=false) Integer limit) {
        return service.history(slotId, limit);
    }

    @PostMapping("/{slotId}/lock")
    public ResponseEntity<Void> lock(@PathVariable Long slotId) {
        service.lockForRefill(slotId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{slotId}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable Long slotId) {
        service.cancelRefill(slotId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    public ResponseEntity<RefillResponse> record(@Valid @RequestBody VerifiedRefillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.record(request));
    }
}
