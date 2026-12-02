# TASK-024 — Payment Integration

## 1. Trạng thái

- Sprint: Sprint 5 — Backend Integration.
- Branch: `feature/sprint5-backend-integration`.
- Trạng thái triển khai: Implemented and Tested.
- Ngày kiểm thử: 03/12/2026.
- Payment Integration Test: 6/6 PASS.
- Full Regression Test: 536/536 PASS.

## 2. Phạm vi

Module Payment cung cấp chức năng thanh toán mô phỏng cho Kiosk, lưu giao dịch trong bảng `payments`, quản lý trạng thái thanh toán, xử lý callback và phát sự kiện `PaymentNotice` cho các module liên quan.

Module không trực tiếp:

- Cập nhật trạng thái Order.
- Tạo DispenseCommand.
- Điều khiển thiết bị IoT.
- Trừ tồn kho.
- Thực hiện giao dịch tài chính qua cổng thanh toán thật.

Luồng nghiệp vụ liên kết giữa Order, Payment và Dispense được hoàn thiện trong TASK-025.

## 3. Thành phần triển khai

| Thành phần | Trách nhiệm |
|---|---|
| `Payment` | Entity lưu thông tin giao dịch |
| `PaymentStatus` | Quản lý trạng thái thanh toán |
| `PaymentRepository` | Truy vấn và khóa dữ liệu giao dịch |
| `PaymentService` | Xử lý nghiệp vụ thanh toán |
| `PaymentMapper` | Chuyển đổi dữ liệu thanh toán |
| `PaymentController` | Cung cấp Kiosk và Management API |
| `MockPaymentController` | Tiếp nhận callback mô phỏng |
| `PaymentProvider` | Abstraction cho payment provider |
| `MockPaymentProvider` | Xử lý callback thanh toán mô phỏng |
| `KioskTokenService` | Xác thực quyền truy cập đơn hàng Kiosk |
| `PaymentPort` | Contract tích hợp nghiệp vụ |
| `PaymentView` | Dữ liệu thanh toán giữa các module |
| `PaymentNotice` | Sự kiện thông báo kết quả thanh toán |

## 4. API

### 4.1. Kiosk Payment API

```http
POST /api/v1/kiosk/orders/{orderId}/payments
GET  /api/v1/kiosk/orders/{orderId}/payments
```

Kiosk sử dụng `X-Order-Token` để xác thực quyền truy cập đơn hàng thay vì JWT của nhân viên quản trị.

Các quy tắc:

- Token thiếu hoặc không hợp lệ bị từ chối.
- Không tiết lộ thông tin đơn hàng cho người không có quyền truy cập.
- Amount và currency được lấy từ Order tại backend.
- Chỉ tạo payment cho Order đang ở trạng thái `PENDING_PAYMENT` và chưa hết hạn.
- Trả lại payment đang `PENDING` nếu đã tồn tại.

### 4.2. Management Payment API

```http
GET /api/v1/payments
GET /api/v1/payments/{id}
GET /api/v1/payments?orderId={id}
GET /api/v1/payments?status={status}
```

Hỗ trợ truy vấn danh sách, chi tiết và lọc giao dịch theo Order hoặc trạng thái thanh toán.

### 4.3. Mock Payment Callback

```http
POST /api/v1/payments/mock/callback
```

Callback mô phỏng chỉ được cung cấp khi backend chạy với profile `demo`.

Yêu cầu:

- JWT hợp lệ.
- Role được cấp quyền.
- Brand Admin chỉ được xử lý giao dịch thuộc tenant của mình.
- Callback được xác minh bởi `MockPaymentProvider` trước khi chuyển đến `PaymentService`.

## 5. RBAC và Tenant Isolation

| Chức năng | Platform Super Admin | Brand Admin | Operations Manager | Technician | Inventory Staff |
|---|---|---|---|---|---|
| Xem danh sách payment | Có | Có | Có | Không | Không |
| Xem chi tiết payment | Có | Có | Có | Không | Không |
| Mock callback | Có | Có | Không | Không | Không |
| Truy cập payment khác tenant | Có | Không | Không | Không | Không |

Platform Super Admin có quyền truy cập toàn hệ thống.

Các tài khoản thuộc tenant chỉ được truy cập dữ liệu thanh toán trong phạm vi tenant tương ứng.

HTTP status:

- `200 OK`: Truy vấn thành công.
- `401 Unauthorized`: Chưa xác thực.
- `403 Forbidden`: Không có quyền thực hiện chức năng.
- `404 Not Found`: Không tìm thấy tài nguyên hoặc không được phép truy cập tài nguyên thuộc tenant khác.
- `409 Conflict`: Dữ liệu thanh toán xung đột với quy tắc nghiệp vụ.

## 6. Validation và Idempotency

- Payment reference và gateway transaction ID được kiểm soát tính duy nhất.
- Kiểm tra payment có thuộc Order được cung cấp hay không.
- Kiểm tra amount và currency.
- Callback chỉ chấp nhận trạng thái `SUCCESS` hoặc `FAILED`.
- Callback SUCCESS yêu cầu gateway transaction ID hợp lệ.
- Không cho phép sử dụng lại gateway transaction ID của giao dịch khác.
- Không ghi đè trạng thái payment đã kết thúc.
- Callback lặp trên payment terminal không phát thêm PaymentNotice.
- Sử dụng transaction và cơ chế khóa dữ liệu để kiểm soát cập nhật đồng thời.
- PaymentNotice được phát sau khi lưu thay đổi giao dịch trong transaction.

Việc xử lý trạng thái Order khi thanh toán đến muộn và điều phối Dispense thuộc phạm vi tích hợp TASK-025.

## 7. Các vấn đề đã xử lý

### 7.1. LazyInitializationException

Khắc phục lỗi truy cập quan hệ Payment–Order ngoài Hibernate session khi truy vấn dữ liệu thanh toán và kiểm tra tenant isolation.

### 7.2. Management Callback

Bổ sung phương thức `processManagementCallback()` để kiểm tra quyền truy cập theo tenant trước khi chuyển sang nghiệp vụ xử lý callback.

### 7.3. Integration Test Database

Sử dụng database riêng `scentstation_test` và tài khoản MySQL dành cho kiểm thử.

Không thực hiện integration test trên database cloud dùng chung.

### 7.4. Security

Cập nhật cấu hình bảo mật, kiểm tra quyền truy cập Kiosk, management API và callback mô phỏng.

## 8. Kết quả kiểm thử Postman

| Kịch bản | Kết quả ghi nhận |
|---|---|
| Truy vấn danh sách payment | 200 OK |
| Truy vấn payment ID hợp lệ | 200 OK |
| Lọc payment theo orderId | 200 OK |
| Lọc payment theo status | 200 OK |
| Truy vấn payment không tồn tại | 404 Not Found |
| Operations Manager truy vấn payment | 200 OK |
| Technician truy vấn payment | 403 Forbidden |
| Inventory Staff truy vấn payment | 403 Forbidden |
| Truy vấn management API không có JWT | 401 Unauthorized |
| Kiosk request không có order token hợp lệ | 404 Not Found |

Các lỗi HTTP 500 phát sinh trong quá trình kiểm thử tenant isolation đã được xử lý trước khi chạy regression test cuối cùng.

## 9. Automated Testing

### Payment Integration Test

| Chỉ số | Kết quả |
|---|---:|
| Tests run | 6 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

Kết quả: BUILD SUCCESS.

### Full Regression Test

Lệnh thực thi:

```powershell
.\mvnw.cmd clean test
```

| Chỉ số | Kết quả |
|---|---:|
| Tests run | 536 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Pass rate | 100% |
| Total time | 01:14 min |

Thời điểm hoàn thành: 03/12/2026 — 03:18:24 (UTC+7).

Kết quả: BUILD SUCCESS.

## 10. Definition of Done

- [x] Tích hợp Payment module.
- [x] Triển khai Management Payment API.
- [x] Triển khai Kiosk Payment API.
- [x] Tích hợp Mock Payment Callback.
- [x] Áp dụng RBAC và tenant isolation.
- [x] Xử lý validation và idempotency.
- [x] Khắc phục LazyInitializationException.
- [x] Kiểm thử Postman.
- [x] Payment Integration Test.
- [x] Full Regression Test.
- [x] Đồng bộ API Specification.
- [x] Cập nhật Test Plan và Test Report.
- [ ] Commit và push lên integration branch.
- [ ] Cập nhật Integration Pull Request.

## 11. Giới hạn và công việc tích hợp tiếp theo

- Payment Provider hiện tại phục vụ mục đích mô phỏng.
- Chưa tích hợp cổng thanh toán thật.
- Chưa xác nhận toàn bộ luồng nghiệp vụ end-to-end giữa Order, Payment, Dispense và Inventory.
- Việc tạo Order, xử lý PaymentNotice và điều phối Dispense được hoàn thiện trong TASK-025.
- Việc trừ tồn kho sau khi thiết bị xác nhận dispense thành công thuộc TASK-026.