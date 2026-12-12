package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.dto.request.CreateOrderRequest;
import com.scentstation.dto.response.CreateOrderResponse;
import com.scentstation.dto.response.KioskProductResponse;
import com.scentstation.service.KioskCatalogService;
import com.scentstation.service.OrderService;

import jakarta.validation.Valid;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/kiosk")
public class KioskController {

    private final KioskCatalogService kioskCatalogService;
    private final OrderService orderService;

    public KioskController(
            KioskCatalogService kioskCatalogService,
            OrderService orderService) {

        this.kioskCatalogService = kioskCatalogService;
        this.orderService = orderService;
    }

    @GetMapping("/machines/{machineId}/products")
    public ResponseEntity<ApiResponse<List<KioskProductResponse>>>
            getAvailableProducts(@PathVariable Long machineId) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Kiosk catalog retrieved successfully",
                        kioskCatalogService.getAvailableProducts(machineId)
                )
        );
    }

    @GetMapping("/machines/{machineId}/catalog")
    public ApiResponse<List<KioskProductResponse>> getCatalog(@PathVariable Long machineId) {
        return ApiResponse.success("Kiosk catalog retrieved successfully", kioskCatalogService.getCatalog(machineId));
    }

    @PostMapping("/orders")
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Order created successfully",
                        orderService.createOrder(request)
                ));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<ApiResponse<CreateOrderResponse>> getKioskOrder(
            @PathVariable Long orderId,
            @RequestHeader(
                    value = "X-Order-Token",
                    required = false
            ) String orderToken) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Order retrieved successfully",
                        orderService.getKioskOrder(orderId, orderToken)
                )
        );
    }
}