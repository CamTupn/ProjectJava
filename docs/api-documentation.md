# Tài liệu REST API

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Quy ước

Base `/api/v1`. JWT Bearer cho quản trị; kiosk dùng `X-Order-Token` ở API đơn/payment cần token. Một số controller trả ApiResponse, một số trả DTO trực tiếp hoặc 204. Không giả định mọi endpoint cùng cấu trúc JSON.

## 2. Danh mục endpoint

Trích annotation từ controller tại snapshot. Role alias được ghi kèm; service có thể áp dụng điều kiện hẹp hơn (tenant, assigned user, trạng thái). Đây là inventory mã nguồn, không phải OpenAPI đã chạy.

### AlertController

Base: `/api/v1/alerts`.

- `GET /api/v1/alerts` — `""" hasAnyRole( 'PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN', 'INVENTORY_STAFF' ) """`

- `GET /api/v1/alerts/machine-options` — `"hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN','INVENTORY_STAFF')"`

- `POST /api/v1/alerts/{id}/acknowledge` — `""" hasAnyRole( 'OPERATIONS_MANAGER', 'TECHNICIAN', 'INVENTORY_STAFF' ) """`

- `POST /api/v1/alerts/{id}/resolve` — `""" hasAnyRole( 'OPERATIONS_MANAGER', 'TECHNICIAN', 'INVENTORY_STAFF' ) """`

- `POST /api/v1/alerts/{id}/dismiss` — `"hasRole('OPERATIONS_MANAGER')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/AlertController.java`.

### AuditLogController

Base: `/api/v1/audit-logs`.

- `AUDIT_READ_ROLES`: `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `GET /api/v1/audit-logs` — `AUDIT_READ_ROLES`

- `GET /api/v1/audit-logs/{id}` — `AUDIT_READ_ROLES`

Nguồn: `backend/src/main/java/com/scentstation/controller/AuditLogController.java`.

### AuthController

Base: `/api/v1/auth`.

- `POST /api/v1/auth/login` — xem guard cấp class/service.

- `GET /api/v1/auth/me` — xem guard cấp class/service.

- `POST /api/v1/auth/change-password` — xem guard cấp class/service.

Nguồn: `backend/src/main/java/com/scentstation/controller/AuthController.java`.

### AuthorizationTestController

Base: `/api/v1/test/authorization`.

- `GET /api/v1/test/authorization/brand-admin` — `"hasRole('BRAND_ADMIN')"`

- `GET /api/v1/test/authorization/technician` — `"hasRole('TECHNICIAN')"`

- `GET /api/v1/test/authorization/platform-admin` — `"hasRole('PLATFORM_SUPER_ADMIN')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/AuthorizationTestController.java`.

### DashboardController

Base: `/api/v1/dashboard`.

- `GET /api/v1/dashboard/overview` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN', 'INVENTORY_STAFF')"`

- `GET /api/v1/dashboard/machines` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')"`

- `GET /api/v1/dashboard/orders` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/dashboard/revenue` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `GET /api/v1/dashboard/dispense` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')"`

- `GET /api/v1/dashboard/inventory` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'INVENTORY_STAFF')"`

- `GET /api/v1/dashboard/alerts` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/dashboard/maintenance` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/DashboardController.java`.

### DispenseController

Base: `/api/v1/dispense-commands`.

- `GET /api/v1/dispense-commands` — xem guard cấp class/service.

- `GET /api/v1/dispense-commands/{id}` — xem guard cấp class/service.

- `GET /api/v1/dispense-commands/{id}/execution` — xem guard cấp class/service.

Nguồn: `backend/src/main/java/com/scentstation/controller/DispenseController.java`.

### HealthController

Base: `/api/v1`.

- `GET /api/v1/health` — xem guard cấp class/service.

Nguồn: `backend/src/main/java/com/scentstation/controller/HealthController.java`.

### InventoryController

Base: `/api/v1/inventory`.

- `GET /api/v1/inventory` — `INVENTORY_READ_ROLES`

- `GET /api/v1/inventory/slots/{slotId}` — `INVENTORY_READ_ROLES`

- `GET /api/v1/inventory/slots/{slotId}/transactions` — `INVENTORY_READ_ROLES`

Nguồn: `backend/src/main/java/com/scentstation/controller/InventoryController.java`.

### KioskController

Base: `/api/v1/kiosk`.

- `GET /api/v1/kiosk/machines/{machineId}/products` — xem guard cấp class/service.

- `GET /api/v1/kiosk/machines/{machineId}/catalog` — xem guard cấp class/service.

- `POST /api/v1/kiosk/orders` — xem guard cấp class/service.

- `GET /api/v1/kiosk/orders/{orderId}` — xem guard cấp class/service.

Nguồn: `backend/src/main/java/com/scentstation/controller/KioskController.java`.

### LocationController

Base: `/api/v1/locations`.

- `GET /api/v1/locations` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/locations/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `POST /api/v1/locations` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `PUT /api/v1/locations/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `DELETE /api/v1/locations/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/LocationController.java`.

### MachineController

Base: `/api/v1/machines`.

- `GET /api/v1/machines` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')"`

- `GET /api/v1/machines/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')"`

- `POST /api/v1/machines` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `PUT /api/v1/machines/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `DELETE /api/v1/machines/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `PATCH /api/v1/machines/{id}/status` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN')"`

- `PATCH /api/v1/machines/{id}/connection-status` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'TECHNICIAN')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/MachineController.java`.

### MachineSlotController

Base: `/api/v1`.

- `SLOT_READ_ROLES`: `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', " + "'OPERATIONS_MANAGER', 'TECHNICIAN', 'INVENTORY_STAFF')"`

- `SLOT_CONFIG_ROLES`: `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', " + "'OPERATIONS_MANAGER', 'INVENTORY_STAFF')"`

- `GET /api/v1/machines/{machineId}/slots` — `SLOT_READ_ROLES`

- `GET /api/v1/machine-slots/{id}` — `SLOT_READ_ROLES`

- `POST /api/v1/machines/{machineId}/slots` — `SLOT_CONFIG_ROLES`

- `PUT /api/v1/machine-slots/{id}` — `SLOT_CONFIG_ROLES`

- `PATCH /api/v1/machine-slots/{id}/status` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', " + "'OPERATIONS_MANAGER', 'TECHNICIAN')"`

- `DELETE /api/v1/machine-slots/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', " + "'OPERATIONS_MANAGER')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/MachineSlotController.java`.

### MaintenanceTicketController

Base: `/api/v1/maintenance-tickets`.

- `READ`: `"hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN')"`

- `MANAGE`: `"hasRole('OPERATIONS_MANAGER')"`

- `WORK`: `"hasRole('TECHNICIAN')"`

- `POST /api/v1/maintenance-tickets` — `MANAGE`

- `GET /api/v1/maintenance-tickets` — `READ`

- `GET /api/v1/maintenance-tickets/technicians` — `MANAGE`

- `GET /api/v1/maintenance-tickets/{id}` — `READ`

- `PATCH /api/v1/maintenance-tickets/{id}/assign` — `MANAGE`

- `PATCH /api/v1/maintenance-tickets/{id}/start` — `WORK`

- `POST /api/v1/maintenance-tickets/{id}/logs` — `WORK`

- `PATCH /api/v1/maintenance-tickets/{id}/resolve` — `WORK`

- `PATCH /api/v1/maintenance-tickets/{id}/close` — `MANAGE`

- `PATCH /api/v1/maintenance-tickets/{id}/cancel` — `MANAGE`

- `GET /api/v1/maintenance-tickets/{id}/logs` — `READ`

Nguồn: `backend/src/main/java/com/scentstation/controller/MaintenanceTicketController.java`.

### MockPaymentController

Base: `/api/v1/payments`.

- `POST /api/v1/payments/mock/callback` — xem guard cấp class/service.

Nguồn: `backend/src/main/java/com/scentstation/controller/MockPaymentController.java`.

### MonitoringController

Base: `/api/v1/monitoring`.

- `GET /api/v1/monitoring/overview` — xem guard cấp class/service.

- `GET /api/v1/monitoring/machines/{machineId}` — xem guard cấp class/service.

- `GET /api/v1/monitoring/machines/{machineId}/sensor-readings` — xem guard cấp class/service.

- `GET /api/v1/monitoring/machines/{machineId}/device-events` — xem guard cấp class/service.

Nguồn: `backend/src/main/java/com/scentstation/controller/MonitoringController.java`.

### OrderController

Base: `/api/v1/orders`.

- `ORDER_READ_ROLES`: `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/orders` — `ORDER_READ_ROLES`

- `GET /api/v1/orders/{id}` — `ORDER_READ_ROLES`

Nguồn: `backend/src/main/java/com/scentstation/controller/OrderController.java`.

### PaymentController

Base: `/api/v1`.

- `POST /api/v1/kiosk/orders/{orderId}/payments` — xem guard cấp class/service.

- `GET /api/v1/kiosk/machines/{machineId}/demo-payment` — xem guard cấp class/service.

- `POST /api/v1/kiosk/orders/{orderId}/demo-payment` — xem guard cấp class/service.

- `GET /api/v1/kiosk/orders/{orderId}/payments` — xem guard cấp class/service.

- `GET /api/v1/payments` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/payments/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/PaymentController.java`.

### ProductController

Base: `/api/v1/products`.

- `GET /api/v1/products` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/products/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `POST /api/v1/products` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `PUT /api/v1/products/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `DELETE /api/v1/products/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/ProductController.java`.

### ReconciliationController

Base: `/api/v1`.

- `MANAGERS`: `"hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER')"`

- `READ_DISPENSE`: `"hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN')"`

- `GET /api/v1/orders/{id}/reconciliation` — `MANAGERS`

- `POST /api/v1/orders/{id}/reconcile` — `MANAGERS`

- `GET /api/v1/dispense-commands/{id}/reconciliation` — `READ_DISPENSE`

- `POST /api/v1/dispense-commands/{id}/reconcile` — `MANAGERS`

- `GET /api/v1/reconciliations` — `READ_DISPENSE`

Nguồn: `backend/src/main/java/com/scentstation/controller/ReconciliationController.java`.

### RefillController

Base: `/api/v1/inventory/refills`.

- `REFILL_ROLES`: `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', " + "'OPERATIONS_MANAGER', 'INVENTORY_STAFF')"`

- `POST /api/v1/inventory/refills` — `REFILL_ROLES`

- `GET /api/v1/inventory/refills` — `InventoryController.INVENTORY_READ_ROLES`

- `GET /api/v1/inventory/refills/{id}` — `InventoryController.INVENTORY_READ_ROLES`

Nguồn: `backend/src/main/java/com/scentstation/controller/RefillController.java`.

### ReportController

Base: `/api/v1/reports`.

- `GET /api/v1/reports/revenue` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `GET /api/v1/reports/orders` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/reports/dispense` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/reports/machines` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')"`

- `GET /api/v1/reports/tenants` — `"hasRole('PLATFORM_SUPER_ADMIN')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/ReportController.java`.

### SlotRecoveryController

Base: `/api/v1/dispense-commands/{id}/slot-recovery`.

- `GET /api/v1/dispense-commands/{id}/slot-recovery` — xem guard cấp class/service.

- `POST /api/v1/dispense-commands/{id}/slot-recovery` — xem guard cấp class/service.

Nguồn: `backend/src/main/java/com/scentstation/controller/SlotRecoveryController.java`.

### TechnicalVerificationController

Base: `/api/v1/dispense-commands/{id}/technical-verifications`.

- `MANAGERS`: `"hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER')"`

- `READ`: `"hasAnyRole('PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN')"`

- `GET /api/v1/dispense-commands/{id}/technical-verifications` — `READ`

- `POST /api/v1/dispense-commands/{id}/technical-verifications` — `"hasRole('TECHNICIAN')"`

- `POST /api/v1/dispense-commands/{id}/technical-verifications/{verificationId}/decision` — `MANAGERS`

Nguồn: `backend/src/main/java/com/scentstation/controller/TechnicalVerificationController.java`.

### TenantController

Base: `/api/v1/tenants`.

- `GET /api/v1/tenants` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `GET /api/v1/tenants/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `PUT /api/v1/tenants/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `POST /api/v1/tenants` — `"hasRole('PLATFORM_SUPER_ADMIN')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/TenantController.java`.

### UserController

Base: `/api/v1/users`.

- `GET /api/v1/users` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `GET /api/v1/users/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `PUT /api/v1/users/{id}` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `PATCH /api/v1/users/{id}/status` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `POST /api/v1/users` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

- `POST /api/v1/users/{id}/reset-password` — `"hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/UserController.java`.

### VerificationRequestController

Base: `/api/v1/dispense-commands/{id}/technical-verifications/request`.

- `POST /api/v1/dispense-commands/{id}/technical-verifications/request` — `"hasAnyRole('BRAND_ADMIN','OPERATIONS_MANAGER')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/VerificationRequestController.java`.

### VerifiedRefillController

Base: `/api/v1/inventory/refill-evidence`.

- `GET /api/v1/inventory/refill-evidence/{slotId}` — xem guard cấp class/service.

- `GET /api/v1/inventory/refill-evidence/{slotId}/history` — xem guard cấp class/service.

- `POST /api/v1/inventory/refill-evidence/{slotId}/lock` — xem guard cấp class/service.

- `POST /api/v1/inventory/refill-evidence/{slotId}/cancel` — xem guard cấp class/service.

- `POST /api/v1/inventory/refill-evidence` — xem guard cấp class/service.

Nguồn: `backend/src/main/java/com/scentstation/controller/VerifiedRefillController.java`.

### WorkInboxController

Base: `/api/v1/work-inbox`.

- `GET /api/v1/work-inbox` — `"hasAnyRole('BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN','INVENTORY_STAFF')"`

Nguồn: `backend/src/main/java/com/scentstation/controller/WorkInboxController.java`.

## 3. Ví dụ kiểm tra an toàn

```powershell
curl.exe -i http://localhost:8080/api/v1/health
curl.exe -i http://localhost:8080/api/v1/kiosk/machines/1/catalog
```

Catalog trả lỗi khi máy không khả dụng; không dùng endpoint test authorization làm tính năng production. Payload chính xác xem DTO trong `dto/request` và client trong `frontend/src/services`.

## 4. Hợp đồng request trọng tâm (Java DTO)

Các annotation validation và enum dưới đây lấy trực tiếp từ source; service còn kiểm tra quyền, tenant, trạng thái và bằng chứng.

### CreateOrderRequest

```java
package com.scentstation.dto.request;

import jakarta.validation.constraints.NotNull;

public class CreateOrderRequest {

    @NotNull(message = "machineId is required")
    private Long machineId;

    @NotNull(message = "slotId is required")
    private Long slotId;

    @NotNull(message = "productId is required")
    private Long productId;

    public CreateOrderRequest() {
    }

    public CreateOrderRequest(Long machineId, Long slotId, Long productId) {
        this.machineId = machineId;
        this.slotId = slotId;
        this.productId = productId;
    }

    public Long getMachineId() {
        return machineId;
    }

    public void setMachineId(Long machineId) {
        this.machineId = machineId;
    }

    public Long getSlotId() {
        return slotId;
    }

    public void setSlotId(Long slotId) {
        this.slotId = slotId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }
}
```

### VerifiedRefillRequest

```java
package com.scentstation.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Records physical refill only after an authenticated device reading matches the new total. */
public record VerifiedRefillRequest(
        @NotNull @Positive Long slotId,
        @NotNull @Positive Long expectedProductId,
        @NotNull @DecimalMin("0.00") @Digits(integer=6, fraction=2) BigDecimal expectedCurrentVolumeMl,
        @NotNull @DecimalMin(value="0.00", inclusive=false) @Digits(integer=6, fraction=2) BigDecimal volumeMl,
        @Size(max=700) String notes,
        @NotNull @AssertTrue Boolean physicallyRefilled
) {}
```

### TechnicalVerificationRequest

```java
package com.scentstation.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** A technician's report, not authorization to change a command. */
public record TechnicalVerificationRequest(
        @NotNull @Positive Long maintenanceLogId,
        @NotNull Outcome outcome,
        @DecimalMin("0.00") @Digits(integer = 6, fraction = 2) BigDecimal actualVolumeMl) {
    public enum Outcome { SUCCESS, FAILED, PARTIAL, UNKNOWN }
}
```

### TechnicalVerificationDecisionRequest

```java
package com.scentstation.dto.request;

import jakarta.validation.constraints.NotNull;

/** The outcome and volume are read from the stored report, never from this request. */
public record TechnicalVerificationDecisionRequest(@NotNull Decision decision, RejectionReason rejectionReason) {
    public enum Decision { APPROVE, REJECT }
    public enum RejectionReason { INSUFFICIENT_EVIDENCE, CONFLICTING_EVIDENCE, INCORRECT_REPORT, FURTHER_INVESTIGATION_REQUIRED }
}
```

### DispenseReconciliationRequest

```java
package com.scentstation.dto.request;

import com.scentstation.entity.ReconciliationEvidenceType;
import com.scentstation.entity.ReconciliationReason;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Input contract only. REC-03 must verify the evidence, scope and state under lock. */
public record DispenseReconciliationRequest(
        @NotNull Outcome outcome,
        @NotNull @DecimalMin("0.000") @Digits(integer = 9, fraction = 3) BigDecimal actualVolumeMl,
        @NotNull ReconciliationReason reasonCode,
        @NotNull ReconciliationEvidenceType evidenceType,
        @NotNull @Positive Long evidenceId
) {
    public enum Outcome { SUCCESS, FAILED }
}
```

### OrderReconciliationRequest

```java
package com.scentstation.dto.request;

import com.scentstation.entity.ReconciliationEvidenceType;
import com.scentstation.entity.ReconciliationReason;
import jakarta.validation.constraints.*;

/** Evidence for a review; the service must derive the order status, never trust a client status. */
public record OrderReconciliationRequest(
        @NotNull ReconciliationReason reasonCode,
        @NotNull ReconciliationEvidenceType evidenceType,
        @NotNull @Positive Long evidenceId
) {}
```


## Phụ lục — DTO theo source

Các khai báo dưới đây là trích xuất tĩnh, giữ tên field và annotation để đối chiếu client; không phải mẫu payload bắt buộc cho mọi endpoint.

### AssignMaintenanceRequest

[`AssignMaintenanceRequest`](../backend/src/main/java/com/scentstation/dto/request/AssignMaintenanceRequest.java)

```java


public record AssignMaintenanceRequest(@NotNull @Positive Long technicianId) {}
```

### AuditLogFilterRequest

[`AuditLogFilterRequest`](../backend/src/main/java/com/scentstation/dto/request/AuditLogFilterRequest.java)

```java


public record AuditLogFilterRequest(
        Long tenantId,
        Long actorUserId,
        String action,
        String entityType,
        Long entityId,
        LocalDateTime from,
        LocalDateTime to,
        Integer page,
        Integer size,
        String sort
) {
}
```

### CancelMaintenanceRequest

[`CancelMaintenanceRequest`](../backend/src/main/java/com/scentstation/dto/request/CancelMaintenanceRequest.java)

```java


public record CancelMaintenanceRequest(@NotBlank @Size(max=4000) String reason) {}
```

### ChangePasswordRequest

[`ChangePasswordRequest`](../backend/src/main/java/com/scentstation/dto/request/ChangePasswordRequest.java)

```java


public record ChangePasswordRequest(

    @NotBlank(message = "Current password is required")
    String currentPassword,

    @NotBlank(message = "New password is required")
    @Size(
        min = 8,
        max = 72,
        message = "New password must be between 8 and 72 characters"
    )
    String newPassword

) {
}
```

### CloseMaintenanceRequest

[`CloseMaintenanceRequest`](../backend/src/main/java/com/scentstation/dto/request/CloseMaintenanceRequest.java)

```java


public record CloseMaintenanceRequest(@Size(max=4000) String note) {}
```

### CreateLocationRequest

[`CreateLocationRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateLocationRequest.java)

```java


public record CreateLocationRequest(
    Long tenantId,
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Size(max = 255) String address,
    String description,
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "status must be ACTIVE or INACTIVE") String status
) {}
```

### CreateMachineRequest

[`CreateMachineRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateMachineRequest.java)

```java


public record CreateMachineRequest(
        Long tenantId,

        @NotBlank(message = "Machine code is required")
        @Size(max = 100, message = "Machine code must not exceed 100 characters")
        String machineCode,

        @NotBlank(message = "Serial number is required")
        @Size(max = 100, message = "Serial number must not exceed 100 characters")
        String serialNumber,

        @NotBlank(message = "Device identity is required")
        @Size(max = 150, message = "Device identity must not exceed 150 characters")
        String deviceIdentity,

        Long locationId,

        @Size(max = 100, message = "Firmware version must not exceed 100 characters")
        String firmwareVersion,

        @Pattern(
                regexp = "ONLINE|OFFLINE",
                message = "Connection status must be ONLINE or OFFLINE"
        )
        String connectionStatus,

        @Pattern(
                regexp = "ACTIVE|MAINTENANCE|DISABLED|ERROR",
                message = "Operational status must be ACTIVE, MAINTENANCE, DISABLED, or ERROR"
        )
        String operationalStatus
) {}
```

### CreateMachineSlotRequest

[`CreateMachineSlotRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateMachineSlotRequest.java)

```java


public class CreateMachineSlotRequest {

    @NotNull
    @Positive
    private Integer slotNumber;

    private Long productId;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 6, fraction = 2)
    private BigDecimal capacityMl;

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 6, fraction = 2)
    private BigDecimal currentVolumeMl;

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 6, fraction = 2)
    private BigDecimal lowStockThresholdMl;

    public Integer getSlotNumber() {
        return slotNumber;
    }

    public void setSlotNumber(Integer slotNumber) {
        this.slotNumber = slotNumber;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public BigDecimal getCapacityMl() {
        return capacityMl;
    }

    public void setCapacityMl(BigDecimal capacityMl) {
        this.capacityMl = capacityMl;
    }

    public BigDecimal getCurrentVolumeMl() {
        return currentVolumeMl;
    }

    public void setCurrentVolumeMl(BigDecimal currentVolumeMl) {
        this.currentVolumeMl = currentVolumeMl;
    }

    public BigDecimal getLowStockThresholdMl() {
        return lowStockThresholdMl;
    }

    public void setLowStockThresholdMl(BigDecimal lowStockThresholdMl) {
        this.lowStockThresholdMl = lowStockThresholdMl;
    }
}
```

### CreateMaintenanceTicketRequest

[`CreateMaintenanceTicketRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateMaintenanceTicketRequest.java)

```java


public record CreateMaintenanceTicketRequest(@NotNull @Positive Long machineId, @Positive Long alertId, @NotBlank @Size(max=200) String title, @NotBlank @Size(max=4000) String description, @Pattern(regexp="LOW|MEDIUM|HIGH|CRITICAL") String priority) {}
```

### CreateOrderRequest

[`CreateOrderRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateOrderRequest.java)

```java


public class CreateOrderRequest {

    @NotNull(message = "machineId is required")
    private Long machineId;

    @NotNull(message = "slotId is required")
    private Long slotId;

    @NotNull(message = "productId is required")
    private Long productId;

    public CreateOrderRequest() {
    }

    public CreateOrderRequest(Long machineId, Long slotId, Long productId) {
        this.machineId = machineId;
        this.slotId = slotId;
        this.productId = productId;
    }

    public Long getMachineId() {
        return machineId;
    }

    public void setMachineId(Long machineId) {
        this.machineId = machineId;
    }

    public Long getSlotId() {
        return slotId;
    }

    public void setSlotId(Long slotId) {
        this.slotId = slotId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }
}
```

### CreateProductRequest

[`CreateProductRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateProductRequest.java)

```java


public record CreateProductRequest(
    Long tenantId,
    @NotBlank @Size(max = 100) String sku,
    @NotBlank @Size(max = 200) String name,
    String description,
    String fragranceNotes,
    @Size(max = 500) String imageUrl,
    @NotNull @DecimalMin(value = "0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
    @NotNull @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 6, fraction = 2) BigDecimal volumePerSprayMl,
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "status must be ACTIVE or INACTIVE") String status
) {}
```

### CreateRefillRequest

[`CreateRefillRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateRefillRequest.java)

```java


/**
 * Deliberately has no tenantId or productId: the tenant is derived from the
 * slot's machine and the product is the one assigned to the slot.
 */
public class CreateRefillRequest {

    @NotNull
    private Long slotId;

    @NotNull
    @DecimalMin(value = "0.00", inclusive = false)
    @Digits(integer = 6, fraction = 2)
    private BigDecimal volumeMl;

    @Size(max = 1000)
    private String notes;

    public Long getSlotId() {
        return slotId;
    }

    public void setSlotId(Long slotId) {
        this.slotId = slotId;
    }

    public BigDecimal getVolumeMl() {
        return volumeMl;
    }

    public void setVolumeMl(BigDecimal volumeMl) {
        this.volumeMl = volumeMl;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
```

### CreateTenantRequest

[`CreateTenantRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateTenantRequest.java)

```java


public class CreateTenantRequest {

    @NotBlank(message = "Tenant name is required")
    @Size(max = 150)
    private String name;

    @NotBlank(message = "Tenant code is required")
    @Size(max = 50)
    @Pattern(
        regexp = "^[a-zA-Z0-9_-]+$",
        message = "Tenant code contains invalid characters"
    )
    private String code;

    public CreateTenantRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
```

### CreateUserRequest

[`CreateUserRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateUserRequest.java)

```java


public class CreateUserRequest {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 100)
    @Pattern(
        regexp = "^[a-zA-Z0-9_.-]+$",
        message = "Username contains invalid characters"
    )
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 255)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72)
    private String password;

    @NotBlank(message = "Full name is required")
    @Size(max = 150)
    private String fullName;

    private Long tenantId;

    @NotBlank(message = "Role code is required")
    @Size(max = 50)
    private String roleCode;

    public CreateUserRequest() {
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }
}
```

### DispenseReconciliationRequest

[`DispenseReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/DispenseReconciliationRequest.java)

```java


/** Input contract only. REC-03 must verify the evidence, scope and state under lock. */
public record DispenseReconciliationRequest(
        @NotNull Outcome outcome,
        @NotNull @DecimalMin("0.000") @Digits(integer = 9, fraction = 3) BigDecimal actualVolumeMl,
        @NotNull ReconciliationReason reasonCode,
        @NotNull ReconciliationEvidenceType evidenceType,
        @NotNull @Positive Long evidenceId
) {
    public enum Outcome { SUCCESS, FAILED }
}
```

### LoginRequest

[`LoginRequest`](../backend/src/main/java/com/scentstation/dto/request/LoginRequest.java)

```java


public class LoginRequest {
    @NotBlank(message = "Username or email is required")
    private String usernameOrEmail;

    @NotBlank(message = "Password is required")
    private String password;

    public LoginRequest() {}

    public String getUsernameOrEmail() {
        return usernameOrEmail;
    }
    public void setUsernameOrEmail(String usernameOrEmail) {
        this.usernameOrEmail = usernameOrEmail;
    }

    public String getPassword() {
        return password;
    }
    public void setPassword(String password){
        this.password = password;
    }
}
```

### MaintenanceLogRequest

[`MaintenanceLogRequest`](../backend/src/main/java/com/scentstation/dto/request/MaintenanceLogRequest.java)

```java


public record MaintenanceLogRequest(@NotBlank @Size(max=4000) String description) {}
```

### MockPaymentCallbackRequest

[`MockPaymentCallbackRequest`](../backend/src/main/java/com/scentstation/dto/request/MockPaymentCallbackRequest.java)

```java


public record MockPaymentCallbackRequest(String providerReference, Long orderId,
                                         BigDecimal amount, String currency,
                                         String status, String gatewayTransactionId,
                                         LocalDateTime paidAt, String signature) { }
```

### OrderReconciliationRequest

[`OrderReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/OrderReconciliationRequest.java)

```java


/** Evidence for a review; the service must derive the order status, never trust a client status. */
public record OrderReconciliationRequest(
        @NotNull ReconciliationReason reasonCode,
        @NotNull ReconciliationEvidenceType evidenceType,
        @NotNull @Positive Long evidenceId
) {}
```

### ReportGroupBy

[`ReportGroupBy`](../backend/src/main/java/com/scentstation/dto/request/ReportGroupBy.java)

```java

public enum ReportGroupBy {
    DAY,
    MONTH
}
```

### ResetPasswordRequest

[`ResetPasswordRequest`](../backend/src/main/java/com/scentstation/dto/request/ResetPasswordRequest.java)

```java


public record ResetPasswordRequest(

    @NotBlank(message = "Temporary password is required")
    @Size(
        min = 8,
        max = 72,
        message = "Temporary password must be between 8 and 72 characters"
    )
    String temporaryPassword

) {
}
```

### ResolveMaintenanceRequest

[`ResolveMaintenanceRequest`](../backend/src/main/java/com/scentstation/dto/request/ResolveMaintenanceRequest.java)

```java


public record ResolveMaintenanceRequest(@NotBlank @Size(max=4000) String description, @NotBlank @Size(max=4000) String result) {}
```

### TechnicalVerificationDecisionRequest

[`TechnicalVerificationDecisionRequest`](../backend/src/main/java/com/scentstation/dto/request/TechnicalVerificationDecisionRequest.java)

```java


/** The outcome and volume are read from the stored report, never from this request. */
public record TechnicalVerificationDecisionRequest(@NotNull Decision decision, RejectionReason rejectionReason) {
    public enum Decision { APPROVE, REJECT }
    public enum RejectionReason { INSUFFICIENT_EVIDENCE, CONFLICTING_EVIDENCE, INCORRECT_REPORT, FURTHER_INVESTIGATION_REQUIRED }
}
```

### TechnicalVerificationRequest

[`TechnicalVerificationRequest`](../backend/src/main/java/com/scentstation/dto/request/TechnicalVerificationRequest.java)

```java


/** A technician's report, not authorization to change a command. */
public record TechnicalVerificationRequest(
        @NotNull @Positive Long maintenanceLogId,
        @NotNull Outcome outcome,
        @DecimalMin("0.00") @Digits(integer = 6, fraction = 2) BigDecimal actualVolumeMl) {
    public enum Outcome { SUCCESS, FAILED, PARTIAL, UNKNOWN }
}
```

### UpdateLocationRequest

[`UpdateLocationRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateLocationRequest.java)

```java


public record UpdateLocationRequest(
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Size(max = 255) String address,
    String description
) {}
```

### UpdateMachineRequest

[`UpdateMachineRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateMachineRequest.java)

```java


public record UpdateMachineRequest(
        @Size(max = 100, message = "Machine code must not exceed 100 characters")
        String machineCode,

        @Size(max = 100, message = "Serial number must not exceed 100 characters")
        String serialNumber,

        @Size(max = 150, message = "Device identity must not exceed 150 characters")
        String deviceIdentity,

        Long locationId,

        @Size(max = 100, message = "Firmware version must not exceed 100 characters")
        String firmwareVersion
) {}
```

### UpdateMachineSlotRequest

[`UpdateMachineSlotRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateMachineSlotRequest.java)

```java


public class UpdateMachineSlotRequest {

    @NotNull
    @Positive
    private Integer slotNumber;

    private Long productId;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 6, fraction = 2)
    private BigDecimal capacityMl;

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 6, fraction = 2)
    private BigDecimal lowStockThresholdMl;

    public Integer getSlotNumber() {
        return slotNumber;
    }

    public void setSlotNumber(Integer slotNumber) {
        this.slotNumber = slotNumber;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public BigDecimal getCapacityMl() {
        return capacityMl;
    }

    public void setCapacityMl(BigDecimal capacityMl) {
        this.capacityMl = capacityMl;
    }

    public BigDecimal getLowStockThresholdMl() {
        return lowStockThresholdMl;
    }

    public void setLowStockThresholdMl(BigDecimal lowStockThresholdMl) {
        this.lowStockThresholdMl = lowStockThresholdMl;
    }
}
```

### UpdateMachineSlotStatusRequest

[`UpdateMachineSlotStatusRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateMachineSlotStatusRequest.java)

```java


public class UpdateMachineSlotStatusRequest {

    @NotBlank
    @Pattern(
            regexp = "AVAILABLE|LOW_STOCK|EMPTY|ERROR",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Status must be AVAILABLE, LOW_STOCK, EMPTY or ERROR"
    )
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
```

### UpdateProductRequest

[`UpdateProductRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateProductRequest.java)

```java


public record UpdateProductRequest(
    @NotBlank @Size(max = 200) String name,
    String description,
    String fragranceNotes,
    @Size(max = 500) String imageUrl,
    @NotNull @DecimalMin(value = "0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
    @NotNull @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 6, fraction = 2) BigDecimal volumePerSprayMl
) {}
```

### UpdateTenantRequest

[`UpdateTenantRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateTenantRequest.java)

```java


public class UpdateTenantRequest {

    @NotBlank(message = "Tenant name is required")
    @Size(max = 150, message = "Tenant name must not exceed 150 characters")
    private String name;

    @NotBlank(message = "Tenant code is required")
    @Size(max = 50, message = "Tenant code must not exceed 50 characters")
    private String code;

    public UpdateTenantRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
```

### UpdateUserRequest

[`UpdateUserRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateUserRequest.java)

```java


public class UpdateUserRequest {

    @NotBlank(message = "Full name is required")
    @Size(max = 150, message = "Full name must not exceed 150 characters")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    public UpdateUserRequest() {}

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
```

### VerifiedRefillRequest

[`VerifiedRefillRequest`](../backend/src/main/java/com/scentstation/dto/request/VerifiedRefillRequest.java)

```java


/** Records physical refill only after an authenticated device reading matches the new total. */
public record VerifiedRefillRequest(
        @NotNull @Positive Long slotId,
        @NotNull @Positive Long expectedProductId,
        @NotNull @DecimalMin("0.00") @Digits(integer=6, fraction=2) BigDecimal expectedCurrentVolumeMl,
        @NotNull @DecimalMin(value="0.00", inclusive=false) @Digits(integer=6, fraction=2) BigDecimal volumeMl,
        @Size(max=700) String notes,
        @NotNull @AssertTrue Boolean physicallyRefilled
) {}
```

### AlertDashboardResponse

[`AlertDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/AlertDashboardResponse.java)

```java


public record AlertDashboardResponse(
        long total,
        long open,
        long acknowledged,
        long resolved,
        long dismissed,
        Map<String, Long> bySeverity,
        Map<String, Long> byType
) {
}
```

### AlertMachineOption

[`AlertMachineOption`](../backend/src/main/java/com/scentstation/dto/response/AlertMachineOption.java)

```java

public record AlertMachineOption(Long machineId, String machineCode, Long locationId, String locationName) {}
```

### AlertResponse

[`AlertResponse`](../backend/src/main/java/com/scentstation/dto/response/AlertResponse.java)

```java


@Data
@Builder
public class AlertResponse {
    private Long id;
    private Long tenantId;
    private Long machineId;
    private String machineCode;
    private Long slotId;
    private Integer slotNumber;
    private Long deviceEventId;
    private Long assignedToUserId;
    private AlertType type;
    private String severity;
    private String title;
    private String message;
    private AlertStatus status;
    private LocalDateTime triggeredAt;
    private LocalDateTime acknowledgedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

### AuditLogResponse

[`AuditLogResponse`](../backend/src/main/java/com/scentstation/dto/response/AuditLogResponse.java)

```java


public record AuditLogResponse(
        Long id,
        Long tenantId,
        Long actorUserId,
        String action,
        String entityType,
        Long entityId,
        Map<String, Object> oldValues,
        Map<String, Object> newValues,
        LocalDateTime createdAt
) {
}
```

### AuthResponse

[`AuthResponse`](../backend/src/main/java/com/scentstation/dto/response/AuthResponse.java)

```java


public class AuthResponse {

    private Long userId;
    private String username;
    private String email;
    private String fullName;
    private Long tenantId;
    private String tenantCode;
    private String tenantName;
    private Set<String> roles;
    private String accessToken;
    private boolean mustChangePassword;

    public AuthResponse() {
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getTenantCode() {
        return tenantCode;
    }

    public void setTenantCode(String tenantCode) {
        this.tenantCode = tenantCode;
    }

    public String getTenantName() {
        return tenantName;
    }

    public void setTenantName(String tenantName) {
        this.tenantName = tenantName;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public void setRoles(Set<String> roles) {
        this.roles = roles;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }
}
```

### CreateOrderResponse

[`CreateOrderResponse`](../backend/src/main/java/com/scentstation/dto/response/CreateOrderResponse.java)

```java


public record CreateOrderResponse(
        Long id,
        Long machineId,
        Long slotId,
        Long productId,
        String productName,
        BigDecimal unitPrice,
        String currency,
        String status,
        LocalDateTime expiresAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String accessToken
) {
}
```

### DashboardOverviewResponse

[`DashboardOverviewResponse`](../backend/src/main/java/com/scentstation/dto/response/DashboardOverviewResponse.java)

```java


public record DashboardOverviewResponse(
        LocalDate from,
        LocalDate to,
        String timezone,
        MachineDashboardResponse machines,
        OrderDashboardResponse orders,
        RevenueDashboardResponse revenue,
        DispenseDashboardResponse dispense,
        InventoryDashboardResponse inventory,
        AlertDashboardResponse alerts,
        MaintenanceDashboardResponse maintenance
) {
}
```

### DeviceEventResponse

[`DeviceEventResponse`](../backend/src/main/java/com/scentstation/dto/response/DeviceEventResponse.java)

```java


@Data
@Builder
public class DeviceEventResponse {
    private Long id;
    private Long machineId;
    private String eventType;
    private String eventCode;
    private String severity;
    private String message;
    private String payload;
    private LocalDateTime occurredAt;
    private LocalDateTime receivedAt;
}
```

### DispenseCommandResponse

[`DispenseCommandResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseCommandResponse.java)

```java



public record DispenseCommandResponse(Long id, String commandToken, Long orderId,
                                      Long machineId, Long slotId, String commandType,
                                      BigDecimal volumeMl, String status,
                                      LocalDateTime createdAt, LocalDateTime sentAt,
                                      LocalDateTime completedAt, Integer slotNumber,
                                      String productName, LocalDateTime acknowledgedAt) {
    public static DispenseCommandResponse from(DispenseCommand c) {
        return from(c, null);
    }

    public static DispenseCommandResponse from(DispenseCommand c, LocalDateTime acknowledgedAt) {
        return new DispenseCommandResponse(c.getId(), c.getCommandToken(),
                c.getOrder() == null ? null : c.getOrder().getId(), c.getMachine().getId(),
                c.getSlot().getId(), c.getCommandType().name(), c.getVolumeMl(),
                c.getStatus().name(), c.getCreatedAt(), c.getSentAt(), c.getCompletedAt(), c.getSlot().getSlotNumber(),
                c.getOrder() == null ? null : c.getOrder().getProductNameSnapshot(), acknowledgedAt);
    }
}
```

### DispenseDashboardResponse

[`DispenseDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseDashboardResponse.java)

```java


public record DispenseDashboardResponse(
        LocalDate from,
        LocalDate to,
        String timezone,
        String filterTimestamp,
        String successRateUnit,
        long total,
        long success,
        long failed,
        long uncertain,
        long processing,
        long cancelled,
        BigDecimal successRate,
        Map<String, DispenseTypeSummary> byCommandType
) {
}
```

### DispenseExecutionResponse

[`DispenseExecutionResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseExecutionResponse.java)

```java



public record DispenseExecutionResponse(Long id, Long commandId, String executionStatus,
                                        String errorCode, LocalDateTime recordedAt, BigDecimal volumeDispensedMl) {
    public static DispenseExecutionResponse from(DispenseExecution e) {
        return new DispenseExecutionResponse(e.getId(), e.getCommand().getId(),
                e.getExecutionStatus().name(), e.getErrorCode(), e.getRecordedAt(), actualVolume(e.getHardwareTelemetry()));
    }
    private static BigDecimal actualVolume(String telemetry) {
        if (telemetry == null) return null;
        try {
            var volume = new ObjectMapper().readTree(telemetry).path("volumeDispensedMl");
            return volume.isNumber() && volume.decimalValue().signum() >= 0 ? volume.decimalValue() : null;
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            return null;
        }
    }
}
```

### DispenseReportResponse

[`DispenseReportResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseReportResponse.java)

```java



public record DispenseReportResponse(
        LocalDate from,
        LocalDate to,
        ReportGroupBy groupBy,
        String timezone,
        String filterTimestamp,
        String successRateUnit,
        long total,
        long success,
        long failed,
        long uncertain,
        long processing,
        long cancelled,
        BigDecimal successRate,
        List<DispenseBucketItem> items,
        Map<String, DispenseTypeSummary> byCommandType
) {
    public record DispenseBucketItem(
            String date,
            long total,
            long success,
            long failed,
            long uncertain,
            long processing,
            long cancelled,
            BigDecimal successRate,
        Map<String, DispenseTypeSummary> byCommandType
    ) {
    }
}
```

### DispenseTypeSummary

[`DispenseTypeSummary`](../backend/src/main/java/com/scentstation/dto/response/DispenseTypeSummary.java)

```java


/** Breakdown of commands by type; rates exclude unresolved and cancelled commands. */
public record DispenseTypeSummary(long total, long success, long failed, long uncertain,
                                  long processing, long cancelled, BigDecimal successRate) {
    public static final class Counter {
        private final Map<String, long[]> counts = new LinkedHashMap<>();

        public Counter() {
            counts.put("CUSTOMER_ORDER", new long[6]);
            counts.put("DIAGNOSTIC", new long[6]);
        }

        public void add(String type, String status, long count) {
            long[] c = counts.computeIfAbsent(type, key -> new long[6]);
            c[0] += count;
            switch (status) {
                case "SUCCESS" -> c[1] += count;
                case "FAILED" -> c[2] += count;
                case "UNCERTAIN" -> c[3] += count;
                case "PENDING", "SENT", "ACKNOWLEDGED" -> c[4] += count;
                case "CANCELLED" -> c[5] += count;
                default -> { }
            }
        }

        public Map<String, DispenseTypeSummary> snapshot() {
            Map<String, DispenseTypeSummary> result = new LinkedHashMap<>();
            counts.forEach((type, c) -> {
                BigDecimal rate = c[1] + c[2] == 0 ? BigDecimal.ZERO.setScale(2)
                        : BigDecimal.valueOf(c[1]).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(c[1] + c[2]), 2, RoundingMode.HALF_UP);
                result.put(type, new DispenseTypeSummary(c[0], c[1], c[2], c[3], c[4], c[5], rate));
            });
            return result;
        }
    }
}
```

### InventoryDashboardResponse

[`InventoryDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryDashboardResponse.java)

```java


public record InventoryDashboardResponse(
        long totalSlots,
        long healthySlots,
        long lowStockSlots,
        long emptySlots,
        long unassignedOrInactiveSlots,
        List<RefillNeededSlot> refillNeeded
) {
    public record RefillNeededSlot(
            Long machineId,
            String machineCode,
            Long slotId,
            Integer slotNumber,
            Long productId,
            String productName,
            BigDecimal currentVolumeMl,
            BigDecimal capacityMl,
            BigDecimal lowStockThresholdMl,
            String stockState
    ) {
    }
}
```

### InventoryResponse

[`InventoryResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryResponse.java)

```java


public record InventoryResponse(
        Long slotId,
        Long machineId,
        String machineCode,
        Integer slotNumber,
        Long productId,
        String productName,
        BigDecimal capacityMl,
        BigDecimal currentVolumeMl,
        BigDecimal remainingCapacityMl,
        BigDecimal lowStockThresholdMl,
        MachineSlotStatus status
) {}
```

### InventoryTransactionResponse

[`InventoryTransactionResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryTransactionResponse.java)

```java


public record InventoryTransactionResponse(
        Long id,
        Long slotId,
        Long orderId,
        Long executionId,
        Long refillId,
        Long performedByUserId,
        String transactionType,
        BigDecimal volumeChangeMl,
        String notes,
        LocalDateTime createdAt
) {}
```

### KioskProductResponse

[`KioskProductResponse`](../backend/src/main/java/com/scentstation/dto/response/KioskProductResponse.java)

```java


public record KioskProductResponse(
        Long slotId,
        Integer slotNumber,
        Long productId,
        String name,
        String description,
        String fragranceNotes,
        String imageUrl,
        BigDecimal price,
        String currency,
        BigDecimal volumePerSprayMl,
        boolean available,
        String availabilityReason
) {
    public KioskProductResponse(Long slotId, Integer slotNumber, Long productId, String name,
            String description, String fragranceNotes, String imageUrl, BigDecimal price, String currency,
            BigDecimal volumePerSprayMl, boolean available) {
        this(slotId,slotNumber,productId,name,description,fragranceNotes,imageUrl,price,currency,volumePerSprayMl,available,
                available ? null : "UNAVAILABLE");
    }
}
```

### LocationResponse

[`LocationResponse`](../backend/src/main/java/com/scentstation/dto/response/LocationResponse.java)

```java


public record LocationResponse(Long id, Long tenantId, String name, String address,
                               String description, String status,
                               LocalDateTime createdAt, LocalDateTime updatedAt) {}
```

### MachineDashboardResponse

[`MachineDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineDashboardResponse.java)

```java


public record MachineDashboardResponse(
        long total,
        long online,
        long offline,
        Map<String, Long> byOperationalStatus
) {
}
```

### MachineMonitoringResponse

[`MachineMonitoringResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineMonitoringResponse.java)

```java


@Data
@Builder
public class MachineMonitoringResponse {
    private Long machineId;
    private String machineCode;
    private String deviceIdentity;
    private String connectionStatus;
    private String operationalStatus;
    private LocalDateTime lastPingAt;
    private long activeAlertCount;
}
```

### MachinePerformanceItemResponse

[`MachinePerformanceItemResponse`](../backend/src/main/java/com/scentstation/dto/response/MachinePerformanceItemResponse.java)

```java


public record MachinePerformanceItemResponse(
        Long machineId,
        String machineCode,
        Long tenantId,
        String connectionStatus,
        String operationalStatus,
        long orderCount,
        Long successfulPaymentCount,
        BigDecimal successfulPaymentAmount,
        String currency,
        long dispenseTotal,
        long dispenseSuccess,
        long dispenseFailed,
        long dispenseUncertain,
        long dispenseProcessing,
        BigDecimal dispenseSuccessRate,
        long alertCount,
        long openAlertCount,
        Map<String, DispenseTypeSummary> byCommandType
) {
}
```

### MachineResponse

[`MachineResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineResponse.java)

```java


public record MachineResponse(
        Long id,
        Long tenantId,
        Long locationId,
        LocationInfo location,
        String machineCode,
        String serialNumber,
        String deviceIdentity,
        String connectionStatus,
        String operationalStatus,
        String firmwareVersion,
        LocalDateTime lastPingAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public record LocationInfo(
            Long id,
            String name,
            String address,
            String status
    ) {}
}
```

### MachineSlotListResponse

[`MachineSlotListResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineSlotListResponse.java)

```java


public record MachineSlotListResponse(
        Long machineId,
        int totalSlots,
        List<MachineSlotResponse> slots
) {}
```

### MachineSlotResponse

[`MachineSlotResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineSlotResponse.java)

```java


public record MachineSlotResponse(
        Long id,
        Long machineId,
        Integer slotNumber,
        Long productId,
        String productName,
        BigDecimal capacityMl,
        BigDecimal currentVolumeMl,
        BigDecimal lowStockThresholdMl,
        MachineSlotStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
```

### MaintenanceDashboardResponse

[`MaintenanceDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/MaintenanceDashboardResponse.java)

```java


public record MaintenanceDashboardResponse(
        String scope,
        long total,
        long openUnassigned,
        long openAssigned,
        long inProgress,
        long onHold,
        long resolved,
        long closed,
        long cancelled,
        long assignedToCurrentTechnician,
        Map<String, Long> byStatus
) {
}
```

### MaintenanceLogResponse

[`MaintenanceLogResponse`](../backend/src/main/java/com/scentstation/dto/response/MaintenanceLogResponse.java)

```java


public record MaintenanceLogResponse(Long id, Long ticketId, Long performedByUserId,
                                     String action, String description, LocalDateTime createdAt, String performedByName) {
    public MaintenanceLogResponse(Long id, Long ticketId, Long performedByUserId, String action, String description, LocalDateTime createdAt) {
        this(id, ticketId, performedByUserId, action, description, createdAt, null);
    }
}
```

### MaintenanceTicketResponse

[`MaintenanceTicketResponse`](../backend/src/main/java/com/scentstation/dto/response/MaintenanceTicketResponse.java)

```java


public record MaintenanceTicketResponse(
        Long id, Long tenantId, Long machineId, Long alertId, Long reportedByUserId,
        Long assignedToUserId, String title, String description, MaintenancePriority priority,
        MaintenanceTicketStatus status, LocalDateTime openedAt, LocalDateTime startedAt,
        LocalDateTime resolvedAt, LocalDateTime createdAt, LocalDateTime updatedAt,
        MachineSummary machine, AlertSummary alert, UserSummary reporter, UserSummary assignee,
        String resolutionDescription, String result) {
    public record MachineSummary(Long id, String machineCode) {}
    public record AlertSummary(Long id, String title, String status) {}
    public record UserSummary(Long id, String fullName) {}
}
```

### MonitoringOverviewResponse

[`MonitoringOverviewResponse`](../backend/src/main/java/com/scentstation/dto/response/MonitoringOverviewResponse.java)

```java


@Data
@Builder
public class MonitoringOverviewResponse {
    private long totalMachines;
    private long onlineMachines;
    private long offlineMachines;
    private long activeAlerts;
    private long openAlerts;
    private long acknowledgedAlerts;
}
```

### OrderDashboardResponse

[`OrderDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderDashboardResponse.java)

```java


public record OrderDashboardResponse(
        LocalDate from,
        LocalDate to,
        String timezone,
        String filterTimestamp,
        long total,
        Map<String, Long> byStatus
) {
}
```

### OrderReportResponse

[`OrderReportResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderReportResponse.java)

```java



public record OrderReportResponse(
        LocalDate from,
        LocalDate to,
        ReportGroupBy groupBy,
        String timezone,
        String filterTimestamp,
        long total,
        Map<String, Long> byStatus,
        List<OrderBucketItem> items
) {
    public record OrderBucketItem(
            String date,
            long total,
            Map<String, Long> byStatus
    ) {
    }
}
```

### OrderResponse

[`OrderResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderResponse.java)

```java


public record OrderResponse(
        Long id,
        Long tenantId,
        Long machineId,
        Long slotId,
        Long productId,
        String productName,
        BigDecimal unitPrice,
        String currency,
        String status,
        LocalDateTime expiresAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,

        String tenantName,
        String tenantCode,
        String machineCode,
        String locationName,
        Integer slotNumber
) {

    // Backward-compatible constructor
    public OrderResponse(
            Long id,
            Long tenantId,
            Long machineId,
            Long slotId,
            Long productId,
            String productName,
            BigDecimal unitPrice,
            String currency,
            String status,
            LocalDateTime expiresAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this(
                id,
                tenantId,
                machineId,
                slotId,
                productId,
                productName,
                unitPrice,
                currency,
                status,
                expiresAt,
                createdAt,
                updatedAt,
                null,
                null,
                null,
                null,
                null
        );
    }
}
```

### PageResponse

[`PageResponse`](../backend/src/main/java/com/scentstation/dto/response/PageResponse.java)

```java


public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResponse<T> of(List<T> items, int page, int size, long totalElements) {
        int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResponse<>(items, page, size, totalElements, totalPages);
    }
}
```

### PaymentResponse

[`PaymentResponse`](../backend/src/main/java/com/scentstation/dto/response/PaymentResponse.java)

```java



public record PaymentResponse(Long id, Long orderId, String paymentRef, String provider,
                             BigDecimal amount, String currency, PaymentStatus status,
                             String gatewayTransactionId, LocalDateTime paidAt,
                             LocalDateTime createdAt) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getOrder().getId(),
                payment.getPaymentRef(), payment.getProvider(), payment.getAmount(),
                payment.getCurrency(), payment.getStatus(), payment.getGatewayTransactionId(),
                payment.getPaidAt(), payment.getCreatedAt());
    }

    public static PaymentResponse from(PaymentView payment) {
        return new PaymentResponse(payment.id(), payment.orderId(), payment.paymentRef(),
                payment.provider(), payment.amount(), payment.currency(), payment.status(),
                payment.gatewayTransactionId(), payment.paidAt(), payment.createdAt());
    }
}
```

### ProductResponse

[`ProductResponse`](../backend/src/main/java/com/scentstation/dto/response/ProductResponse.java)

```java


public record ProductResponse(Long id, Long tenantId, String sku, String name,
                              String description, String fragranceNotes, String imageUrl,
                              BigDecimal price, BigDecimal volumePerSprayMl, String status,
                              LocalDateTime createdAt, LocalDateTime updatedAt) {}
```

### ProfileResponse

[`ProfileResponse`](../backend/src/main/java/com/scentstation/dto/response/ProfileResponse.java)

```java


public record ProfileResponse(

        Long userId,
        String username,
        String email,
        String fullName,

        Long tenantId,
        String tenantCode,
        String tenantName,

        Set<String> roles,
        String status,

        boolean mustChangePassword

) {
}
```

### RefillResponse

[`RefillResponse`](../backend/src/main/java/com/scentstation/dto/response/RefillResponse.java)

```java


/**
 * {@code slotCurrentVolumeMl} and {@code slotStatus} describe the slot right
 * after the refill and are only filled in the response of the create call.
 */
public record RefillResponse(
        Long id,
        Long slotId,
        Long machineId,
        Long productId,
        String productName,
        Long performedByUserId,
        BigDecimal volumeAddedMl,
        String notes,
        LocalDateTime refilledAt,
        LocalDateTime createdAt,
        BigDecimal slotCurrentVolumeMl,
        MachineSlotStatus slotStatus
) {}
```

### RevenueDashboardResponse

[`RevenueDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/RevenueDashboardResponse.java)

```java


public record RevenueDashboardResponse(
        LocalDate from,
        LocalDate to,
        String timezone,
        String filterTimestamp,
        String currency,
        long successfulPaymentCount,
        BigDecimal successfulPaymentAmount,
        List<CurrencyTotal> byCurrency,
        long refundedPaymentCount,
        BigDecimal refundedPaymentAmount,
        List<CurrencyTotal> refundedByCurrency,
        List<ProviderTotal> byProvider
) {
    public record ProviderTotal(String provider, String classification, String status,
                                String currency, long count, BigDecimal amount) {}

    public record CurrencyTotal(
            String currency,
            long count,
            BigDecimal amount
    ) {
    }
}
```

### RevenueReportResponse

[`RevenueReportResponse`](../backend/src/main/java/com/scentstation/dto/response/RevenueReportResponse.java)

```java



public record RevenueReportResponse(
        LocalDate from,
        LocalDate to,
        ReportGroupBy groupBy,
        String timezone,
        String filterTimestamp,
        String currency,
        BigDecimal successfulPaymentAmount,
        long successfulPaymentCount,
        List<RevenueDashboardResponse.CurrencyTotal> byCurrency,
        List<RevenueBucketItem> items
) {
    public record RevenueBucketItem(
            String date,
            String currency,
            BigDecimal amount,
            long count
    ) {
    }
}
```

### SensorReadingResponse

[`SensorReadingResponse`](../backend/src/main/java/com/scentstation/dto/response/SensorReadingResponse.java)

```java


@Data
@Builder
public class SensorReadingResponse {
    private Long id;
    private Long machineId;
    private Long slotId;
    private String sensorType;
    private BigDecimal sensorValue;
    private String unit;
    private LocalDateTime recordedAt;
}
```

### TenantReportItemResponse

[`TenantReportItemResponse`](../backend/src/main/java/com/scentstation/dto/response/TenantReportItemResponse.java)

```java


public record TenantReportItemResponse(
        Long tenantId,
        String tenantCode,
        String tenantName,
        String tenantStatus,
        long machineTotal,
        long machineOnline,
        long orderCount,
        long successfulPaymentCount,
        BigDecimal successfulPaymentAmount,
        String currency
) {
}
```

### TenantResponse

[`TenantResponse`](../backend/src/main/java/com/scentstation/dto/response/TenantResponse.java)

```java


public class TenantResponse {
     private Long id;
    private String name;
    private String code;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public TenantResponse() {
    }

    public TenantResponse(
            Long id,
            String name,
            String code,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
```

### UserResponse

[`UserResponse`](../backend/src/main/java/com/scentstation/dto/response/UserResponse.java)

```java


public class UserResponse {

    private Long id;
    private String username;
    private String email;
    private String fullName;
    private String status;
    private Long tenantId;
    private String tenantCode;
    private Set<String> roles;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public UserResponse(
            Long id,
            String username,
            String email,
            String fullName,
            String status,
            Long tenantId,
            String tenantCode,
            Set<String> roles,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.status = status;
        this.tenantId = tenantId;
        this.tenantCode = tenantCode;
        this.roles = roles;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getStatus() { return status; }
    public Long getTenantId() { return tenantId; }
    public String getTenantCode() { return tenantCode; }
    public Set<String> getRoles() { return roles; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
```
