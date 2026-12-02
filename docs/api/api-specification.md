[api-specification.md](https://github.com/user-attachments/files/33478238/api-specification.md)
# ScentStation — REST API Specification

**Document:** API Specification
**Version:** 0.1
**Status:** Draft for Review; not yet approved
**API Prefix:** `/api/v1`
**Format:** HTTPS + REST/JSON
**Backend:** Java 21 + Spring Boot 3.5.x
**Database:** MySQL 8.4
**Related tasks:** TASK-002, TASK-003, TASK-004, TASK-006, TASK-024

**Implementation update:** TASK-024 (Sprint 5). Section 10 takes precedence over earlier draft conventions for Payment; other modules retain their existing implementation/design status.

> This document is the API contract draft for TASK-005. Endpoint names and payloads are designed from the current SRS and system architecture. The final field names, identifiers and enum values must be reconciled with TASK-004 (ERD/Data Dictionary) before implementation.

---

## 1. API Conventions

### 1.1 Base URL

```text
/api/v1
```

Example:

```http
GET /api/v1/products
```

### 1.2 Content Type

Requests containing a body:

```http
Content-Type: application/json
```

Successful responses use:

```http
Content-Type: application/json
```

### 1.3 Authentication

Protected endpoints require:

```http
Authorization: Bearer <access-token>
```

Device endpoints use device authentication appropriate to the IoT deployment. Device credentials/secrets must never be exposed to the kiosk frontend.

### 1.4 Common response envelope

The following is the original draft convention. Implemented Payment success responses are raw DTOs or arrays (Section 10).

Success:

```json
{
  "success": true,
  "data": {},
  "message": "Request completed successfully",
  "timestamp": "2026-10-15T13:00:00Z"
}
```

Error:

```json
{
  "success": false,
  "error": {
    "code": "RESOURCE_NOT_FOUND",
    "message": "The requested resource was not found",
    "details": []
  },
  "timestamp": "2026-10-15T13:00:00Z",
  "path": "/api/v1/products/123"
}
```

### 1.5 Pagination

List endpoints that may return large datasets should support:

```text
?page=0&size=20&sort=createdAt,desc
```

Recommended response:

```json
{
  "success": true,
  "data": {
    "items": [],
    "page": 0,
    "size": 20,
    "totalElements": 0,
    "totalPages": 0
  }
}
```

### 1.6 Identifier convention

The API uses opaque resource identifiers such as `Id`, `productId`, `machineId`, `slotId`, `orderId`, `paymentId`, `commandId` and `maintenanceId`.

In the original draft, IDs are represented as opaque strings in JSON to avoid JavaScript precision issues. Database PK/FK columns use BIGINT UNSIGNED internally; the backend maps those keys to API identifiers. Prefixes such as `ord_001` are illustrative public IDs, not literal database BIGINT values. The implementation must choose and document one public-ID format consistently. Implemented Payment uses numeric Long IDs (Section 10).

---

# 2. Roles and Access Control

| Role | Code | Scope |
|---|---|---|
| Platform Super Admin | `PLATFORM_SUPER_ADMIN` | Entire platform |
| Brand Admin | `BRAND_ADMIN` | Assigned tenant(s) |
| Operations Manager | `OPERATIONS_MANAGER` | Assigned operational scope |
| Technician | `TECHNICIAN` | Assigned operational scope |
| Inventory Staff | `INVENTORY_STAFF` | Assigned inventory/brand scope |

Integration/session principals used by this API are `PUBLIC_KIOSK` (public kiosk session), `KIOSK_DEVICE` (authenticated device/gateway), and `PAYMENT_PROVIDER` (verified payment callback). These are not database `roles` rows in the current TASK-004 model. Device authentication and public kiosk session binding must be defined separately from human-user RBAC.

All protected endpoints perform authorization on the backend. Hiding a UI button is not considered authorization.

Tenant isolation is mandatory: a user belonging to one brand must not read or modify another brand's data unless their role explicitly grants platform-wide access.

---

# 3. Endpoint Summary

| Module | Method | Path | Access |
|---|---|---|---|
| Authentication | POST | `/auth/login` | Public |
| Authentication | POST | `/auth/refresh` | Public with refresh token |
| Authentication | POST | `/auth/logout` | Authenticated |
| Authentication | GET | `/auth/me` | Authenticated |
| Tenants | GET | `/tenants` | PLATFORM_SUPER_ADMIN |
| Tenants | POST | `/tenants` | PLATFORM_SUPER_ADMIN |
| Tenants | GET | `/tenants/{tenantId}` | PLATFORM_SUPER_ADMIN / scoped user |
| Tenants | PATCH | `/tenants/{tenantId}` | PLATFORM_SUPER_ADMIN |
| Products | GET | `/products` | Public / scoped |
| Products | POST | `/products` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN |
| Products | GET | `/products/{productId}` | Public / scoped |
| Products | PATCH | `/products/{productId}` (update fields or set `status=INACTIVE`) | PLATFORM_SUPER_ADMIN / BRAND_ADMIN |
| Machines | GET | `/machines` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER / TECHNICIAN |
| Machines | POST | `/machines` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER |
| Machines | GET | `/machines/{machineId}` | Scoped |
| Machines | PATCH | `/machines/{machineId}` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER |
| Slots | GET | `/machines/{machineId}/slots` | All scoped machine-slot roles |
| Slots | POST | `/machines/{machineId}/slots` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER / INVENTORY_STAFF |
| Slots | GET | `/machine-slots/{id}` | All scoped machine-slot roles |
| Slots | PUT | `/machine-slots/{id}` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER / INVENTORY_STAFF |
| Slots | PATCH | `/machine-slots/{id}/status` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER / TECHNICIAN |
| Slots | DELETE | `/machine-slots/{id}` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER |
| Customer Catalog | GET | `/kiosks/{machineId}/products` | Public |
| Orders | POST | `/orders` | PUBLIC_KIOSK |
| Orders | GET | `/orders/{orderId}` | PUBLIC_KIOSK / scoped staff |
| Payments | POST | `/kiosk/orders/{orderId}/payments` | Order token |
| Payments | GET | `/kiosk/orders/{orderId}/payments` | Order token |
| Payments | GET | `/payments` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER |
| Payments | GET | `/payments/{id}` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER |
| Payments | POST | `/payments/mock/callback` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN; demo profile only |
| Dispensing | GET | `/orders/{orderId}/dispensing` | PUBLIC_KIOSK / scoped staff |
| Dispensing | Internal workflow | Create command only after verified payment and safety re-check | Backend service only; not a public endpoint |
| Device | POST | `/devices/heartbeat` | KIOSK_DEVICE |
| Device | POST | `/devices/events` | KIOSK_DEVICE |
| Inventory | GET | `/inventory` | BRAND_ADMIN / INVENTORY_STAFF |
| Inventory | POST | `/inventory/refills` | INVENTORY_STAFF |
| Inventory | POST | `/inventory/adjustments` | INVENTORY_STAFF / authorized BRAND_ADMIN |
| Alerts | GET | `/alerts` | OPERATIONS_MANAGER / TECHNICIAN / INVENTORY_STAFF |
| Alerts | PATCH | `/alerts/{alertId}` | OPERATIONS_MANAGER / TECHNICIAN / INVENTORY_STAFF |
| Maintenance | GET | `/maintenance` | OPERATIONS_MANAGER / TECHNICIAN |
| Maintenance | POST | `/maintenance` | OPERATIONS_MANAGER |
| Maintenance | GET | `/maintenance/{maintenanceId}` | OPERATIONS_MANAGER / TECHNICIAN |
| Maintenance | PATCH | `/maintenance/{maintenanceId}` | OPERATIONS_MANAGER / TECHNICIAN |
| Reports | GET | `/dashboard/summary` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER |
| Users | GET | `/users` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN with tenant scope |
| Users | POST | `/users` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN with tenant scope |
| Users | PATCH | `/users/{userId}` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN with tenant scope |
| Roles | GET | `/roles` | Authenticated administrative user |
| Locations | GET/POST | `/locations` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN |
| Locations | PATCH | `/locations/{locationId}` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN |
| Orders | GET | `/orders` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN / OPERATIONS_MANAGER |
| Orders | POST | `/orders/{orderId}/cancel` | Order session / authorized staff |
| Inventory | GET | `/inventory/transactions` | BRAND_ADMIN / INVENTORY_STAFF |
| Inventory | POST | `/machines/{machineId}/diagnostic-sprays` | TECHNICIAN / authorized OPERATIONS_MANAGER |
| Telemetry | GET | `/machines/{machineId}/sensor-readings` | Scoped authorized staff |
| Notifications | GET | `/notifications` | Authenticated user |
| Notifications | PATCH | `/notifications/{notificationId}` | Notification owner |
| Audit | GET | `/audit-logs` | PLATFORM_SUPER_ADMIN / authorized staff |
| Auth | GET | `/auth/me` | Authenticated user |
| Auth | POST | `/auth/change-password` | Authenticated user |
| Users | POST | `/users/{id}/reset-password` | PLATFORM_SUPER_ADMIN / BRAND_ADMIN (within authorized tenant scope) |

> Dispensing command creation is an internal backend workflow, not a public customer endpoint. The backend may create a command only after verified payment and a fresh machine/slot safety check. The customer cannot directly request a successful spray.

---

# 4. Authentication Module — implemented Sprint 4

## 4.1 Login

`POST /api/v1/auth/login` — public. JSON request:
```json
{"usernameOrEmail":"brandadmin","password":"<password>"}
```
Both fields nonblank. Username or email lookup, ACTIVE user/tenant, BCrypt matches. 200:
```json
{"success":true,"message":"Login successful","data":{"userId":2,"username":"brandadmin","email":"admin@example.com","fullName":"Brand Admin","tenantCode":"DEMO","roles":["BRAND_ADMIN"],"accessToken":"<jwt>"}}
```
Invalid credentials, inactive account/tenant or invalid input: 400 in current implementation. Missing/invalid JWT on protected API: 401; insufficient role: 403. No refreshToken/expiresIn in response. Refresh/logout/me endpoints are not implemented by AuthController; previous designs are future scope. Public registration is removed; anonymous POST register returns 401 as tested.

## 4.2 Account Management & Tenant Identity — implemented 28/11/2026

### Authentication response extension

Login response includes the following additional fields:

| Field | Type | Description |
|---|---|---|
| tenantId | Long / null | Tenant identifier |
| tenantCode | String / null | Tenant code |
| tenantName | String / null | Tenant display name |
| mustChangePassword | Boolean | Mandatory password change flag |

Platform Super Admin has no associated tenant.

### GET /api/v1/auth/me

Returns the authenticated user's profile, assigned roles, account status, tenant identity and mandatory password change flag.

- Authentication: Bearer JWT.
- Success: HTTP 200.
- Invalid or revoked token: HTTP 401.

### POST /api/v1/auth/change-password

Authentication: Bearer JWT.

Request:

```json
{
  "currentPassword": "<current-password>",
  "newPassword": "<new-password>"
}
```

- HTTP 200: Password changed successfully.
- HTTP 400: Invalid request or incorrect current password.
- HTTP 401: Invalid or revoked token.

After a successful password change, previously issued tokens are invalidated. The user must authenticate again.

### POST /api/v1/users/{id}/reset-password

Authentication: Bearer JWT.

Request:

```json
{
  "temporaryPassword": "<temporary-password>"
}
```

Authorization:

- PLATFORM_SUPER_ADMIN: Reset passwords within authorized administrative scope.
- BRAND_ADMIN: Reset passwords of authorized employees within the same tenant.
- Other roles: Access denied.

Responses:

- HTTP 200: Password reset successfully.
- HTTP 400: Invalid request.
- HTTP 401: Invalid authentication.
- HTTP 403: Insufficient permission.
- HTTP 404: User not found or outside tenant scope.

After a successful reset, the account must change its temporary password and previously issued tokens are invalidated.

### Mandatory password change

Users with `mustChangePassword = true` may authenticate and access the profile and password change endpoints.

Protected business API requests are rejected with HTTP 403 and the message `Password change is required`.

### JWT revocation

The backend uses `token_version` to invalidate previously issued JWT access tokens when account security changes.

See [Account Management & Tenant Identity](../features/account-management.md) for implementation details and testing results.


# 5. Tenant Management — implemented Sprint 4

| Method | Route | Access | Success |
|---|---|---|---|
| GET | /api/v1/tenants | Platform global / Brand own | 200 array |
| GET | /api/v1/tenants/{id} | Platform global / Brand own | 200 DTO |
| POST | /api/v1/tenants | Platform only | 201 DTO |
| PUT | /api/v1/tenants/{id} | Platform global / Brand own | 200 DTO |

POST and PUT body: `{"name":"Demo Brand","code":"DEMO"}`. Response raw TenantResponse: id (Long), name, code, status, createdAt, updatedAt. No pagination, description or status update in these endpoints. Errors 400/401/403/404/409 according to validation, auth, scope and duplicate code. See rules below.

# 6. Product Module

## 6.1 List Products

### `GET /api/v1/products`

**Access:** Public for kiosk catalog; authenticated for management views.

### Query parameters

```text
?tenantId=tenant_001&status=ACTIVE&page=0&size=20
```

For the customer catalog, only products that are active and currently available through a valid machine/slot should be returned.

### Response `200 OK`

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": "prod_001",
        "tenantId": "tenant_001",
        "name": "Ocean Mist",
        "description": "Fresh aquatic fragrance",
        "price": "15000.00",
        "volumePerSprayMl": "0.10",
        "currency": "VND",
        "status": "ACTIVE"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

---

## 6.2 Create Product

### `POST /api/v1/products`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`

### Request

```json
{
  "tenantId": "tenant_001",
  "name": "Ocean Mist",
  "description": "Fresh aquatic fragrance",
  "imageUrl": "https://example.local/ocean-mist.jpg",
  "scentNotes": ["Citrus", "Marine", "Woody"],
  "price": "15000.00",
  "currency": "VND",
  "status": "ACTIVE"
}
```

### Validation

- `tenantId`: required and inside caller scope.
- `name`: required, non-blank.
- `price`: positive.
- `currency`: supported currency.
- `status`: `ACTIVE` or `INACTIVE`.

### Response `201 Created`

Returns the created product.

### Errors

- `400 VALIDATION_ERROR`
- `403 TENANT_ACCESS_DENIED`
- `404 TENANT_NOT_FOUND`
- `409 PRODUCT_ALREADY_EXISTS`

---

## 6.3 Get Product

### `GET /api/v1/products/{productId}`

**Access:** Public for public catalog data; scoped users for management data.

### Errors

- `404 PRODUCT_NOT_FOUND`
- `403 TENANT_ACCESS_DENIED`

---

## 6.4 Update Product

### `PATCH /api/v1/products/{productId}`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`

### Validation

Same validation rules as create. A product outside the caller's tenant scope must be rejected.

### Response

`200 OK` with updated product.

---

## 6.5 Deactivate Product

### `PATCH /api/v1/products/{productId}`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`

**Request**

```json
{
  "status": "INACTIVE"
}
```

**Behavior:** This endpoint deactivates the product logically. It does not physically delete records referenced by orders or history.

### Response `200 OK` with the updated product.

### Errors

- `403 TENANT_ACCESS_DENIED`
- `404 PRODUCT_NOT_FOUND`
- `409 PRODUCT_IN_USE` only if an explicit business rule prevents deactivation; otherwise this error is not applicable.

---

# 7. Machine and Slot Module

> TASK-019: hợp đồng dưới đây phản ánh source tại branch fix/task-019-machine-management, 26/11/2026. Slot endpoints bên dưới giữ nguyên đặc tả thiết kế, chưa được xác nhận bởi bộ test TASK-019.

## 7.1 List Machines

### `GET /api/v1/machines`

Query tùy chọn: `tenantId` (Long), `locationId` (Long), `connectionStatus` (ONLINE/OFFLINE), `operationalStatus` (ACTIVE/MAINTENANCE/DISABLED/ERROR). Các bộ lọc trạng thái được trim và uppercase tại Service. Không có pagination trong implementation hiện tại.

Response 200: JSON array trực tiếp, ví dụ:

```json
[
  {
    "id": 8, "tenantId": 1, "locationId": 4,
    "location": {"id": 4, "name": "SCENT Landmark 81", "address": "Vinhomes Central Park", "status": "ACTIVE"},
    "machineCode": "TEST-019-M01-UPDATED", "serialNumber": "TEST-019-SN01",
    "deviceIdentity": "TEST-019-DEVICE01", "connectionStatus": "OFFLINE",
    "operationalStatus": "ACTIVE", "firmwareVersion": "1.1.0", "lastPingAt": null,
    "createdAt": "2026-11-26T16:56:44", "updatedAt": "2026-11-26T17:32:36"
  }
]
```

Các giá trị minh họa; DTO dùng Long và LocalDateTime, không phải UUID hoặc timestamp có timezone. Location có thể null.

## 7.2 Register Machine

### `POST /api/v1/machines`

```json
{"tenantId": 1, "machineCode": "SCENT-M099", "serialNumber": "SCENT-SN-0099", "deviceIdentity": "scent-device-0099", "locationId": 4, "firmwareVersion": "1.0.0", "connectionStatus": "OFFLINE", "operationalStatus": "ACTIVE"}
```

machineCode/serialNumber bắt buộc, tối đa 100 ký tự; deviceIdentity bắt buộc, tối đa 150; firmwareVersion tối đa 100. tenantId bắt buộc với platform, tùy chọn với brand. locationId và hai trạng thái tùy chọn. DTO create kiểm tra enum viết hoa. Response 201: một MachineResponse trực tiếp.

## 7.3 Get Machine

### `GET /api/v1/machines/{machineId}`

Response 200: một MachineResponse như phần 7.1; ngoài tenant hoặc không tồn tại: 404.

## 7.4 Update Machine

### `PUT /api/v1/machines/{machineId}`

```json
{"machineCode": "SCENT-M099-UPDATED", "locationId": 4, "firmwareVersion": "1.1.0"}
```

Các trường được hỗ trợ: machineCode, serialNumber, deviceIdentity, locationId, firmwareVersion; giới hạn độ dài như create. Response 200: MachineResponse. Không hỗ trợ PATCH thông tin chung.

### `DELETE /api/v1/machines/{machineId}`

Response 200: ApiResponse với success=true, message="Machine disabled successfully", data=null.

### `PATCH /api/v1/machines/{machineId}/status?status=MAINTENANCE`

### `PATCH /api/v1/machines/{machineId}/connection-status?status=OFFLINE`

Hai endpoint nhận query parameter status, không cần JSON body. Response 200: MachineResponse. Quy tắc quyền và trạng thái bên dưới.

### RBAC và quy tắc nghiệp vụ (đã triển khai)

| Thao tác | PLATFORM_SUPER_ADMIN | BRAND_ADMIN | OPERATIONS_MANAGER | TECHNICIAN | INVENTORY_STAFF |
|---|---|---|---|---|---|---|
| GET list/detail | Global | Own | Own | Own | 403 |
| POST / PUT / DELETE | Global | Own | 403 | 403 | 403 |
| PATCH operational status | Global | Own | Own, giới hạn | Own, giới hạn | 403 |
| PATCH connection OFFLINE | Global | 403 | 403 | Own | 403 |
| PATCH connection ONLINE | 403 | 403 | 403 | 403 | 403 |

- Global: toàn hệ thống; Own: tenant của principal. Controller kiểm tra role; Service kiểm tra lại role và phạm vi dữ liệu.
- OPS/TECH không được đặt DISABLED hoặc thay đổi operational status của máy đã DISABLED. Admin có thể kích hoạt lại máy.
- ONLINE không được thiết lập thủ công, kể cả PLATFORM_SUPER_ADMIN; cần xác nhận thiết bị trong luồng IoT tương lai. PATCH OFFLINE không sửa operationalStatus hay lastPingAt.
- Tạo máy luôn OFFLINE; yêu cầu ONLINE bị từ chối 400. Operational mặc định ACTIVE; hai trạng thái độc lập.
- Tenant admin không được tạo máy cho tenant khác (403); truy vấn máy/tenant khác trả 404. Platform phải cung cấp tenantId khi tạo; tenant phải ACTIVE. Location tùy chọn, nếu có phải ACTIVE và cùng tenant. Platform chọn location sai tenant: 400; tenant user chọn location ngoài scope: 404.
- machineCode, serialNumber, deviceIdentity duy nhất toàn hệ thống; trùng hoặc vi phạm ràng buộc khi saveAndFlush trả 409. PUT chỉ sửa trường khác null, không đổi tenant hoặc trạng thái; locationId null không gỡ location. DELETE chỉ đặt DISABLED, không xóa bản ghi.

### Error contract

401 chưa xác thực; 403 không có quyền; 404 không tìm thấy trong scope; 400 validation/enum sai; 409 conflict. Error response dùng ApiResponse, ví dụ:

```json
{"success": false, "message": "Invalid connection status. Allowed: ONLINE, OFFLINE", "data": null, "errors": {}, "timestamp": "2026-11-26T18:08:20"}
```

Không cam kết mã lỗi dạng string riêng. Trường errors có thể chứa lỗi validation. Trường hợp thiếu query status chưa được xác nhận bằng test riêng; cần kiểm tra mapping exception trước khi cam kết HTTP 400.

---

## 7.5 List Machine Slots

### `GET /api/v1/machines/{machineId}/slots`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`, `TECHNICIAN`, `INVENTORY_STAFF`

### Response — HTTP 200

```json
{
  "machineId": 1,
  "totalSlots": 1,
  "slots": [
    {
      "id": 1,
      "machineId": 1,
      "slotNumber": 1,
      "productId": 10,
      "productName": "Fragrance A",
      "capacityMl": 100.00,
      "currentVolumeMl": 85.00,
      "lowStockThresholdMl": 20.00,
      "status": "AVAILABLE",
      "createdAt": "2026-11-16T12:00:00",
      "updatedAt": "2026-11-16T12:00:00"
    }
  ]
}
```

---

## 7.6 Create Machine Slot

### `POST /api/v1/machines/{machineId}/slots`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`, `INVENTORY_STAFF`

### Request

```json
{
  "slotNumber": 1,
  "productId": 10,
  "capacityMl": 100.00,
  "currentVolumeMl": 85.00,
  "lowStockThresholdMl": 20.00
}
```

### Response — HTTP 201

Returns a single MachineSlotResponse with the same fields as each item in section 7.5.

### Validation and errors

- Machine must exist and be within the caller's tenant scope.
- `slotNumber` must be positive and unique within the machine.
- `capacityMl` must be positive; current volume and threshold must be non-negative and no greater than capacity.
- Product is optional only for zero initial stock; any assigned product must be ACTIVE and belong to the same tenant as the machine, including for platform administrators. A disabled machine rejects creation.
- Initial status is calculated from current volume and threshold.
- A non-zero initial volume is recorded atomically as an `ADJUSTMENT` inventory transaction with the creating user.
- `400` for invalid values, `404` for inaccessible/missing machine or product, and `409` for duplicate slot number, inactive product, disabled machine or persistence integrity conflict.

## 7.7 Get Machine Slot

### `GET /api/v1/machine-slots/{id}`

**Access:** all five machine-slot roles listed in section 7.5. Resources outside the caller's tenant scope return `404`. Returns HTTP 200 and a single MachineSlotResponse.

## 7.8 Update Machine Slot Configuration

### `PUT /api/v1/machine-slots/{id}`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`, `INVENTORY_STAFF`

```json
{
  "slotNumber": 1,
  "productId": 10,
  "capacityMl": 100.00,
  "lowStockThresholdMl": 20.00
}
```

The request replaces the slot configuration. Set `productId` to `null` to unassign the product. `machineId`, tenant, and `currentVolumeMl` are not updateable through this endpoint. Capacity cannot be reduced below current volume. Existing `ERROR` remains until explicitly cleared through the status endpoint. A disabled slot or disabled parent machine cannot be updated (409). Changing or removing a product while stock remains returns 409. Any assigned product must be ACTIVE and match the machine tenant. Returns HTTP 200 and the updated MachineSlotResponse.

## 7.9 Update Machine Slot Status

### `PATCH /api/v1/machine-slots/{id}/status`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`, `TECHNICIAN`

```json
{
  "status": "ERROR"
}
```

`ERROR` can be set explicitly. Sending `AVAILABLE`, `LOW_STOCK`, or `EMPTY` clears an existing error and the actual status is recalculated from volume and threshold. `DISABLED` is only set through the delete endpoint. Status is case-insensitive; blank or unsupported values return 400. Disabled slots and disabled parent machines return 409. Returns HTTP 200 and MachineSlotResponse.

## 7.10 Disable Machine Slot (Soft Delete)

### `DELETE /api/v1/machine-slots/{id}`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`

Sets status to `DISABLED`; the row and inventory history are retained. The request returns `409` while `currentVolumeMl` is greater than zero, until inventory is handled through the inventory-removal workflow. Returns HTTP 200 and MachineSlotResponse, including on repeated deletion of an already disabled slot. No physical deletion or stock adjustment occurs.

---

### 7.11 Shared slot API contract — implemented

- All six routes require authentication (401 without authentication; 403 for insufficient roles). Controller and service enforce the same role sets.
- List is ordered by slotNumber ascending and includes disabled slots; totalSlots is the number of returned rows. A missing machine is not an empty list. A mismatched product tenant causes 404 rather than returning inconsistent data.
- POST and PUT require positive integer slotNumber, capacityMl >= 0.01 and non-negative threshold; POST additionally requires non-negative currentVolumeMl. Decimal fields accept at most six integer digits and two fractional digits. Threshold and volume cannot exceed capacity. PUT has no currentVolumeMl or machineId field.
- Successful responses are raw DTOs, not ApiResponse wrappers. productId and productName are nullable. Numeric volume fields are BigDecimal JSON numbers; timestamps are LocalDateTime. Examples are illustrative, not captured Postman responses.
- 404 covers missing or inaccessible Machine/Slot/Product and inconsistent product-tenant references; 409 covers business conflicts. No cross-tenant product assignment even for platform administrators.
- Inventory removal, refill and dispense are separate workflows; this module does not expose those operations. Status alone is not proof of kiosk readiness.

---

# 8. Kiosk Catalog Module

## 8.1 Get Available Products for a Machine

### `GET /api/v1/kiosks/{machineId}/products`

**Access:** Public kiosk request

**Purpose:** Return only products that can currently be ordered from the specified kiosk.

### Validation

The backend must verify:

- Machine exists.
- Machine is online.
- Machine is operational.
- Slot has sufficient `currentVolumeMl` for the configured spray volume.
- Product is active.

### Response `200 OK`

```json
{
  "success": true,
  "data": {
    "machineId": "machine_001",
    "products": [
      {
        "productId": "prod_001",
        "slotId": "slot_001",
        "name": "Ocean Mist",
        "price": "15000.00",
        "currency": "VND",
        "available": true
      }
    ]
  }
}
```

### Errors

- `404 MACHINE_NOT_FOUND`
- `409 MACHINE_OFFLINE`
- `409 MACHINE_UNAVAILABLE`

---

# 9. Order Module

## 9.1 Create Experience Order

### `POST /api/v1/orders`

**Access:** `PUBLIC_KIOSK`

### Request

```json
{
  "machineId": "machine_001",
  "slotId": "slot_001",
  "productId": "prod_001"
}
```

### Validation

- `machineId`, `slotId`, `productId`: required.
- Slot must belong to machine.
- Product must match the slot.
- Machine must be online and operational.
- Slot must be ready.
- Product must be active.
- Inventory must be sufficient.
- Server determines the payable amount; client-provided price is not trusted.
- Server stores product/price snapshot.
-  A new order is initially `PENDING_PAYMENT`. Payment attempts are created separately by `POST /api/v1/kiosk/orders/{orderId}/payments` with an order token; the order creation contract remains subject to TASK-025.
- The order is bound to exactly one machine and slot.

### Response `201 Created`

```json
{
  "success": true,
  "data": {
    "orderId": "ord_001",
    "machineId": "mach_001",
    "slotId": "slot_001",
    "productId": "prod_001",
    "productNameSnapshot": "Ocean Mist",
    "unitPrice": "15000.00",
    "currency": "VND",
    "status": "PENDING_PAYMENT",
    "expiresAt": "2026-10-15T13:10:00Z",
    "createdAt": "2026-10-15T13:00:00Z"
  },
  "message": "Order created successfully"
}
```

### Errors

- `400 VALIDATION_ERROR`
- `404 MACHINE_NOT_FOUND`
- `404 SLOT_NOT_FOUND`
- `404 PRODUCT_NOT_FOUND`
- `409 MACHINE_OFFLINE`
- `409 MACHINE_UNAVAILABLE`
- `409 SLOT_EMPTY`
- `409 PRODUCT_UNAVAILABLE`
- `422 ORDER_CREATION_FAILED`

---

## 9.2 Get Order

### `GET /api/v1/orders/{orderId}`

**Access:** Customer who owns the kiosk session/order; authorized staff within tenant scope.

### Response

```json
{
  "success": true,
  "data": {
    "orderId": "order_001",
    "status": "PAID",
    "amount": "15000.00",
    "currency": "VND",
    "machineId": "machine_001",
    "slotId": "slot_001",
    "productId": "prod_001",
    "expiresAt": "2026-10-15T13:10:00Z"
  }
}
```

### Errors

- `401 UNAUTHORIZED`
- `403 ORDER_ACCESS_DENIED`
- `404 ORDER_NOT_FOUND`

---

# 10. Payment Module — implemented TASK-024

> MVP simulated payments only. No real gateway, signed provider webhook, QR payload or refund API is implemented by this module. Payment emits `PaymentNotice`; order transitions, dispensing and inventory integration are separate tasks.

## 10.1 Create kiosk payment

`POST /api/v1/kiosk/orders/{orderId}/payments`

**Access:** public kiosk with `X-Order-Token`; no JWT required. No request body or `Idempotency-Key` header required.

- `orderId` is a positive numeric Long identifier.
- Amount and currency come from the stored Order. Creation requires an unpaid, unexpired `PENDING_PAYMENT` order.
- An existing PENDING attempt is returned rather than creating another pending attempt.
- HTTP 201 returns a raw `PaymentResponse`, including when a pending attempt is reused.

Illustrative response:

```json
{
  "id": 12,
  "orderId": 10,
  "paymentRef": "MOCK-example-reference",
  "provider": "MOCK",
  "amount": 15000.00,
  "currency": "VND",
  "status": "PENDING",
  "gatewayTransactionId": null,
  "paidAt": null,
  "createdAt": "2026-12-03T01:00:00"
}
```

## 10.2 List kiosk payments

`GET /api/v1/kiosk/orders/{orderId}/payments?status=SUCCESS`

**Access:** same order token requirement. `status` is optional and uses `PaymentStatus` enum values. HTTP 200 returns a raw JSON array of PaymentResponse objects; no pagination or envelope. Missing/inaccessible order or invalid token returns 404.

## 10.3 Management payment queries

- `GET /api/v1/payments?orderId=10&status=SUCCESS` — optional filters; HTTP 200 array.
- `GET /api/v1/payments/{id}` — HTTP 200 single PaymentResponse.

Bearer JWT required. PLATFORM_SUPER_ADMIN has global scope; BRAND_ADMIN and OPERATIONS_MANAGER have own-tenant scope. TECHNICIAN and INVENTORY_STAFF are denied. Cross-tenant detail returns 404; list results exclude other tenants.

## 10.4 Mock callback

`POST /api/v1/payments/mock/callback`

**Access:** Bearer JWT, PLATFORM_SUPER_ADMIN globally or BRAND_ADMIN within own tenant; controller enabled only with Spring profile `demo`.

```json
{
  "providerReference": "MOCK-example-reference",
  "orderId": 10,
  "amount": 15000.00,
  "currency": "VND",
  "status": "SUCCESS",
  "gatewayTransactionId": "GW-EXAMPLE-001"
}
```

`providerReference` must match the returned `paymentRef`. Reference and currency must be nonblank; orderId positive; amount nonnegative. Status is normalized by the mock adapter and must be SUCCESS or FAILED. SUCCESS requires a nonblank gatewayTransactionId. The optional legacy DTO fields `paidAt` and `signature` are not trusted or verified by the mock adapter; it generates the SUCCESS timestamp in UTC. This is not a production webhook.

The service checks payment/order association, amount, currency, tenant scope and gateway transaction ID reuse. Terminal payment callbacks do not overwrite the stored result or emit a new event. HTTP 200 returns the raw PaymentResponse (no `idempotent` response field). Late payment handling must be reconciled with TASK-025; payment success is not permission to spray.

## 10.5 Token and response conventions

`X-Order-Token` uses HMAC-SHA256, bound to orderId, with a 24-hour lifetime from issuance. The token format is `orderId.expiresAt.signature` (epoch seconds and Base64URL signature). `app.kiosk.token-secret` must contain at least 32 UTF-8 bytes. Missing configuration fails closed; token issuance belongs to the order workflow. Invalid, missing, expired or mismatched tokens return 404. Do not log or expose secrets. Token validity does not extend the order payment deadline.

PaymentResponse uses numeric Long IDs, BigDecimal JSON numbers and LocalDateTime timestamps without timezone suffix. `gatewayTransactionId` and `paidAt` may be null. No QR payload, callback signature, raw provider payload or pagination metadata is returned.

| HTTP | Meaning |
|---|---|
| 200 | List/detail/callback successful |
| 201 | Kiosk payment creation or pending attempt reuse |
| 400 | Invalid callback input |
| 401 | Missing/invalid authentication on protected routes |
| 403 | Insufficient role |
| 404 | Missing or out-of-scope resource; invalid kiosk token |
| 409 | Payment/order conflict, amount/currency mismatch or reused gateway transaction ID |

Do not rely on draft symbolic error codes as implemented response fields. See [TASK-024](../tasks/TASK-024.md) and [test report](../test-reports/test-report.md) for verification scope.

---

# 11. Dispensing Module

## 11.1 Create Dispensing Command

### `POST /api/v1/orders/{orderId}/dispensing`

**Access:** Backend/internal workflow only

**Purpose:** Create and dispatch a unique spray command after verified payment.

### Request

```json
{
  "machineId": "machine_001",
  "slotId": "slot_001"
}
```

### Validation

- Order must exist.
- Order must be successfully paid.
- Order must not already have a successful dispensing.
- Machine must match the order.
- Slot must match the order.
- Machine must be online.
- Machine must not be under maintenance.
- Slot must be ready.
- Command ID must be generated uniquely by backend.
- Command must have an expiry time.
- No client may directly mark dispensing as successful.

### Response `202 Accepted`

```json
{
  "success": true,
  "data": {
    "commandId": "cmd_001",
    "orderId": "order_001",
    "machineId": "machine_001",
    "slotId": "slot_001",
    "status": "SENT",
    "expiresAt": "2026-10-15T13:06:30Z"
  },
  "message": "Dispensing command dispatched"
}
```

### Errors

- `404 ORDER_NOT_FOUND`
- `409 PAYMENT_NOT_CONFIRMED`
- `409 DISPENSING_ALREADY_SUCCESSFUL`
- `409 MACHINE_OFFLINE`
- `409 MACHINE_UNAVAILABLE`
- `409 SLOT_NOT_AVAILABLE`
- `409 DUPLICATE_COMMAND`

---

## 11.2 Get Dispensing Status

### `GET /api/v1/orders/{orderId}/dispensing`

**Access:** Customer/order owner or authorized operational staff.

### Response

```json
{
  "success": true,
  "data": {
    "orderId": "order_001",
    "commandId": "cmd_001",
    "status": "DISPENSED",
    "executionStatus": "SUCCESS",
    "result": "SPRAY_COMPLETED",
    "completedAt": "2026-10-15T13:05:45Z"
  }
}
```

Possible dispensing statuses:

```text
PENDING
SENT
SUCCESS
FAILED
UNCERTAIN
EXPIRED
```

### Important rule

A timeout or missing response does **not** prove that spraying did not occur. The order must move to `REVIEW` and the execution status to `UNCERTAIN` when the result is uncertain and must not automatically issue a second spray command.

---

# 12. IoT Device Module

## 12.1 Heartbeat

### `POST /api/v1/devices/heartbeat`

**Access:** `KIOSK_DEVICE`

### Request

```json
{
  "machineId": "machine_001",
  "sentAt": "2026-10-15T13:05:00Z",
  "status": "ONLINE"
}
```

### Validation

- Device must be authenticated.
- `machineId` must belong to the authenticated device.
- Timestamp must be valid.
- Payload schema must be valid.

### Response `200 OK`

```json
{
  "success": true,
  "data": {
    "machineId": "machine_001",
    "status": "ONLINE",
    "lastSeenAt": "2026-10-15T13:05:00Z"
  }
}
```

### Errors

- `400 INVALID_DEVICE_PAYLOAD`
- `401 DEVICE_UNAUTHORIZED`
- `404 DEVICE_NOT_FOUND`

---

## 12.2 Device Event / Telemetry

### `POST /api/v1/devices/events`

**Access:** `KIOSK_DEVICE`

### Request

```json
{
  "machineId": "machine_001",
  "eventId": "evt_001",
  "eventType": "DISPENSING_RESULT",
  "commandId": "cmd_001",
  "slotId": "slot_001",
  "result": "SUCCESS",
  "errorCode": null,
  "occurredAt": "2026-10-15T13:05:45Z"
}
```

### Validation

- Device must be authenticated.
- `machineId` must match authenticated device.
- `eventId` must be unique/idempotent.
- `commandId` is required for dispensing-related events.
- Event type and payload must match the schema.
- Event must not modify another machine.

### Response `202 Accepted`

```json
{
  "success": true,
  "data": {
    "eventId": "evt_001",
    "accepted": true
  }
}
```

### Errors

- `400 INVALID_DEVICE_PAYLOAD`
- `401 DEVICE_UNAUTHORIZED`
- `404 MACHINE_NOT_FOUND`
- `409 DUPLICATE_EVENT`

---

# 13. Inventory and Refill Module

## 13.1 Get Inventory

### `GET /api/v1/inventory`

**Access:** `BRAND_ADMIN`, `INVENTORY_STAFF`

### Query

```text
?machineId=machine_001&slotId=slot_001&lowStock=true&page=0&size=20
```

### Response

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "machineId": "machine_001",
        "slotId": "slot_001",
        "productId": "prod_001",
        "capacityMl": "100.00",
        "currentVolumeMl": "18.00",
        "lowStockThresholdMl": "20.00",
        "status": "LOW_STOCK"
      }
    ]
  }
}
```

---

## 13.2 Record Refill

### `POST /api/v1/inventory/refills`

**Access:** `INVENTORY_STAFF`

### Request

```json
{
  "machineId": "machine_001",
  "slotId": "slot_001",
  "quantityAddedMl": "100.00",
  "note": "Refilled slot after product replenishment"
}
```

### Validation

- Machine and slot must exist, and the slot must belong to the specified machine.
- `quantityAddedMl` must be positive.
- `currentVolumeMl + quantityAddedMl` must not exceed `capacityMl`; otherwise reject the refill or require an explicitly authorized adjustment workflow.
- Required fields cannot be null.
- User must have inventory permission.
- The operation must be recorded with actor and timestamp.

### Response `201 Created`

```json
{
  "success": true,
  "data": {
    "refillId": "refill_001",
    "machineId": "machine_001",
    "slotId": "slot_001",
    "quantityAddedMl": "100.00",
    "currentVolumeMl": "118.00",
    "status": "AVAILABLE"
  },
  "message": "Refill recorded successfully"
}
```

### Errors

- `400 VALIDATION_ERROR`
- `403 FORBIDDEN`
- `404 SLOT_NOT_FOUND`
- `409 INVALID_SLOT_CONFIGURATION`

---

## 13.3 Inventory Adjustment

### `POST /api/v1/inventory/adjustments`

**Access:** `INVENTORY_STAFF`, authorized `BRAND_ADMIN`

### Request

```json
{
  "machineId": "machine_001",
  "slotId": "slot_001",
  "quantity": -5,
  "reason": "Manual stock correction"
}
```

### Validation

- Quantity must be non-zero.
- Reason is required.
- Machine/slot must exist and be in scope.
- Adjustment actor must be authorized.

### Response

`201 Created` with updated inventory and adjustment record.

### Errors

- `400 VALIDATION_ERROR`
- `403 FORBIDDEN`
- `404 SLOT_NOT_FOUND`

---

# 14. Alerts Module

## 14.1 List Alerts

### `GET /api/v1/alerts`

**Access:** `OPERATIONS_MANAGER`, `TECHNICIAN`, `INVENTORY_STAFF`

### Query

```text
?machineId=machine_001&severity=HIGH&status=OPEN&page=0&size=20
```

### Response

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": "alert_001",
        "machineId": "machine_001",
        "slotId": "slot_001",
        "type": "LOW_STOCK",
        "severity": "MEDIUM",
        "status": "OPEN",
        "description": "Estimated inventory is below threshold",
        "createdAt": "2026-10-15T12:30:00Z"
      }
    ]
  }
}
```

---

## 14.2 Update Alert

### `PATCH /api/v1/alerts/{alertId}`

**Access:**  `OPERATIONS_MANAGER`, `TECHNICIAN`, `INVENTORY_STAFF`

### Request

```json
{
  "status": "ACKNOWLEDGED",
  "note": "Technician has been notified"
}
```

### Validation

- Alert must exist.
- Alert must be inside the user's operational scope.
- Status transition must be valid.
- Note is required when required by the workflow.

### Errors

- `400 VALIDATION_ERROR`
- `403 TENANT_ACCESS_DENIED`
- `404 ALERT_NOT_FOUND`
- `409 INVALID_ALERT_STATE`

---

# 15. Maintenance Module

## 15.1 List Maintenance Tickets

### `GET /api/v1/maintenance`

**Access:** `OPERATIONS_MANAGER`, `TECHNICIAN`

### Query

```text
?machineId=machine_001&status=OPEN&page=0&size=20
```

---

## 15.2 Create Maintenance Ticket

### `POST /api/v1/maintenance`

**Access:** `OPERATIONS_MANAGER`

### Request

```json
{
  "machineId": "machine_001",
  "description": "Spray mechanism is not responding",
  "priority": "HIGH",
  "assigneeId": "usr_tech_001"
}
```

### Validation

- `machineId`: required and in scope.
- `description`: required and non-blank.
- `priority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.
- Assignee must have technician role if an assignee is supplied.

### Response `201 Created`

```json
{
  "success": true,
  "data": {
    "maintenanceId": "mnt_001",
    "machineId": "machine_001",
    "status": "OPEN",
    "priority": "HIGH",
    "assigneeId": "usr_tech_001"
  }
}
```

---

## 15.3 Get Maintenance Ticket

### `GET /api/v1/maintenance/{maintenanceId}`

**Access:** `OPERATIONS_MANAGER`, `TECHNICIAN`

Returns ticket details and maintenance history.

---

## 15.4 Update Maintenance Ticket

### `PATCH /api/v1/maintenance/{maintenanceId}`

**Access:** `OPERATIONS_MANAGER`, `TECHNICIAN`

### Request

```json
{
  "status": "RESOLVED",
  "result": "Replaced spray actuator",
  "note": "Diagnostic test passed"
}
```

### Validation

- Ticket must exist and be in scope.
- Status transition must follow the maintenance workflow.
- A technician can only update tickets assigned to them or within their authorized scope.
- Machine must pass required checks before returning to active service.
- Test spray is recorded separately from customer dispensing.

### Errors

- `400 VALIDATION_ERROR`
- `403 FORBIDDEN`
- `404 MAINTENANCE_NOT_FOUND`
- `409 INVALID_MAINTENANCE_STATE`

---

# 16. Dashboard and Reporting

## 16.1 Dashboard Summary

### `GET /api/v1/dashboard/summary`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`

### Query

```text
?tenantId=tenant_001&from=2026-10-01&to=2026-10-15
```

### Response `200 OK`

```json
{
  "success": true,
  "data": {
    "machines": {
      "total": 10,
      "online": 8,
      "offline": 2
    },
    "orders": {
      "pendingPayment": 3,
      "paid": 20,
      "completed": 18,
      "failed": 2
    },
    "dispensing": {
      "success": 18,
      "failed": 2,
      "reviewRequired": 0
    },
    "inventory": {
      "lowStockSlots": 4,
      "emptySlots": 1
    },
    "maintenance": {
      "open": 3
    }
  }
}
```

Tenant scope must be applied before calculating statistics.

---

# 17. Audit Log

## 17.1 List Audit Logs

### `GET /api/v1/audit-logs`

**Access:** `PLATFORM_SUPER_ADMIN`; additional access only if explicitly granted by the RBAC policy.

### Query

```text
?actorId=usr_001&action=DISPENSING&from=2026-10-01&to=2026-10-15&page=0&size=50
```

### Response

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": "audit_001",
        "occurredAt": "2026-10-15T13:05:45Z",
        "actor": "SYSTEM",
        "action": "DISPENSING_SUCCESS",
        "objectType": "ORDER",
        "objectId": "order_001",
        "result": "SUCCESS",
        "correlationId": "corr_001"
      }
    ]
  }
}
```

### Rules

- Audit logs are read-only through the API.
- Normal users cannot update/delete audit logs.
- Passwords, secrets and unnecessary sensitive data must never be logged.

---

# 18. Common HTTP Status Codes

| HTTP | Error Code | Meaning |
|---:|---|---|
| 200 | — | Request completed successfully |
| 201 | — | Resource created |
| 202 | — | Request accepted for asynchronous processing |
| 204 | — | Successful request with no response body |
| 400 | `VALIDATION_ERROR` | Invalid request data |
| 401 | `UNAUTHORIZED` | Missing/invalid authentication |
| 401 | `INVALID_CREDENTIALS` | Login credentials invalid |
| 403 | `FORBIDDEN` | Authenticated but not authorized |
| 403 | `TENANT_ACCESS_DENIED` | Resource is outside tenant scope |
| 404 | `RESOURCE_NOT_FOUND` | Requested resource does not exist |
| 409 | `RESOURCE_ALREADY_EXISTS` | Unique resource conflict |
| 409 | `MACHINE_OFFLINE` | Machine cannot accept a new order |
| 409 | `MACHINE_UNAVAILABLE` | Machine cannot currently operate |
| 409 | `SLOT_EMPTY` | Slot/cartridge has insufficient availability |
| 409 | `PRODUCT_UNAVAILABLE` | Product cannot be ordered |
| 409 | `PAYMENT_AMOUNT_MISMATCH` | Callback amount differs from order |
| 409 | `PAYMENT_NOT_CONFIRMED` | Payment has not been verified |
| 409 | `DISPENSING_ALREADY_SUCCESSFUL` | Order already has a successful spray |
| 409 | `DUPLICATE_COMMAND` | Command already processed |
| 409 | `INVALID_ALERT_STATE` | Invalid alert state transition |
| 409 | `INVALID_MAINTENANCE_STATE` | Invalid maintenance state transition |
| 409 | `DUPLICATE_EVENT` | Device event already received |
| 422 | `ORDER_CREATION_FAILED` | Business rule prevents order creation |
| 500 | `INTERNAL_ERROR` | Unexpected server error |
| 503 | `SERVICE_UNAVAILABLE` | Required service temporarily unavailable |

---

# 19. Validation and Business Rules

## 19.1 Tenant isolation

Every resource containing a brand/tenant relationship must be checked against the authenticated user's scope.

The backend must reject cross-tenant access even if the caller knows the resource ID.

## 19.2 Payment

Kiosk clients cannot mark orders paid. The mock callback is restricted to authorized administrators in the demo profile. Payment creation derives amount and currency from Order; callback validates association, amount, currency and gateway transaction identity. Repeated terminal callbacks are idempotent. TASK-024 publishes PaymentNotice without directly updating orders, creating commands or deducting inventory. TASK-025 must handle late payment and order transitions safely.

---

## 19.3 Dispensing

The dispensing flow must satisfy:

```text
Order created
    ↓
Payment verified
    ↓
Machine/slot rechecked
    ↓
Unique command created
    ↓
Command sent to correct device
    ↓
Device validates safety conditions
    ↓
Spray executed at most once
    ↓
Result received
    ↓
Order/inventory/audit updated
```

A sent command is not proof of a successful spray.

If the result is uncertain:

```text
REVIEW_REQUIRED
```

must be used and no automatic second spray may be generated.

## 19.4 Inventory

Customer inventory is reduced only after a successful dispensing result is confirmed.

Diagnostic/test spray must be recorded separately.

Inventory adjustments require a reason and actor.

## 19.5 Machine availability

A machine that is offline, under maintenance or in a critical-error state must not accept new customer orders.

---

# 20. State Definitions

## 20.1 Order

Recommended states:

```text
PENDING_PAYMENT
PAID
DISPENSING
DISPENSED
FAILED
EXPIRED
REFUNDED
REVIEW
```

## 20.2 Payment

Implemented PaymentStatus enum:

```text
PENDING
SUCCESS
FAILED
CANCELLED
EXPIRED
REFUNDED
```

Mock callbacks accept only SUCCESS and FAILED. Other enum values do not imply an implemented cancellation, expiration or refund endpoint.

---

## 20.3 Dispensing Command

```text
PENDING
SENT
ACKNOWLEDGED
SUCCESS
FAILED
REVIEW
EXPIRED
```

## 20.4 Machine

Recommended minimum states:

```text
ACTIVE
OFFLINE
MAINTENANCE
ERROR
```

## 20.5 Slot

Recommended minimum states:

```text
AVAILABLE
LOW_STOCK
EMPTY
DISABLED
ERROR
```

---

# 21. Core Payment-to-Dispensing Example

> Payment API below is implemented in TASK-024. The complete order-to-device workflow is an integration target, not a verified end-to-end result.

### Step 1 — Obtain order and order token

TASK-025 provides the order creation workflow. Assume an existing unexpired PENDING_PAYMENT order with numeric ID 10 and its issued token.

### Step 2 — Create payment attempt

```http
POST /api/v1/kiosk/orders/10/payments
X-Order-Token: <order-token>
```

Use the returned paymentRef, amount and currency in the mock callback.

### Step 3 — Authorized demo callback

```http
POST /api/v1/payments/mock/callback
Authorization: Bearer <admin-jwt>
Content-Type: application/json
```

```json
{
  "providerReference": "MOCK-example-reference",
  "orderId": 10,
  "amount": 15000.00,
  "currency": "VND",
  "status": "SUCCESS",
  "gatewayTransactionId": "GW-EXAMPLE-001"
}
```

PaymentService persists the payment and publishes PaymentNotice. Repeating a terminal callback does not publish another event.

### Steps 4–6 — Cross-module integration target

The order workflow consumes the verified payment notice, checks order eligibility and machine/slot safety, and coordinates a unique dispensing command. MQTT dispatch and device result processing follow the [MQTT message contract](../../iot/protocol/mqtt-message-contract.md). Only confirmed successful dispensing permits inventory deduction and order completion. An uncertain result requires REVIEW, not an automatic second spray.

---

# 22. MQTT / REST Boundary

REST is the external application API between Kiosk/Admin Portal and Backend.

MQTT is the device communication channel and is not exposed directly to the customer frontend.

Recommended MQTT topics from the architecture:

```text
scentstation/{machineId}/status
scentstation/{machineId}/command
scentstation/{machineId}/event
```

Every dispensing command must contain at minimum:

```text
commandId
orderId
machineId
slotId
expiresAt
```

The device/gateway must reject expired commands, wrong-device commands, unsafe commands and duplicate commands.

---

# 23. API-to-SRS Traceability

| API Area | SRS Requirement |
|---|---|
| `/auth/*` | SRS-AUTH-001, SRS-AUTH-002 |
| `/tenants/*` | SRS-BRAND-001 |
| `/products/*` | SRS-PROD-001 |
| `/machines/*` | SRS-MACH-001, SRS-MACH-002 |
| `/kiosks/{machineId}/products` | SRS-ORDER-001 |
| `/orders/*` | SRS-ORDER-001 |
| `/payments/*`, `/kiosk/orders/{orderId}/payments` | SRS-PAY-001 |
| `/orders/{orderId}/dispensing` | SRS-DISP-001, SRS-DISP-002 |
| `/devices/heartbeat` | SRS-IOT-001 |
| `/devices/events` | SRS-IOT-002 |
| `/inventory/*` | SRS-INV-001, SRS-INV-002, SRS-INV-003 |
| `/alerts/*` | SRS-OPS-001 |
| `/maintenance/*` | SRS-MAINT-001 |
| `/dashboard/*` | SRS-REPORT-001 |
| `/audit-logs` | SRS-AUDIT-001 |

---

# 24. ERD Synchronization Checklist

Before the API contract is marked final, TASK-005 must be reviewed against TASK-004 for:

- [ ] Exact table/entity names.
- [ ] Exact PK/FK names.
- [ ] Identifier type and format.
- [ ] `tenant_id` ownership and tenant isolation.
- [ ] Product-to-slot relationship.
- [ ] `machines` to `machine_slots` and `products` to `machine_slots` relationships; no cartridge entity is assumed.
- [ ] Order-to-machine/slot/product relationship.
- [ ] Order price snapshot fields.
- [ ] Payment-to-order relationship.
- [ ] Dispense command-to-order/machine/slot relationship.
- [ ] Dispense result-to-command relationship.
- [ ] Inventory/refill/adjustment history.
- [ ] Alert and maintenance relationships.
- [ ] Audit log fields.
- [ ] Enum/status values.
- [ ] Unique constraints needed for idempotency.

---

# 25. TASK-006 Synchronization Checklist

The API contract must use the same terminology and state transitions as the payment/dispensing sequence diagrams.

In particular:

1. `POST /orders` creates `PENDING_PAYMENT`.
2. Payment callback changes payment state after verification; the order workflow consumes PaymentNotice separately.
3. Successful payment starts the controlled dispensing workflow.
4. A unique `commandId` is generated.
5. MQTT command targets exactly one machine and slot.
6. ACK and result are correlated using `commandId`.
7. Duplicate callback/command/event handling is idempotent.
8. Timeout or uncertain result becomes `REVIEW`.
9. No automatic second spray is triggered for an uncertain result.
10. Inventory is updated only after confirmed successful customer dispensing.

---

# 26. Open Decisions for Team Review

The following points should be confirmed with the ERD/API/backend members before implementation:

1. Final identifier type: UUID, numeric ID, or another opaque ID.
2. Final authentication mechanism: JWT/session and refresh-token policy.
3. Exact RBAC permission names.
4. Exact order/payment/dispensing enum values.
5. Exact database field names.
6. Payment provider/simulator payload and signature scheme.
7. Device authentication mechanism.
8. Whether public kiosk requests require a kiosk/device identifier or session token.
9. Pagination and filtering standard.
10. Exact money representation and currency policy.
11. Whether product deletion is always soft-delete/deactivation.
12. Exact MQTT payload schema and REST-to-MQTT responsibility boundary.

These decisions should be recorded in the relevant GitHub Issue before the API is considered final.

---

# 27. Acceptance Checklist — TASK-005

- [x] API prefix standardized to `/api/v1`.
- [ ] Endpoints grouped by functional module.
- [ ] HTTP method defined.
- [ ] Access control/role defined.
- [ ] Request examples provided.
- [ ] Response examples provided.
- [ ] Validation rules provided.
- [ ] Error codes and HTTP status codes provided.
- [ ] Payment-to-dispensing flow documented.
- [ ] Idempotency rules documented.
- [ ] Tenant isolation documented.
- [ ] Inventory update rule documented.
- [ ] TASK-004 synchronization points documented.
- [ ] TASK-006 synchronization points documented.
- [ ] Final ERD field names reviewed and synchronized.
- [ ] Team review completed.
- [ ] API contract approved before backend implementation.


---

# 28. Reconciliation Notes and Additional MVP Endpoints (v0.2)

This section resolves remaining contract gaps against the current TASK-004 Data Dictionary proposal. If earlier draft examples conflict with this section, use this section as the proposed canonical contract. Implemented module contracts (including Section 10 for TASK-024) take precedence over draft conventions. This document is still a draft; do not treat it as an implementation guarantee.

## 28.1 Canonical entity and field mapping

| API concept | TASK-004 entity/field | Canonical API field | Decision |
|---|---|---|---|
| Brand/account owning data | `tenants` | `tenantId` | Use tenant terminology in API and database. A tenant may represent a perfume brand/company. |
| Product price | `products.price` | `price` | JSON decimal string, e.g. `"15000.00"`. |
| Spray volume | `products.volume_per_spray_ml` | `volumePerSprayMl` | JSON decimal string, unit ml. |
| Fragrance notes | `products.fragrance_notes` | `fragranceNotes` | String or array needs a team decision; DB column is TEXT, so canonical write format is a string unless a JSON conversion is explicitly agreed. |
| Machine connection | `machines.connection_status` | `connectionStatus` | `ONLINE` or `OFFLINE`. |
| Machine operation | `machines.operational_status` | `operationalStatus` | `ACTIVE`, `MAINTENANCE`, `DISABLED`, `ERROR`. |
| Slot volume | `machine_slots.current_volume_ml` | `currentVolumeMl` | Decimal string in ml. |
| Slot threshold | `machine_slots.low_stock_threshold_ml` | `lowStockThresholdMl` | Decimal string in ml. |
| Slot state | `machine_slots.status` | `status` | `AVAILABLE`, `LOW_STOCK`, `EMPTY`, `DISABLED`, `ERROR`. |
| Order completed successfully | `orders.status` | `DISPENSED` | Do not use `SUCCESS` as an order state. `SUCCESS` belongs to payment/execution result. |
| Uncertain physical result | `orders.status` + `dispense_executions.execution_status` | `REVIEW` + `UNCERTAIN` | Do not automatically retry a spray. |
| Payment attempts | `payments` (1:N order) | `payments[]` | Keep attempts/history; do not assume exactly one payment row per order. |
| Diagnostic spray | `dispense_commands.command_type` | `DIAGNOSTIC` | No customer order required; technician authorization and audit required. |

## 28.2 Idempotency and decimal conventions

For `POST /orders`, `POST /inventory/refills`, `POST /inventory/adjustments`, and internal dispense-command creation, clients/services must supply or derive an `Idempotency-Key` unique to one logical operation. Reusing the same key with the same request returns the original result; reusing it with a different payload returns `409 IDEMPOTENCY_KEY_REUSED`. This mechanism supplements but does not replace the unique command token and device-side duplicate-command protection.

For draft modules, money and measured volumes are proposed as decimal strings in JSON. Implemented Payment uses BigDecimal JSON numbers and does not require an Idempotency-Key header; see Section 10. Examples: `"price": "15000.00"`, `"amount": "15000.00"`, `"volumePerSprayMl": "0.10"`. The backend stores values using MySQL DECIMAL fields and must not use binary floating point for monetary calculations.

## 28.3 List orders

### `GET /api/v1/orders`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`; tenant scope is enforced server-side.

**Query:** `?tenantId=tenant_001&machineId=machine_001&status=PAID&page=0&size=20&sort=createdAt,desc`

**Response `200 OK`:** paginated `items`, each containing `orderId`, `orderCode`, `tenantId`, `machineId`, `slotId`, `productId`, `productNameSnapshot`, `unitPrice`, `currency`, `status`, `expiresAt`, `createdAt`, and nullable `completedAt`.

**Errors:** `401 UNAUTHORIZED`, `403 TENANT_ACCESS_DENIED`, `400 VALIDATION_ERROR`.

## 28.4 Create a payment attempt — implemented TASK-024

`POST /api/v1/kiosk/orders/{orderId}/payments` with `X-Order-Token`, no body. HTTP 201 raw PaymentResponse. Existing pending attempt is reused. See Section 10.1 for the complete contract.

## 28.5 List payment attempts — implemented TASK-024

`GET /api/v1/kiosk/orders/{orderId}/payments?status=SUCCESS` with `X-Order-Token`; optional status filter. Management queries use `GET /api/v1/payments` and `GET /api/v1/payments/{id}` with Bearer JWT. See Sections 10.2–10.3.

---

## 28.6 Cancel an unpaid order

### `POST /api/v1/orders/{orderId}/cancel`

**Access:** order owner/kiosk session or authorized staff.

Allowed only before confirmed payment and before dispensing command dispatch. A paid order must follow the refund/review policy; it must not be silently cancelled.

**Response:** `200 OK` with updated order status `EXPIRED` or the team's separately approved cancellation state. Because the current `orders` enum does not include `CANCELLED`, this draft proposes `EXPIRED` for an unpaid order that is intentionally closed. This is a provisional mapping and requires team approval; do not implement until approved.

**Errors:** `403 ORDER_ACCESS_DENIED`, `404 ORDER_NOT_FOUND`, `409 ORDER_ALREADY_PAID`, `409 DISPENSING_ALREADY_STARTED`.

## 28.7 Diagnostic spray

### `POST /api/v1/machines/{machineId}/diagnostic-sprays`

**Access:** `TECHNICIAN` or `OPERATIONS_MANAGER` with explicit diagnostic permission. Require `Idempotency-Key` and record an audit event.

**Request:**

```json
{
  "slotId": "slot_001",
  "volumeMl": "0.10",
  "reason": "Post-refill nozzle test"
}
```

**Response `202 Accepted`:** returns `commandId`, `commandType: "DIAGNOSTIC"`, `machineId`, `slotId`, `status: "PENDING"`, and `expiresAt`.

A diagnostic command has `orderId: null`, must be explicitly typed `DIAGNOSTIC`, and its inventory transaction must be recorded as `DIAGNOSTIC_SPRAY`, not `DISPENSE_SALE`. Apply the same machine/slot safety and duplicate-command controls as customer sprays.

**Errors:** `401 UNAUTHORIZED`, `403 FORBIDDEN`, `404 MACHINE_NOT_FOUND`, `404 SLOT_NOT_FOUND`, `409 MACHINE_UNAVAILABLE`, `409 SLOT_NOT_AVAILABLE`, `409 IDEMPOTENCY_KEY_REUSED`.

## 28.8 Get inventory transaction history

### `GET /api/v1/inventory/transactions`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`, `INVENTORY_STAFF`; tenant scope enforced.

**Query:** `?slotId=slot_001&type=REFILL&from=2026-10-01T00:00:00Z&to=2026-10-22T23:59:59Z&page=0&size=20`.

**Response:** paginated transactions with `transactionId`, `slotId`, `transactionType`, `quantityMl`, `orderId` (nullable), `executionId` (nullable), `refillId` (nullable), `performedByUserId` (nullable), `createdAt`, and `note` if supported by the final dictionary.

Inventory is reduced for customer sales only after confirmed successful dispensing. Diagnostic spray, refill, adjustment, removal, and disposal must remain separately identifiable in the ledger.

## 28.9 Sensor readings

### `GET /api/v1/machines/{machineId}/sensor-readings`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`, `TECHNICIAN` in scope.

**Query:** `?slotId=slot_001&from=<ISO-8601>&to=<ISO-8601>&page=0&size=50`.

Returns readings from `sensor_readings` with `readingId`, `machineId`, nullable `slotId`, `sensorType`, `value`, `unit`, and `recordedAt`. Exact measurement fields must match TASK-004 before implementation.

**Errors:** `401 UNAUTHORIZED`, `403 TENANT_ACCESS_DENIED`, `404 MACHINE_NOT_FOUND`, `400 VALIDATION_ERROR`.

## 28.10 Notifications

### `GET /api/v1/notifications`

**Access:** authenticated user; only that user's notifications and permitted tenant scope.

**Query:** `?status=UNREAD&page=0&size=20`.

Returns `notificationId`, `type`, `title`, `message`, `referenceType`, `referenceId`, `status`, and `createdAt`. Exact notification status enum must be approved with TASK-004.

### `PATCH /api/v1/notifications/{notificationId}`

**Access:** notification owner only.

**Request:** `{"status":"READ"}`.

**Errors:** `401 UNAUTHORIZED`, `403 NOTIFICATION_ACCESS_DENIED`, `404 NOTIFICATION_NOT_FOUND`, `400 VALIDATION_ERROR`.

## 28.11 Tenant and location APIs

Tenant management endpoints use `/api/v1/tenants` and fields matching `tenants` (`name`, `code`, `status`). Tenant creation is restricted to `PLATFORM_SUPER_ADMIN`; update also permits Brand Admin in own tenant.

### `GET /api/v1/locations`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER`; scope enforced.

**Query:** `?tenantId=tenant_001&status=ACTIVE&page=0&size=20`.

Returns `locationId`, `tenantId`, `name`, `address`, `description`, `status`, `createdAt`, and `updatedAt`.

### `POST /api/v1/locations`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN` within tenant scope.

**Request:** `{"tenantId":"tenant_001","name":"Store A","address":"Example address","description":"Optional"}`.

**Response:** `201 Created` with the new location. Validate that caller can manage `tenantId`, `name` and `address` are non-blank, and status defaults to `ACTIVE`.

### `PATCH /api/v1/locations/{locationId}`

**Access:** `PLATFORM_SUPER_ADMIN`, `BRAND_ADMIN`, `OPERATIONS_MANAGER` within scope. Partial update of `name`, `address`, `description`, and/or `status`.

**Errors:** `401 UNAUTHORIZED`, `403 TENANT_ACCESS_DENIED`, `404 LOCATION_NOT_FOUND`, `400 VALIDATION_ERROR`.

## 28.12 User and role management — implemented Sprint 4

| Method | Route | Access | Success |
|---|---|---|---|
| GET | /api/v1/users | Platform global / Brand own | 200 array |
| GET | /api/v1/users/{id} | Platform global / Brand own | 200 DTO |
| POST | /api/v1/users | Platform / Brand scoped | 201 DTO |
| PUT | /api/v1/users/{id} | Platform / Brand scoped | 200 DTO |
| PATCH | /api/v1/users/{id}/status?status=LOCKED | Platform / Brand scoped | 200 DTO |

POST example (Platform):
```json
{"tenantId":1,"username":"ops01","email":"ops@example.com","fullName":"Operations User","password":"<test-password>","roleCode":"OPERATIONS_MANAGER"}
```
PUT body: `{"fullName":"Updated User","email":"updated@example.com"}`. Response raw UserResponse: id, username, email, fullName, status, tenantId, tenantCode, roles (array), createdAt, updatedAt. No passwordHash. No pagination or role update endpoint. GET /roles is planned, not implemented by supplied controllers.

## 28.13 Device command acknowledgement and event processing

MQTT is the primary device channel per TASK-002. REST device event endpoints are testing/fallback interfaces only unless the team explicitly decides otherwise. The backend consumes device events and updates `dispense_executions` idempotently.

A dispensing result event must include `eventId`, `eventType`, `commandId`, `machineId`, `slotId`, `result`, `recordedAt`, and optional `errorCode`/telemetry. The backend verifies the command belongs to that machine and slot, rejects duplicate or misdirected events, and does not accept a device-originated event as proof of payment. `SUCCESS` is accepted only from the authenticated device channel after actual hardware confirmation.

## 28.14 Order/payment/dispensing state mapping

> Target cross-module workflow. TASK-024 implements payment creation and callback state changes only; order transitions, expiration/refund handling, command dispatch and inventory updates require separate integration verification.

| Event | `orders.status` | `payments.status` | `dispense_commands.status` / execution |
|---|---|---|---|
| Order created | `PENDING_PAYMENT` | `PENDING` after payment attempt created | No command |
| Verified payment success | `PAID` | `SUCCESS` | Command created after safety re-check |
| Command dispatched | `DISPENSING` | `SUCCESS` | `SENT` |
| Spray confirmed | `DISPENSED` | `SUCCESS` | Execution `SUCCESS` |
| Device confirms failure | `FAILED` or approved recovery state | `SUCCESS` pending refund/review policy | Execution `FAILED` |
| Result uncertain/timeout | `REVIEW` | `SUCCESS` | Execution `UNCERTAIN`; never auto-retry |
| Unpaid order expires | `EXPIRED` | `EXPIRED` if attempt exists | No command |
| Refund confirmed | `REFUNDED` | `REFUNDED` | Existing execution retained for audit |

Payment success does not automatically imply spray success. If dispensing fails or is uncertain, refund/compensation policy must be defined by the team and reflected in TASK-006.

## 28.15 Corrected endpoint inventory

The following endpoint groups are included in this contract proposal. A module does not need CRUD for every database table; endpoints should exist only where required by MVP use cases.

| Area | Required routes |
|---|---|
| Authentication | `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET /auth/me` |
| Tenants | `GET/POST /tenants`, `GET/PATCH /tenants/{tenantId}` |
| Users/roles | `GET/POST /users`, `PATCH /users/{userId}`, `GET /roles` |
| Locations | `GET/POST /locations`, `PATCH /locations/{locationId}` |
| Products | `GET/POST /products`, `GET/PATCH /products/{productId}`, deactivate via `PATCH status=INACTIVE` preferred |
| Machines/slots | `GET/POST /machines`, `GET/PATCH /machines/{machineId}`, `GET/POST /machines/{machineId}/slots`, `GET/PUT/PATCH/DELETE /machine-slots/{id}` |
| Kiosk/order | `GET /kiosks/{machineId}/products`, `POST /orders`, `GET /orders`, `GET /orders/{orderId}`, `POST /orders/{orderId}/cancel` |
| Payments | provider callback, `GET /orders/{orderId}/payments` |
| Dispensing | Internal customer command flow, `GET /orders/{orderId}/dispensing`, diagnostic spray, authenticated MQTT result events |
| IoT | MQTT heartbeat/status/event primary; REST heartbeat/event only fallback/testing |
| Inventory | `GET /inventory`, `POST /inventory/refills`, `POST /inventory/adjustments`, `GET /inventory/transactions` |
| Alerts/maintenance | Existing alert and maintenance routes; maintenance logs should be recorded as part of ticket workflow |
| Telemetry | `GET /machines/{machineId}/sensor-readings` |
| Reporting/audit | `GET /dashboard/summary`, `GET /audit-logs` |
| Notifications | `GET /notifications`, `PATCH /notifications/{notificationId}` |

## 28.16 Team decisions still required

- [ ] Approve whether “brand” is exactly represented by `tenants` in the current model.
- [ ] Confirm `fragranceNotes` API type: plain string to match DB TEXT, or an explicit structured JSON model.
- [ ] Confirm whether `orders.status` includes `CANCELLED`; current dictionary proposal does not, so this draft maps unpaid user cancellation to `EXPIRED` pending approval.
- [ ] Confirm refund and failed-dispense compensation policy.
- [ ] Confirm production payment provider and signature protocol; TASK-024 mock protocol is documented in Section 10.
- [ ] Confirm exact `sensor_readings` fields and notification status enum against TASK-004.
- [ ] Confirm tenant-scoped user administration permissions.
- [ ] Confirm whether IDs are numeric strings in API responses and whether examples should use `ord_001`-style labels only as illustrative aliases.
- [ ] Review all endpoint access rules with TASK-003 Use Case and TASK-006 Sequence diagrams.
- [ ] Approve final contract before backend implementation.

## 28.17 Revised acceptance checklist

- [x] API prefix `/api/v1` and JSON conventions documented.
- [x] Canonical role codes listed for human roles.
- [x] Tenant terminology normalized to `tenants`; team confirmation still required.
- [x] Product price/volume/fragrance field mapping documented.
- [x] Machine connection and operational states separated.
- [x] Inventory examples use `machine_slots` fields; verify against the approved TASK-004 schema.
- [x] Order, payment and execution states separated.
- [x] Idempotency, payment verification and no-auto-retry safety rules documented.
- [x] Missing MVP endpoint proposals added.
- [ ] All endpoint examples and status enums verified end-to-end against TASK-004 and TASK-006.
- [ ] TASK-004 ERD/Data Dictionary approved and frozen.
- [ ] TASK-003/TASK-006 consistency review completed.
- [ ] Team approval recorded on GitHub Issue/PR.


# Đặc tả triển khai đã đối chiếu — quản lý danh mục và thiết bị

Phần này ưu tiên khi ví dụ thiết kế trước đó khác với API hiện hành. Các module chưa có controller tương ứng vẫn là thiết kế, không phải API đã xác nhận chạy.

## Location & Product Management

## Implemented routes

| Method | Route | Description |
|---|---|---|
| GET | `/api/v1/locations` | List locations; optional `status`, `name`, `tenantId` |
| GET | `/api/v1/locations/{id}` | Location detail |
| POST | `/api/v1/locations` | Create location |
| PUT | `/api/v1/locations/{id}` | Update name, address, description |
| DELETE | `/api/v1/locations/{id}` | Soft-delete (`status=INACTIVE`) |
| GET | `/api/v1/products` | List products; optional `status`, `name`, `tenantId` |
| GET | `/api/v1/products/{id}` | Product detail |
| POST | `/api/v1/products` | Create product |
| PUT | `/api/v1/products/{id}` | Update product details (SKU and tenant are immutable) |
| DELETE | `/api/v1/products/{id}` | Soft-delete (`status=INACTIVE`) |

## Authorization and tenant scope

- `PLATFORM_SUPER_ADMIN`: can read/manage all tenants. When creating a Location or Product, `tenantId` is required in the body.
- `BRAND_ADMIN`: can read/manage only the tenant ID embedded in the authenticated JWT principal. A body `tenantId` is ignored; a query `tenantId` that differs from the caller tenant is rejected as not found.
- `OPERATIONS_MANAGER`, `TECHNICIAN`, and `INVENTORY_STAFF`: denied by default. The repository currently has no per-user permission/permission-grant model, so this task does not invent grants for those roles. Extend the service checks only after the team defines the permission source.
- Tenant scope checks are repeated in the service layer; controller annotations are an additional RBAC boundary.

## Delete protection

- A Location cannot be deactivated while any Machine references it through `machines.location_id`.
- A Product cannot be deactivated while any Machine Slot references it through `machine_slots.product_id`.
- Product rows are never physically deleted. Order history keeps its product foreign-key reference and snapshots; setting the product to `INACTIVE` preserves that history.

## Request examples

Brand Admin creates a Location:

```json
{
  "name": "District 1 Store",
  "address": "123 Nguyen Hue, District 1, Ho Chi Minh City",
  "description": "Retail location"
}
```

Platform Super Admin creates a Product (tenantId is required for this role):

```json
{
  "tenantId": 1,
  "sku": "ROSE-001",
  "name": "Rose Eau de Parfum",
  "description": "Floral fragrance",
  "fragranceNotes": "Rose, musk, vanilla",
  "imageUrl": "https://example.com/rose.jpg",
  "price": 150000.00,
  "volumePerSprayMl": 0.10
}
```


## Machine Management

## Implemented routes

| Method | Route | Description |
|---|---|---|
| GET | `/api/v1/machines` | List machines; optional `connectionStatus`, `operationalStatus`, `locationId`, `tenantId` |
| GET | `/api/v1/machines/{id}` | Machine detail including nested Location info |
| POST | `/api/v1/machines` | Register a new machine (defaults: `connectionStatus=OFFLINE`, `operationalStatus=ACTIVE`) |
| PUT | `/api/v1/machines/{id}` | Update `machineCode`, `serialNumber`, `deviceIdentity`, `locationId`, `firmwareVersion` |
| DELETE | `/api/v1/machines/{id}` | Soft-delete (`operationalStatus=DISABLED`) |
| PATCH | `/api/v1/machines/{id}/status?status=MAINTENANCE` | Update `operationalStatus` independently (`ACTIVE`, `MAINTENANCE`, `DISABLED`, `ERROR`) |
| PATCH | `/api/v1/machines/{id}/connection-status?status=OFFLINE` | Update `connectionStatus` independently (`ONLINE`, `OFFLINE`) |

### RBAC và quy tắc nghiệp vụ (đã triển khai)

| Thao tác | PLATFORM_SUPER_ADMIN | BRAND_ADMIN | OPERATIONS_MANAGER | TECHNICIAN | INVENTORY_STAFF |
|---|---|---|---|---|---|---|
| GET list/detail | Global | Own | Own | Own | 403 |
| POST / PUT / DELETE | Global | Own | 403 | 403 | 403 |
| PATCH operational status | Global | Own | Own, giới hạn | Own, giới hạn | 403 |
| PATCH connection OFFLINE | Global | 403 | 403 | Own | 403 |
| PATCH connection ONLINE | 403 | 403 | 403 | 403 | 403 |

- Global: toàn hệ thống; Own: tenant của principal. Controller kiểm tra role; Service kiểm tra lại role và phạm vi dữ liệu.
- OPS/TECH không được đặt DISABLED hoặc thay đổi operational status của máy đã DISABLED. Admin có thể kích hoạt lại máy.
- ONLINE không được thiết lập thủ công, kể cả PLATFORM_SUPER_ADMIN; cần xác nhận thiết bị trong luồng IoT tương lai. PATCH OFFLINE không sửa operationalStatus hay lastPingAt.
- Tạo máy luôn OFFLINE; yêu cầu ONLINE bị từ chối 400. Operational mặc định ACTIVE; hai trạng thái độc lập.
- Tenant admin không được tạo máy cho tenant khác (403); truy vấn máy/tenant khác trả 404. Platform phải cung cấp tenantId khi tạo; tenant phải ACTIVE. Location tùy chọn, nếu có phải ACTIVE và cùng tenant. Platform chọn location sai tenant: 400; tenant user chọn location ngoài scope: 404.
- machineCode, serialNumber, deviceIdentity duy nhất toàn hệ thống; trùng hoặc vi phạm ràng buộc khi saveAndFlush trả 409. PUT chỉ sửa trường khác null, không đổi tenant hoặc trạng thái; locationId null không gỡ location. DELETE chỉ đặt DISABLED, không xóa bản ghi.


## TASK-021 — Trạng thái xác minh contract Sprint 4

Mốc cuối TASK-021 bổ sung POST tenants/users và bỏ public register. Regression 341/341 PASS gồm 39 integration tests. Đối chiếu từng API với các test được liệt kê trong test-report.md; kết quả không thay thế bằng chứng HTTP/Postman cho toàn bộ contract.

## TASK-021 — Chính sách cấp tài khoản (27/11/2026)

Thay đổi phạm vi TASK-014/015: không tự đăng ký công khai; `RegisterRequest` đã xóa, `/api/v1/auth/register` không có controller và không còn public. Platform Super Admin được khởi tạo ngoài API cấp tài khoản. Platform Super Admin tạo tenant và cấp Brand Admin hoặc nhân viên cho tenant ACTIVE; Brand Admin chỉ cấp Operations Manager, Technician, Inventory Staff trong tenant của mình. Không role nào được tạo Platform Super Admin qua API. Login vẫn public, JWT bắt buộc cho API quản lý. Đây là thay đổi yêu cầu cần được nhóm xác nhận khi nghiệm thu, không phải hoàn thành Register theo issue cũ.

- `POST /api/v1/tenants`: name bắt buộc tối đa 150, code bắt buộc tối đa 50, chỉ chữ ASCII, số, `_`, `-`; trim name, uppercase code (Locale.ROOT); code duy nhất; ACTIVE mặc định; saveAndFlush, lỗi constraint 409.
- `POST /api/v1/users`: username 3–100 ký tự ASCII chữ/số/`_.-`, email hợp lệ tối đa 255, fullName tối đa 150, password 8–72 ký tự và tối đa 72 byte UTF-8, roleCode bắt buộc tối đa 50. Username/email trim và lowercase, role uppercase, fullName trim. Platform phải truyền tenantId; Brand Admin lấy tenant từ principal, tenantId khác bị 403. Tenant không tồn tại 404, INACTIVE 409. Username/email trùng 409; role không hợp lệ 400, role hợp lệ nhưng thiếu trong DB 404. BCrypt encode trước saveAndFlush; gán đúng một role từ DB, ACTIVE mặc định; lỗi constraint 409. Response không có passwordHash.
- GET user/tenant: Platform toàn hệ thống, Brand Admin trong tenant; ngoài scope 404. PUT user chỉ fullName/email; PATCH status ACTIVE/LOCKED/INACTIVE; Brand Admin không sửa tài khoản quản trị, không tự khóa/vô hiệu hóa. PUT tenant cập nhật name/code, Brand Admin chỉ tenant mình. Không có API đổi role hay xóa tenant trong phạm vi này.
