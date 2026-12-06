# Hướng dẫn chạy và demo TASK-038 — Trần Nguyễn Du

## 1. Mở source

Giải nén ZIP, mở thư mục `ProjectJava-main` trong VS Code hoặc IntelliJ. Giữ nguyên cấu trúc. Backend dùng Java 21, MySQL 8, Maven Wrapper; MQTT không bắt buộc cho demo bảo trì. Không cần tạo lại bảng nếu DB gốc đã có đủ schema; tuyệt đối không dùng ddl-auto=update/create. Đọc `backend/README.md` về DB và account nếu cài mới. Nếu có DB cũ, kiểm tra migration 001 đã áp dụng (chỉ áp dụng nếu thiếu cột tương ứng, không chạy lặp tùy tiện).

Mở PowerShell tại thư mục project:

```powershell
cd backend
java -version
$env:DB_USERNAME="root"
$env:DB_PASSWORD=Read-Host "Nhap mat khau MySQL local"
$bytes=New-Object byte[] 64
$rng=[System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET=[Convert]::ToBase64String($bytes)
$rng.Dispose()
$env:MQTT_ENABLED="false"
$env:DISPENSE_SCHEDULER_ENABLED="false"
$env:MONITORING_SCHEDULER_ENABLED="false"
.\mvnw.cmd spring-boot:run
```

Mở terminal khác: `Test-NetConnection localhost -Port 8080` và `Invoke-RestMethod http://localhost:8080/api/v1/health`. Phải có TcpTestSucceeded True. Không đóng terminal server. Không lưu password/JWT vào Git. Khi khởi động lại với JWT_SECRET mới phải login lại. Nếu wrapper không tải được Maven, kiểm tra mạng, Maven Central và phiên bản wrapper với lead; không tự đổi phiên bản phụ thuộc nhóm.

## 2. Chuẩn bị tài khoản và ID thật

Trong MySQL Workbench chạy phần SELECT đầu của `verify.sql` trên DB local `scentstation`. Chọn một Operations Manager và Technician ACTIVE cùng tenant, machine cùng tenant và Alert cùng machine. Nếu thiếu tài khoản, dùng API cấp tài khoản hiện có bằng Brand Admin đúng tenant, theo backend README. Nếu tài khoản yêu cầu đổi mật khẩu, login rồi gọi `POST /api/v1/auth/change-password` theo hướng dẫn account, login lại. Không dùng password_hash làm mật khẩu. Tạo tài khoản Manager tenant khác để test IDOR. Nếu chưa có Alert phù hợp, dùng workflow monitoring hiện tại tạo Alert hoặc chạy case không Alert trước; không giả định ID mẫu hợp lệ.

## 3. Postman

Import `TASK-038.postman_collection.json`. Trong Collection Variables đặt `baseUrl`, `managerUsername`, `managerPassword`, `techUsername`, `techPassword`, `machineId`, `alertId` đúng DB. Dùng giá trị local và không đồng bộ/chia sẻ bí mật. Hai request Login tự lưu token và technicianId từ `data.userId`; CREATE lưu ticketId. Nếu chạy từng request, chọn đúng thứ tự. Runner chạy folder Main workflow; folder Negative chỉ chạy sau khi đã có ticketId và điền otherUsername/otherPassword (Manager tenant khác). Không export collection đã chứa secrets.

| Bước demo | Request | Kết quả dự kiến |
|---|---|---|
| Login Manager / Technician | POST /api/v1/auth/login | 200, token |
| Tạo phiếu không Alert | POST base | 201 OPEN |
| Hủy phiếu phụ | PATCH /{cancelTicketId}/cancel | 200 CANCELLED |
| Tạo phiếu có Alert | POST base | 201 OPEN |
| Phân công | PATCH /{id}/assign | 200 OPEN, assignee có ID |
| Technician list/detail | GET base và /{id} | 200, chỉ thấy phiếu được giao |
| Bắt đầu | PATCH /{id}/start | IN_PROGRESS |
| Start lặp | PATCH /{id}/start | 409 |
| Ghi hai nhật ký | POST /{id}/logs | 201 mỗi lần |
| Resolve | PATCH /{id}/resolve | RESOLVED, result |
| Manager close | PATCH /{id}/close | CLOSED |
| Đọc history | GET /{id}/logs | 7 log đúng thứ tự |
| Cross tenant, anonymous | Negative folder | 404/401/403 |

Mở `verify.sql`, đặt @ticket_id bằng ID thật, chạy SELECT cuối. Kiểm tra CREATE, ASSIGN, START, WORK_LOG, WORK_LOG, RESOLVE, CLOSE; actor đúng; trạng thái Alert và machine không bị thay đổi bởi maintenance; đối chiếu stock trước/sau nếu demo.

## 4. API contract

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

Read: Brand Admin và Operations Manager trong tenant; Technician chỉ phiếu được giao. Super Admin chưa được cấp quyền; Inventory Staff không được phép. Tạo phiếu 201, tạo log 201, đọc và cập nhật 200. 400 validation/mismatch Alert-machine; 401 thiếu xác thực; 403 role; 404 thiếu hoặc ngoài scope; 409 sai trạng thái. `priority` mặc định MEDIUM nếu không truyền; các enum dùng đúng chữ hoa. Title tối đa 200, description/result/reason/note tối đa 4.000 ký tự. Body không có trường actor, tenant, status, timestamps để client điều khiển. Các trường ngoài DTO không dùng để cập nhật.

Ví dụ create (ID minh họa):
```json
{"machineId":1,"title":"Kiểm tra máy bơm","description":"Bơm không chạy","priority":"HIGH"}
```
Ví dụ các trường chính trong `data`:
```json
{"id":21,"tenantId":1,"machineId":1,"alertId":null,"reportedByUserId":4,"assignedToUserId":null,"title":"Kiểm tra máy bơm","description":"Bơm không chạy","priority":"HIGH","status":"OPEN","openedAt":"2026-12-06T01:00:00","startedAt":null,"resolvedAt":null,"createdAt":"2026-12-06T01:00:00","updatedAt":"2026-12-06T01:00:00"}
```
Detail thêm machine {id,machineCode}, alert {id,title,status}, reporter/assignee {id,fullName}, resolutionDescription và result; có thể null với dữ liệu cũ. List trả DTO gọn (các summary/result null); dữ liệu page trong `data.content`, `data.totalElements`, `data.totalPages`, v.v. Default sort openedAt DESC, id DESC; page size tối đa 100. Sort allowlist: id,openedAt,createdAt,updatedAt,priority,status,machineId,assignedToUserId,startedAt,resolvedAt,title. Filter from/to bao gồm biên, theo openedAt. History sort cố định createdAt ASC,id ASC. Log description là chuỗi JSON chứa action data (fromStatus/toStatus, description/result, reason, note, technicianId), hoặc plain text đối với log cũ. Không có endpoint update/delete log.

## 5. Chạy kiểm thử

Tắt backend và simulator trước khi integration. Với Java 21 và Maven Wrapper chạy:
```powershell
.\mvnw.cmd test "-Dtest=MaintenanceTicketServiceTest,MaintenanceTicketControllerSecurityTest"
```
Chuẩn bị DB `scentstation_test` riêng, account `scentstation_tester`, role seed theo backend README. Schema file gốc chứa CREATE DATABASE/USE scentstation, cần đổi đúng tên trên bản sao trước khi import, KHÔNG chạy trên DB cloud. Set TEST_DB_PASSWORD, TEST_JWT_SECRET (tạo riêng bằng cách tương tự JWT_SECRET), RUN_INTEGRATION_TESTS=true.
```powershell
$env:TEST_DB_PASSWORD=Read-Host "Mat khau DB test"
$env:TEST_JWT_SECRET=$env:JWT_SECRET # chỉ dùng cho local test, có thể tạo mới
$env:RUN_INTEGRATION_TESTS="true"
.\mvnw.cmd test "-Dtest=MaintenanceIntegrationTest"
```
Regression đầy đủ theo Issue: bật Mosquitto local và thiết lập MQTT_PASSWORD, MQTT_DEVICE_PASSWORD cùng cấu hình broker như README, sau đó:
```powershell
$env:MQTT_INTEGRATION_TEST="true"
.\mvnw.cmd clean verify
```
Mở `backend/target/surefire-reports` xem số test/failures/errors/skipped. Ghi bằng chứng thực tế vào PR; bản bàn giao này chưa chạy Maven thành công.

## 6. Giải thích code khi demo

- Entity: map đúng hai bảng đã tồn tại; enum không tự thêm status.
- Repository: query theo tenant/assignee, specification cho bộ lọc; PESSIMISTIC_WRITE khóa ticket trước khi chuyển trạng thái.
- Service: dùng CurrentUserService lấy tenant và actor từ JWT; validate role, liên kết machine/alert, Technician ACTIVE cùng tenant; transaction bao gồm cập nhật ticket và insert log, rollback cùng nhau.
- Controller: 10 endpoint, PreAuthorize, @Valid, ApiResponse. Không sửa SecurityConfig.
- Test: kiểm tra role HTTP, validation, logic, MySQL rollback và concurrent start.

## 7. Nộp GitHub

ZIP không có `.git`; không biến ZIP thành repo mới. Clone repo nếu chưa có, hoặc vào repo đã clone:
```powershell
git switch main
git pull --ff-only origin main
git switch -c feature/task-038-maintenance-management
```
Nếu branch đã có, dùng `git switch feature/task-038-maintenance-management`. Chỉ copy các file mới liệt kê trong TEST-REPORT.md vào branch vừa pull, không ghi đè toàn bộ main (có thể có code mới của đồng đội). Review diff, chạy test, kiểm tra whitespace:
```powershell
git status
git add backend/src/main/java/com/scentstation/entity/Maintenance*.java backend/src/main/java/com/scentstation/repository/Maintenance*.java backend/src/main/java/com/scentstation/dto/request/*Maintenance*.java backend/src/main/java/com/scentstation/dto/response/Maintenance*.java backend/src/main/java/com/scentstation/service/MaintenanceTicketService.java backend/src/main/java/com/scentstation/controller/MaintenanceTicketController.java backend/src/test/java/com/scentstation/service/MaintenanceTicketServiceTest.java backend/src/test/java/com/scentstation/controller/MaintenanceTicketControllerSecurityTest.java backend/src/test/java/com/scentstation/integration/MaintenanceIntegrationTest.java docs/tasks/TASK-038.md docs/tasks/TASK-038
git diff --cached --check
git diff --cached --stat
git commit -m "feat: implement TASK-038 maintenance management"
git push -u origin feature/task-038-maintenance-management
```
Mở PR base main, compare feature/task-038-maintenance-management, mô tả `Closes #73`, test results, role decisions pending lead và thông báo contract cho TASK-039A. Không tự merge main.
