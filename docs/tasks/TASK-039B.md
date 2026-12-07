# TASK-039B — Audit Log

## 1. Mục tiêu & Phạm vi
Module nhật ký quản trị (`audit_logs`) ghi nhận ai đã thực hiện thao tác quản trị nào, vào lúc nào, trên tài nguyên nào và thuộc tenant nào; cung cấp API truy vấn phân trang/lọc an toàn và chỉ cho phép **append-only** ở tầng nghiệp vụ/API.

- **Các action bắt buộc đã tích hợp:**
  - `CREATE_USER` (`entityType = USER`): tích hợp trong `UserService.createUser(...)`
  - `CHANGE_USER_STATUS` (`entityType = USER`): tích hợp trong `UserService.updateUserStatus(...)`
  - `REFILL_SLOT` (`entityType = MACHINE_SLOT`): tích hợp trong `RefillService.createRefill(...)`
- **Ngoài phạm vi (không triển khai):** Dashboard/Reporting (`039A`), thay đổi logic bảo trì (`038`), ghi log mọi HTTP request/heartbeat/telemetry, hay SIEM.
- **Hành động quản trị bổ sung:** Hiện tại chỉ kích hoạt 3 action bắt buộc theo baseline; có thể mở rộng thêm action mới thông qua `AuditAction` + whitelist trong `AuditLogService` sau khi thống nhất với Lead.

---

## 2. Database & Mapping
Ánh xạ trực tiếp bảng `audit_logs` trong `database/schema.sql` (không tạo bảng hay migration trùng):

| Cột | Trường trong `AuditLog` | Ghi chú |
|---|---|---|
| `id` | `id` | PK tự tăng |
| `tenant_id` | `tenantId` | `NULL` cho đối tượng global; với user/slot lấy từ đối tượng nghiệp vụ |
| `user_id` | `userId` | Actor từ `CurrentUserService` (trả ra API là `actorUserId`) |
| `action` | `action` | `CREATE_USER`, `CHANGE_USER_STATUS`, `REFILL_SLOT` |
| `entity_type` | `entityType` | `USER`, `MACHINE_SLOT` |
| `entity_id` | `entityId` | ID đối tượng đích |
| `old_values` | `oldValues` | JSON snapshot trước thay đổi (đã whitelist) |
| `new_values` | `newValues` | JSON snapshot sau thay đổi (đã whitelist) |
| `ip_address` | `ipAddress` | Optional (`<= 45` ký tự) |
| `user_agent` | `userAgent` | Optional (`<= 500` ký tự) |
| `created_at` | `createdAt` | Timestamp UTC mặc định |

---

## 3. Whitelist Snapshot, Transaction & Bảo mật

### Whitelist theo từng Action
| Action | `oldValues` | `newValues` |
|---|---|---|
| `CREATE_USER` | `null` | `userId`, `status`, `roleIds` |
| `CHANGE_USER_STATUS` | `status` | `status` |
| `REFILL_SLOT` | `volumeMl` | `volumeMl`, `addedMl`, `machineId`, `refillId` |

- **Chống lộ dữ liệu nhạy cảm:** `AuditLogService` áp dụng whitelist từng action và danh sách từ khóa cấm (`password`, `passwordHash`, `jwt`, `token`, `secret`, `apiSecret`, `authorization`, `credentials`, `rawBody`, `email`, ...). Không serialize trực tiếp Entity hay raw request body.
- **Transaction nhất quán:** `AuditLogService` dùng `Propagation.REQUIRED` (chung transaction với `UserService` / `RefillService`, không dùng `REQUIRES_NEW` cho log thành công). Nếu nghiệp vụ rollback hoặc ghi audit thất bại thì toàn bộ giao dịch rollback.
- **No-op & Idempotency:** `UserService.updateUserStatus(...)` trả về sớm khi trạng thái không đổi nên không ghi log trùng; hai giao dịch refill hợp lệ khác `refillId` đều được ghi nhận độc lập.
- **Append-only:** `AuditLogController` chỉ mở `GET`, không có endpoint `POST`, `PUT`, `PATCH`, `DELETE`.

---

## 4. RBAC & Tenant Isolation
- `PLATFORM_SUPER_ADMIN`: xem log toàn hệ thống (bao gồm log global `tenantId = null`) và có thể lọc theo `tenantId`.
- `BRAND_ADMIN`: chỉ xem được log thuộc `tenantId` của mình; log global (`tenantId = null`) hoặc log tenant khác đều bị chặn (`403 Forbidden`) ở cả list và detail `/{id}`.
- `OPERATIONS_MANAGER`, `TECHNICIAN`, `INVENTORY_STAFF`: không có quyền đọc Audit Log (`403 Forbidden`); thao tác refill của `INVENTORY_STAFF` vẫn tự động ghi nhận audit ở tầng service.
- Chưa xác thực: `401 Unauthorized`.

---

## 5. API Contract & Request/Response Mẫu

### 5.1 Danh sách Audit Log (phân trang & lọc)
`GET /api/v1/audit-logs`

Query params hỗ trợ:
- `tenantId` (chỉ `PLATFORM_SUPER_ADMIN`), `actorUserId`, `action`, `entityType`, `entityId`
- `from`, `to` (ISO-8601 UTC, khoảng nửa mở `[from, to)`, yêu cầu `from < to`)
- `page` (mặc định `0`), `size` (mặc định `20`, tối đa `100`), `sort` (whitelist: `createdAt`, `id`, `action`, `entityType`; mặc định `createdAt DESC, id DESC`)

**Ví dụ Request:**
```http
GET /api/v1/audit-logs?action=CHANGE_USER_STATUS&page=0&size=20
Authorization: Bearer <admin-jwt-token>
```

**Response `200 OK`:**
```json
{
  "success": true,
  "message": "Audit logs retrieved successfully",
  "data": {
    "content": [
      {
        "id": 101,
        "tenantId": 1,
        "actorUserId": 5,
        "action": "CHANGE_USER_STATUS",
        "entityType": "USER",
        "entityId": 18,
        "oldValues": {
          "status": "ACTIVE"
        },
        "newValues": {
          "status": "INACTIVE"
        },
        "createdAt": "2026-12-06T01:00:00"
      }
    ],
    "number": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
  },
  "errors": {},
  "timestamp": "2026-12-06T01:05:00"
}
```

### 5.2 Chi tiết Audit Log
`GET /api/v1/audit-logs/{id}`

**Response `200 OK`:**
```json
{
  "success": true,
  "message": "Audit log retrieved successfully",
  "data": {
    "id": 101,
    "tenantId": 1,
    "actorUserId": 5,
    "action": "CHANGE_USER_STATUS",
    "entityType": "USER",
    "entityId": 18,
    "oldValues": {
      "status": "ACTIVE"
    },
    "newValues": {
      "status": "INACTIVE"
    },
    "createdAt": "2026-12-06T01:00:00"
  },
  "errors": {},
  "timestamp": "2026-12-06T01:05:00"
}
```

---

## 6. Kiểm thử Postman & SQL đối chiếu
1. **Postman:**
   - Login `PLATFORM_SUPER_ADMIN` hoặc `BRAND_ADMIN` -> `POST /api/v1/users` tạo user test -> `PATCH /api/v1/users/{id}/status?status=LOCKED` -> gọi lại cùng status (no-op) -> kiểm tra `GET /api/v1/audit-logs`.
   - Login `INVENTORY_STAFF` -> `POST /api/v1/refills` -> kiểm tra `INVENTORY_STAFF` gọi `GET /api/v1/audit-logs` trả `403`, còn `BRAND_ADMIN` cùng tenant thấy log `REFILL_SLOT`.
   - Login `BRAND_ADMIN` tenant khác gọi `GET /api/v1/audit-logs/{id}` hoặc filter `?tenantId=...` -> trả `403`.
2. **SQL đối chiếu:**
   ```sql
   SELECT id, tenant_id, user_id, action, entity_type, entity_id, old_values, new_values, created_at
   FROM audit_logs
   WHERE action IN ('CREATE_USER', 'CHANGE_USER_STATUS', 'REFILL_SLOT')
   ORDER BY created_at DESC, id DESC;
   ```
