# TASK-039B — Audit Log

## 1. Tổng quan

- **Module:** Audit Log — Nhật ký quản trị.
- **Pull Request nguồn:** #94.
- **Nhánh tích hợp:** `feature/sprint5-final-backend-integration`.
- **Trạng thái:** Hoàn thành triển khai và kiểm thử Backend.
- **Ngày kiểm thử:** 09/12/2026.

Module Audit Log ghi nhận các thao tác quản trị trong hệ thống ScentStation, phục vụ kiểm tra, truy vết, giám sát trách nhiệm người dùng và đối chiếu những thay đổi dữ liệu nghiệp vụ.

Hệ thống hỗ trợ truy vấn nhật ký theo phạm vi thương hiệu, người thực hiện, hành động, tài nguyên và thời gian.

## 2. Phạm vi triển khai

- Tích hợp 32 Audit Action thuộc các module nghiệp vụ.
- API danh sách và chi tiết nhật ký.
- Phân trang, tìm kiếm theo bộ lọc và sắp xếp.
- RBAC và Tenant Isolation.
- Whitelist dữ liệu snapshot.
- Bảo vệ thông tin nhạy cảm.
- Ghi nhật ký trong cùng transaction nghiệp vụ.
- Kiểm soát thao tác không làm thay đổi dữ liệu.
- Append-only tại tầng nghiệp vụ và API.
- Unit Test, Security Test, Integration Test và Regression Test.

Không ghi Audit Log cho mọi HTTP request, heartbeat, telemetry hoặc các hoạt động IoT tự động có tần suất cao.

## 3. Danh sách Audit Action

### 3.1. Người dùng và mật khẩu — 5 action

| Action | Ý nghĩa |
|---|---|
| CREATE_USER | Tạo tài khoản |
| UPDATE_USER | Cập nhật thông tin người dùng |
| CHANGE_USER_STATUS | Thay đổi trạng thái tài khoản |
| RESET_USER_PASSWORD | Quản trị viên đặt lại mật khẩu |
| CHANGE_PASSWORD | Người dùng tự đổi mật khẩu |

### 3.2. Thương hiệu — 2 action

| Action | Ý nghĩa |
|---|---|
| CREATE_TENANT | Tạo thương hiệu |
| UPDATE_TENANT | Cập nhật thương hiệu |

### 3.3. Địa điểm — 3 action

| Action | Ý nghĩa |
|---|---|
| CREATE_LOCATION | Tạo địa điểm |
| UPDATE_LOCATION | Cập nhật địa điểm |
| DEACTIVATE_LOCATION | Vô hiệu hóa địa điểm |

### 3.4. Sản phẩm — 3 action

| Action | Ý nghĩa |
|---|---|
| CREATE_PRODUCT | Tạo sản phẩm |
| UPDATE_PRODUCT | Cập nhật sản phẩm |
| DEACTIVATE_PRODUCT | Vô hiệu hóa sản phẩm |

### 3.5. Máy nước hoa — 5 action

| Action | Ý nghĩa |
|---|---|
| CREATE_MACHINE | Đăng ký máy |
| UPDATE_MACHINE | Cập nhật thông tin máy |
| DEACTIVATE_MACHINE | Vô hiệu hóa máy |
| CHANGE_MACHINE_STATUS | Thay đổi trạng thái vận hành |
| CHANGE_MACHINE_CONNECTION_STATUS | Thay đổi trạng thái kết nối thủ công |

### 3.6. Khe chứa — 3 action

| Action | Ý nghĩa |
|---|---|
| CREATE_MACHINE_SLOT | Tạo khe chứa |
| UPDATE_MACHINE_SLOT | Cập nhật cấu hình khe |
| CHANGE_SLOT_STATUS | Thay đổi trạng thái khe |

### 3.7. Tồn kho và nạp nước hoa — 1 action

| Action | Ý nghĩa |
|---|---|
| REFILL_SLOT | Nạp thêm nước hoa vào khe |

### 3.8. Bảo trì — 7 action

| Action | Ý nghĩa |
|---|---|
| CREATE_MAINTENANCE_TICKET | Tạo phiếu bảo trì |
| ASSIGN_MAINTENANCE_TICKET | Phân công kỹ thuật viên |
| START_MAINTENANCE | Bắt đầu bảo trì |
| ADD_MAINTENANCE_LOG | Thêm nhật ký bảo trì |
| RESOLVE_MAINTENANCE | Hoàn tất sửa chữa |
| CLOSE_MAINTENANCE_TICKET | Nghiệm thu và đóng phiếu |
| CANCEL_MAINTENANCE_TICKET | Hủy phiếu bảo trì |

### 3.9. Cảnh báo — 3 action

| Action | Ý nghĩa |
|---|---|
| ACKNOWLEDGE_ALERT | Xác nhận tiếp nhận cảnh báo |
| RESOLVE_ALERT | Xác nhận xử lý cảnh báo |
| DISMISS_ALERT | Bỏ qua cảnh báo |

**Tổng cộng: 32 Audit Action thuộc 9 nhóm nghiệp vụ.**

## 4. Database và Entity Mapping

Sử dụng bảng `audit_logs` hiện có trong `database/schema.sql`, tuân thủ phương pháp Database First.

Không tạo thêm bảng hoặc migration trùng lặp.

| Cột database | Ý nghĩa |
|---|---|
| id | Khóa chính tự tăng |
| tenant_id | Thương hiệu của đối tượng nghiệp vụ; có thể NULL với đối tượng global |
| user_id | Người thực hiện thao tác |
| action | Hành động quản trị |
| entity_type | Loại tài nguyên |
| entity_id | ID tài nguyên |
| old_values | JSON snapshot trước thay đổi |
| new_values | JSON snapshot sau thay đổi |
| ip_address | Địa chỉ IP, tối đa 45 ký tự |
| user_agent | Thông tin client, tối đa 500 ký tự |
| created_at | Thời điểm ghi nhật ký, sử dụng UTC |

Các ràng buộc khóa ngoại hiện có được giữ nguyên.

## 5. Kiến trúc và nguyên tắc xử lý

Các thành phần chính:

- `AuditLogController`
- `AuditLogService`
- `AuditLogRepository`
- `AuditLog`
- `AuditAction`
- `AuditLogFilterRequest`
- `AuditLogResponse`

Luồng xử lý:

1. Người dùng thực hiện thao tác nghiệp vụ.
2. Backend xác thực và kiểm tra quyền truy cập.
3. Service kiểm tra điều kiện và phạm vi tenant.
4. Service thực hiện thay đổi dữ liệu.
5. AuditLogService ghi nhận hành động và snapshot hợp lệ.
6. Transaction hoàn tất và lưu dữ liệu.

Audit Log không thay thế Maintenance Log, Device Event, Inventory Transaction hoặc lịch sử xử lý đơn hàng.

## 6. Bảo mật và tính toàn vẹn

### 6.1. Snapshot Whitelist

AuditLogService kiểm soát dữ liệu được phép lưu theo từng hành động.

Ví dụ:

| Action | Old Values | New Values |
|---|---|---|
| CREATE_USER | null | userId, status, roleIds |
| CHANGE_USER_STATUS | status | status |
| REFILL_SLOT | volumeMl | volumeMl, addedMl, machineId, refillId |

Không serialize trực tiếp Entity hoặc toàn bộ request body.

Đối với các thao tác cập nhật cấu hình, chỉ lưu những trường hoặc dấu hiệu thay đổi đã được whitelist.

### 6.2. Bảo vệ dữ liệu nhạy cảm

Không ghi dữ liệu nhạy cảm vào snapshot, bao gồm:

- Mật khẩu và password hash.
- JWT, access token và thông tin xác thực.
- Secret, API key và credentials.
- Raw request body.
- Email và các trường cá nhân bị cấm.
- Thông tin định danh thiết bị nhạy cảm không cần thiết.

Các thao tác đổi hoặc đặt lại mật khẩu chỉ ghi nhận sự kiện quản trị, không lưu nội dung mật khẩu.

### 6.3. Transaction

AuditLogService sử dụng `Propagation.REQUIRED` để tham gia cùng transaction nghiệp vụ.

Không sử dụng `REQUIRES_NEW` cho nhật ký thao tác thành công.

Nguyên tắc:

- Nghiệp vụ thất bại không được tạo nhật ký thành công.
- Thao tác ghi Audit Log thất bại trong cùng transaction phải làm rollback giao dịch.
- Các thao tác không thay đổi dữ liệu được bỏ qua tại những nghiệp vụ có kiểm tra no-op.

### 6.4. Append-only

Audit Log chỉ hỗ trợ truy vấn qua API.

Không cung cấp endpoint công khai để tạo, sửa hoặc xóa nhật ký.

Cơ chế append-only được áp dụng tại tầng ứng dụng, không phải cơ chế lưu trữ bất biến tuyệt đối tại database.

## 7. RBAC và Tenant Isolation

| Vai trò | Quyền đọc Audit Log |
|---|---|
| PLATFORM_SUPER_ADMIN | Xem toàn hệ thống, bao gồm nhật ký global |
| BRAND_ADMIN | Chỉ xem nhật ký thuộc thương hiệu của mình |
| OPERATIONS_MANAGER | Không được phép |
| TECHNICIAN | Không được phép |
| INVENTORY_STAFF | Không được phép |
| Chưa xác thực | Không được phép |

Người dùng không có quyền đọc Audit Log vẫn được ghi nhận nhật ký khi thực hiện nghiệp vụ hợp lệ.

Backend kiểm soát quyền truy cập và phạm vi tenant, không phụ thuộc vào bộ lọc của Frontend.

## 8. API Contract

### 8.1. Danh sách nhật ký

`GET /api/v1/audit-logs`

Yêu cầu xác thực JWT.

| Query parameter | Ý nghĩa |
|---|---|
| tenantId | Lọc theo thương hiệu, theo quyền truy cập |
| actorUserId | Lọc người thực hiện |
| action | Lọc hành động |
| entityType | Lọc loại tài nguyên |
| entityId | Lọc ID tài nguyên |
| from | Thời gian bắt đầu |
| to | Thời gian kết thúc |
| page | Trang hiện tại, mặc định 0 |
| size | Số bản ghi, mặc định 20, tối đa 100 |
| sort | Điều kiện sắp xếp |

Khoảng thời gian sử dụng ISO-8601 UTC, theo quy tắc `[from, to)` và yêu cầu `from < to`.

Các trường sắp xếp được phép:

- createdAt
- id
- action
- entityType

Mặc định: `createdAt DESC, id DESC`.

Kết quả trả về sử dụng ApiResponse chứa dữ liệu phân trang.

### 8.2. Chi tiết nhật ký

`GET /api/v1/audit-logs/{id}`

Trả về thông tin nhật ký tương ứng nếu người dùng có quyền truy cập.

### 8.3. Dữ liệu phục vụ Frontend

Các trường dữ liệu chính:

- id
- tenantId
- actorUserId
- action
- entityType
- entityId
- oldValues
- newValues
- createdAt

Thông tin tên thương hiệu, tên người thực hiện và tên tài nguyên cần được đối chiếu với API liên quan hoặc bổ sung vào response khi tích hợp Frontend nếu cần thiết.

Không sử dụng riêng ID làm thông tin hiển thị chính khi có thể hiển thị tên nghiệp vụ rõ ràng.

## 9. Kiểm thử và Regression

### 9.1. Phạm vi kiểm thử

- Audit Log Service và API Security.
- RBAC và Tenant Isolation.
- Kiểm soát snapshot và thông tin nhạy cảm.
- Người dùng và mật khẩu.
- Thương hiệu, địa điểm và sản phẩm.
- Máy nước hoa và khe chứa.
- Bảo trì và cảnh báo.
- Tồn kho và refill.
- Transaction rollback.
- Backend Full Regression.

### 9.2. Xử lý lỗi Regression

Trong quá trình mở rộng Audit Log, Full Regression phát hiện 5 lỗi Foreign Key khi dọn dẹp dữ liệu kiểm thử.

Các file được cập nhật:

- InventoryIntegrationTest.java
- OrderWorkflowIntegrationTest.java

Bổ sung cleanup nhật ký thuộc tenant kiểm thử trước khi xóa tenant tương ứng.

Không thay đổi schema, không vô hiệu hóa Foreign Key và không xóa toàn bộ bảng Audit Log.

### 9.3. Kiểm thử Rollback

Integration Test:

`auditInsertFailureRollsBackRefillInSharedTransaction()`

Kiểm tra giao dịch refill được hoàn tác khi một thao tác ghi Audit Log tiếp theo thất bại trong cùng transaction.

Test xác nhận kịch bản rollback giao dịch dùng chung, không phải mô phỏng trực tiếp lỗi tại lần ghi Audit Log bên trong RefillService.

Kết quả: PASS.

### 9.4. Kết quả cuối cùng

| Hạng mục | Kết quả |
|---|---|
| Tổng số test | 914 |
| Passed | 914 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Maven Build | SUCCESS |
| Database kiểm thử | scentstation_test |
| Ngày kiểm thử | 09/12/2026 |

Lệnh kiểm thử:

```powershell
$env:RUN_INTEGRATION_TESTS = "true"
$env:MQTT_INTEGRATION_TEST = "true"

.\mvnw.cmd clean verify
```

## 10. Kết luận và công việc tiếp theo

TASK-039B đã hoàn thành triển khai Backend với 32 Audit Action và Full Regression 914/914 test thành công.

Công việc tiếp theo:

- Hoàn tất commit tích hợp TASK-039B.
- Tích hợp TASK-039A — Dashboard & Reporting.
- Kiểm thử tổng thể sau khi hợp nhất các module Backend.
- Tích hợp giao diện Audit Log cho Platform Super Admin và Brand Admin.
- Chuẩn hóa bộ lọc thương hiệu, người dùng, hành động, tài nguyên và thời gian.
- Hiển thị chi tiết thay đổi trước và sau theo ngôn ngữ Việt/Anh.
- Kiểm thử Frontend, Backend và phân quyền đầu cuối.