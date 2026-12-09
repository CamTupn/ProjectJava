# TASK-038 — Quản lý bảo trì

Issue #73 / PR #93. Backend sử dụng hai bảng hiện có `maintenance_tickets` và `maintenance_logs`; không cần migration mới. Frontend sẽ tích hợp ở FE-05.

## Nghiệp vụ và phân quyền

| Vai trò | Quyền |
|---|---|
| Platform Super Admin | Chỉ đọc toàn hệ thống |
| Brand Admin | Chỉ đọc trong tenant |
| Operations Manager | Đọc, tạo, phân công, nghiệm thu, hủy trong tenant |
| Technician | Đọc và xử lý phiếu được giao trong tenant |
| Inventory Staff | Không truy cập |

Luồng: OPEN (tạo, phân công hoặc đổi người phụ trách) → IN_PROGRESS (bắt đầu, ghi nhật ký) → RESOLVED (báo hoàn tất) → CLOSED (nghiệm thu). Chỉ OPEN được hủy thành CANCELLED. ON_HOLD chỉ tương thích dữ liệu lịch sử. Không hỗ trợ mở lại, xóa phiếu hoặc tự đóng cảnh báo, đổi trạng thái máy, thay đổi tồn kho. Phân công chỉ cho kỹ thuật viên ACTIVE cùng tenant; cảnh báo phải cùng tenant và cùng máy. Các thao tác ghi dùng transaction và khóa phiếu khi chuyển trạng thái.

## API contract


Base `/api/v1/maintenance-tickets`. Header `Authorization: Bearer <accessToken>`. JSON Content-Type cho body. Response dùng `ApiResponse` (success,message,data,errors,timestamp). Thời gian UTC ISO-8601 không offset trong JSON, ví dụ `2026-12-06T01:00:00`.

| Method | Path tương đối | Body | Quyền |
|---|---|---|---|
| POST | base | machineId, alertId?, title, description, priority? | Manager |
| GET | base | query: page,size,sort,machineId,status,technicianId,priority,from,to | Read |
| GET | /{id} | none | Read |
| PATCH | /{id}/assign | technicianId | Manager |
| PATCH | /{id}/start | none | Assigned Technician |
| POST | /{id}/logs | description | Assigned Technician |
| PATCH | /{id}/resolve | description,result | Assigned Technician |
| PATCH | /{id}/close | note?; có thể bỏ body | Manager |
| PATCH | /{id}/cancel | reason | Manager |
| GET | /{id}/logs | query page,size | Read |

Read: Brand Admin và Operations Manager trong tenant; Technician chỉ phiếu được giao. Platform Super Admin chỉ đọc toàn hệ thống; Inventory Staff không được phép. Tạo phiếu 201, tạo log 201, đọc và cập nhật 200. 400 validation/mismatch Alert-machine; 401 thiếu xác thực; 403 role; 404 thiếu hoặc ngoài scope; 409 sai trạng thái. `priority` mặc định MEDIUM nếu không truyền; các enum dùng đúng chữ hoa. Title tối đa 200, description/result/reason/note tối đa 4.000 ký tự. Body không có trường actor, tenant, status, timestamps để client điều khiển. Các trường ngoài DTO không dùng để cập nhật.

Ví dụ create (ID minh họa):
```json
{"machineId":1,"title":"Kiểm tra máy bơm","description":"Bơm không chạy","priority":"HIGH"}
```
Ví dụ các trường chính trong `data`:
```json
{"id":21,"tenantId":1,"machineId":1,"alertId":null,"reportedByUserId":4,"assignedToUserId":null,"title":"Kiểm tra máy bơm","description":"Bơm không chạy","priority":"HIGH","status":"OPEN","openedAt":"2026-12-06T01:00:00","startedAt":null,"resolvedAt":null,"createdAt":"2026-12-06T01:00:00","updatedAt":"2026-12-06T01:00:00"}
```
Detail thêm machine {id,machineCode}, alert {id,title,status}, reporter/assignee {id,fullName}, resolutionDescription và result; có thể null với dữ liệu cũ. List trả DTO gọn (các summary/result null); dữ liệu page trong `data.content`, `data.totalElements`, `data.totalPages`, v.v. Default sort openedAt DESC, id DESC; page size tối đa 100. Sort allowlist: id,openedAt,createdAt,updatedAt,priority,status,machineId,assignedToUserId,startedAt,resolvedAt,title. Filter from/to bao gồm biên, theo openedAt. History sort cố định createdAt ASC,id ASC. Log description là chuỗi JSON chứa action data (fromStatus/toStatus, description/result, reason, note, technicianId), hoặc plain text đối với log cũ. Không có endpoint update/delete log.

## Contract cho TASK-039A

Thống kê theo `tenant_id`, `machine_id`, `assigned_to_user_id`, `priority`, `status`, `opened_at`, `started_at`, `resolved_at`. OPEN gồm phiếu chưa giao và đã giao; phân biệt bằng `assigned_to_user_id`. RESOLVED và CLOSED biểu thị hoàn tất kỹ thuật; chỉ CLOSED biểu thị nghiệm thu. Không tính CANCELLED là hoàn tất thành công. Các mốc thời gian do service ghi theo UTC. Không có mốc closedAt riêng; nhật ký CLOSE lưu thời điểm nghiệm thu.

## Kiểm thử

Chỉ chạy trên MySQL local `scentstation_test`, dùng biến môi trường test đã thiết lập theo backend README. Dừng backend và simulator trước khi chạy regression, giữ MySQL và Mosquitto hoạt động.

```powershell
cd backend
$env:RUN_INTEGRATION_TESTS="true"
.\mvnw.cmd test "-Dtest=Maintenance*Test"
$env:MQTT_INTEGRATION_TEST="true"
.\mvnw.cmd clean verify
```

Kết quả nhóm xác nhận ngày 09/12/2026: 23 test Maintenance, 0 failures, 0 errors, 0 skipped. Đã sửa fixture SimpleJdbcInsert để chỉ INSERT cột có giá trị, và bổ sung quyền đọc Super Admin. Full regression sau tích hợp TASK-038 chưa xác nhận. Không thực hiện Postman thủ công theo quyết định của nhóm. Test controller dùng MockMvc với principal mô phỏng; chưa xác nhận HTTP với JWT thật trong đợt này.
