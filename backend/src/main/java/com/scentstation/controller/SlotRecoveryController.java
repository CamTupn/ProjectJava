package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.service.SlotRecoveryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dispense-commands/{id}/slot-recovery")
@PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER')")
public class SlotRecoveryController {
    private final SlotRecoveryService service;
    public SlotRecoveryController(SlotRecoveryService service){this.service=service;}
    @GetMapping public ApiResponse<SlotRecoveryService.State> inspect(@PathVariable Long id){
        return ApiResponse.success("Slot recovery context",service.inspect(id));
    }
    @PostMapping public ApiResponse<SlotRecoveryService.State> recover(@PathVariable Long id,@RequestBody SlotRecoveryService.Request request){
        return ApiResponse.success("Slot recovery recorded",service.recover(id,request));
    }
}
