# TASK-039A — Dashboard & Reporting REST API

## 1. Tổng quan

- **Module:** Dashboard & Reporting.
- **Pull Request nguồn:** #96.
- **Commit nguồn:** `f43b65b`.
- **Nhánh tích hợp:** `feature/sprint5-final-backend-integration`.
- **Trạng thái:** Hoàn thành triển khai và kiểm thử Backend.
- **Ngày nghiệm thu:** 09/12/2026.

Module cung cấp REST API thống kê và báo cáo từ dữ liệu MySQL của hệ thống ScentStation, phục vụ quản trị toàn hệ thống, quản trị thương hiệu, vận hành, kỹ thuật và quản lý tồn kho.

## 2. Phạm vi triển khai

- 8 Dashboard REST API.
- 5 Reporting REST API.
- Thống kê theo thương hiệu, địa điểm và máy nước hoa.
- Thống kê theo ngày, tháng và khoảng thời gian.
- Phân loại thanh toán mô phỏng và thanh toán qua payOS.
- Phân loại lệnh xịt theo đơn hàng và lệnh chẩn đoán.
- Thống kê tồn kho, cảnh báo và bảo trì.
- Phân trang và sắp xếp báo cáo.
- RBAC và Tenant Isolation.
- Unit Test, Security Test, MySQL Integration Test và Full Backend Regression.

## 3. Kiến trúc

Các thành phần chính:

| Thành phần | Trách nhiệm |
|---|---|
| TimeConfig | Cấu hình thời gian |
| DashboardController | Cung cấp Dashboard API |
| ReportController | Cung cấp Reporting API |
| AnalyticsScopeService | Kiểm tra quyền và phạm vi dữ liệu |
| DashboardReportRepository | Truy vấn SQL tổng hợp |
| DashboardService | Xử lý các chỉ số Dashboard |
| ReportService | Xử lý báo cáo |
| Response DTOs | Chuẩn hóa dữ liệu trả về |

Sử dụng Native SQL Aggregation và parameter binding để tổng hợp dữ liệu tại tầng database.

Các truy vấn được thiết kế độc lập theo nhóm nghiệp vụ nhằm hạn chế N+1 và tránh nhân bản số tiền hoặc số lượng khi JOIN nhiều bảng.

Tuân thủ Database First, sử dụng schema và Entity Mapping hiện có. Không tạo bảng hoặc migration trùng lặp.

Module tương thích với TASK-038 — Maintenance Management và TASK-039B — Audit Log.

## 4. Quy ước thời gian

- Thời gian lưu trữ database: UTC.
- Múi giờ nghiệp vụ: `Asia/Ho_Chi_Minh` (UTC+7).
- Khoảng thời gian truy vấn sử dụng khoảng nửa mở:

`[from 00:00:00 +07:00, (to + 1 ngày) 00:00:00 +07:00)`

Backend quy đổi khoảng thời gian sang UTC trước khi truy vấn MySQL.

### Validation

| Tham số | Quy tắc |
|---|---|
| from, to | Phải truyền cùng nhau |
| Khoảng thời gian | from <= to |
| Thời gian tối đa | 366 ngày |
| groupBy | DAY hoặc MONTH |
| page | Từ 0 trở lên |
| size | Từ 1 đến 100 |

Dashboard mặc định thống kê ngày hiện tại theo múi giờ Việt Nam.

Reports mặc định thống kê 30 ngày gần nhất, bao gồm ngày hiện tại.

Các nhóm dữ liệu theo thời gian chỉ trả về những bucket có dữ liệu, theo thứ tự thời gian.

## 5. Bộ lọc và Tenant Isolation

Hỗ trợ cấu trúc bộ lọc:

**Thương hiệu → Địa điểm → Máy nước hoa**

| Tham số | Ý nghĩa |
|---|---|
| tenantId | Thương hiệu |
| locationId | Địa điểm |
| machineId | Máy nước hoa |
| from | Ngày bắt đầu |
| to | Ngày kết thúc |

Backend kiểm tra quyền truy cập, sự tồn tại và quan hệ giữa các tài nguyên được chọn.

Người dùng thuộc một tenant không được truy vấn dữ liệu của tenant khác.

Bộ lọc Frontend không thay thế cơ chế kiểm tra quyền tại Backend.

Bổ sung `locationId` cho 12 API Dashboard và Reporting. Riêng `/reports/tenants` giữ phạm vi thống kê toàn thương hiệu.

API tiếp tục hoạt động khi không truyền `locationId`.

## 6. Quy tắc thống kê nghiệp vụ

### 6.1. Đơn hàng

Thống kê đơn hàng theo trạng thái nghiệp vụ và thời gian tạo đơn.

Phân biệt đơn hoàn thành, thất bại, hết hạn, đang xử lý và cần đối soát.

Thanh toán thành công không đồng nghĩa với đơn hàng đã được thực hiện thành công.

### 6.2. Doanh thu và thanh toán

Phân loại giao dịch theo nhà cung cấp thanh toán:

| Provider | Phân loại |
|---|---|
| MOCK | Thanh toán mô phỏng |
| DEMO_GATEWAY | Thanh toán demo |
| PAYOS | Nhà cung cấp thanh toán payOS |
| Provider khác | Chưa xác minh |

Nguyên tắc:

- Không tính MOCK và DEMO_GATEWAY vào doanh thu payOS.
- Không mặc định provider chưa xác minh là thanh toán thật.
- Báo cáo tài chính theo thời gian, máy và thương hiệu chỉ thống kê giao dịch thuộc provider PAYOS theo điều kiện nghiệp vụ.
- Dashboard cung cấp số liệu phân loại theo provider.
- Giao dịch SUCCESS được thống kê theo `paid_at`.
- Sử dụng BigDecimal và phân nhóm theo currency.
- Không cộng trực tiếp các loại tiền tệ khác nhau.
- Không sử dụng `SUM(DISTINCT amount)` để loại bỏ giao dịch trùng.
- Giao dịch REFUNDED được thống kê riêng theo loại tiền tệ.
- Không mặc định số tiền thanh toán thành công là doanh thu thuần.

Đơn hàng REVIEW hoặc FAILED vẫn có thể tồn tại giao dịch thanh toán SUCCESS.

Dữ liệu PAYOS được tạo trong Integration Test chỉ phục vụ kiểm thử thống kê, không phải giao dịch thanh toán thật.

### 6.3. Lệnh xịt

Thống kê theo `dispense_commands.created_at`.

Phân biệt:

| Loại lệnh | Ý nghĩa |
|---|---|
| CUSTOMER_ORDER | Xịt phục vụ đơn hàng khách hàng |
| DIAGNOSTIC | Xịt chẩn đoán và kiểm tra thiết bị |

Cung cấp số liệu tổng hợp và phân loại theo `byCommandType`.

Quy tắc trạng thái:

- SUCCESS: Thực thi thành công.
- FAILED: Thực thi thất bại.
- UNCERTAIN: Chưa xác định được kết quả, cần đối soát.
- Processing: Tổng PENDING, SENT và ACKNOWLEDGED.

UNCERTAIN không được gộp vào FAILED hoặc SUCCESS.

Tỷ lệ thành công:

`successRate = SUCCESS × 100 / (SUCCESS + FAILED)`

Đơn vị PERCENT, làm tròn 2 chữ số thập phân. Trả về 0.00 nếu mẫu số bằng 0.

Lệnh chẩn đoán được tính vào thống kê hoạt động thiết bị nhưng không được coi là lượt mua của khách hàng.

### 6.4. Máy nước hoa

Thống kê trạng thái kết nối và trạng thái vận hành của máy.

Phân biệt trạng thái Online/Offline với trạng thái nghiệp vụ của thiết bị.

Báo cáo hiệu suất máy tổng hợp các chỉ số đơn hàng, lệnh xịt và thanh toán theo quyền truy cập.

### 6.5. Tồn kho

Các nhóm thống kê loại trừ nhau:

| Nhóm | Điều kiện |
|---|---|
| emptySlots | Dung tích còn lại bằng 0 |
| lowStockSlots | Dung tích lớn hơn 0 và không vượt ngưỡng cảnh báo |
| healthySlots | Dung tích lớn hơn ngưỡng cảnh báo |
| unassignedOrInactiveSlots | Chưa gắn sản phẩm hoặc trạng thái DISABLED/ERROR |

Ba nhóm đầu chỉ áp dụng cho khe đã gắn sản phẩm và không ở trạng thái DISABLED hoặc ERROR.

Số liệu sử dụng dung tích tồn kho được ghi nhận trong hệ thống.

### 6.6. Cảnh báo và bảo trì

Cung cấp thống kê cảnh báo thiết bị và trạng thái phiếu bảo trì.

Dữ liệu bảo trì tương thích với TASK-038.

Technician chỉ được xem thống kê phiếu bảo trì được phân công cho chính mình.

## 7. Phân quyền Dashboard

| Nhóm thống kê | Super Admin | Brand Admin | Operations Manager | Technician | Inventory Staff |
|---|---|---|---|---|---|
| Machines | Có | Có | Có | Có | Không |
| Orders | Có | Có | Có | Không | Không |
| Revenue | Có | Có | Không | Không | Không |
| Dispense | Có | Có | Có | Có | Không |
| Inventory | Có | Có | Có | Không | Có |
| Alerts | Có | Có | Có | Không | Không |
| Maintenance | Có | Có | Có | Được phân công | Không |

- PLATFORM_SUPER_ADMIN có phạm vi toàn hệ thống.
- BRAND_ADMIN có phạm vi thương hiệu của mình.
- OPERATIONS_MANAGER có phạm vi vận hành trong thương hiệu.
- TECHNICIAN được xem thống kê máy, lệnh xịt trong thương hiệu và phiếu bảo trì được phân công.
- INVENTORY_STAFF chỉ được xem nhóm thống kê tồn kho trong thương hiệu.

Dashboard Overview chỉ truy vấn những nhóm dữ liệu người dùng có quyền xem. Nhóm không có quyền được trả về dưới dạng null.

## 8. Phân quyền Reporting

| Báo cáo | Super Admin | Brand Admin | Operations Manager | Technician | Inventory Staff |
|---|---|---|---|---|---|
| Revenue | Có | Có | Không | Không | Không |
| Orders | Có | Có | Có | Không | Không |
| Dispense | Có | Có | Có | Không | Không |
| Machines | Có | Có | Có | Không | Không |
| Tenants | Có | Không | Không | Không | Không |

Operations Manager không được xem dữ liệu tài chính trong báo cáo hiệu suất máy.

Quyền Dashboard và Reporting được phân tách để việc mở rộng Dashboard cho Technician không làm mở rộng quyền Reporting.

## 9. API Contract

Tất cả endpoint sử dụng phương thức GET, xác thực JWT và response envelope `ApiResponse<T>`.

### 9.1. Dashboard API

| Endpoint | Tham số |
|---|---|
| /api/v1/dashboard/overview | tenantId, locationId, machineId, from, to |
| /api/v1/dashboard/machines | tenantId, locationId, machineId |
| /api/v1/dashboard/orders | tenantId, locationId, machineId, from, to |
| /api/v1/dashboard/revenue | tenantId, locationId, machineId, from, to |
| /api/v1/dashboard/dispense | tenantId, locationId, machineId, from, to |
| /api/v1/dashboard/inventory | tenantId, locationId, machineId |
| /api/v1/dashboard/alerts | tenantId, locationId, machineId |
| /api/v1/dashboard/maintenance | tenantId, locationId, machineId |

### 9.2. Reporting API

| Endpoint | Tham số |
|---|---|
| /api/v1/reports/revenue | tenantId, locationId, machineId, from, to, groupBy |
| /api/v1/reports/orders | tenantId, locationId, machineId, from, to, groupBy |
| /api/v1/reports/dispense | tenantId, locationId, machineId, from, to, groupBy |
| /api/v1/reports/machines | tenantId, locationId, machineId, from, to, page, size, sortBy, sortDir |
| /api/v1/reports/tenants | tenantId, from, to, page, size |

Báo cáo phân nhóm mặc định sử dụng DAY.

Báo cáo phân trang mặc định sử dụng page=0 và size=20.

Báo cáo máy mặc định sử dụng sortBy=id và sortDir=ASC.

### 9.3. HTTP Status

- 200: Truy vấn thành công.
- 400: Tham số không hợp lệ.
- 401: Chưa xác thực.
- 403: Không có quyền truy cập.
- 404: Tài nguyên không tồn tại hoặc không phù hợp phạm vi tài nguyên được chọn.

## 10. Kiểm thử

### 10.1. Unit Test và Security Test

| Test class | Số test | Kết quả |
|---|---:|---|
| DashboardAndReportControllerSecurityTest | 8 | PASS |
| AnalyticsScopeServiceTest | 11 | PASS |
| DashboardServiceTest | 10 | PASS |
| ReportServiceTest | 6 | PASS |
| Tổng cộng | 35 | PASS |

### 10.2. MySQL Integration Test

Test class: `DashboardReportingIntegrationTest.java`.

Phạm vi:

- Thống kê máy và đơn hàng.
- Phân loại thanh toán và tiền tệ.
- Doanh thu theo ngày, tháng.
- Phân loại lệnh xịt.
- Hiệu suất máy và thống kê thương hiệu.
- Bộ lọc địa điểm và máy.
- Tenant Isolation.
- Khoảng thời gian và múi giờ.
- Tồn kho, cảnh báo và bảo trì.
- Phạm vi truy cập Technician.

Sử dụng database `scentstation_test`, tạo dữ liệu kiểm thử độc lập và rollback transaction sau khi hoàn thành.

Kết quả: **15/15 PASS**.

### 10.3. Full Backend Regression

| Giai đoạn | Test PASS |
|---|---:|
| Baseline trước tích hợp | 849 |
| Sau TASK-038 | 872 |
| Sau TASK-039B | 914 |
| TASK-039A baseline | 940 |
| Final Backend Regression | 964 |

Kết quả nghiệm thu ngày 09/12/2026:

| Hạng mục | Kết quả |
|---|---|
| Tổng test TASK-039A | 50 |
| TASK-039A Passed | 50 |
| Tổng test Backend | 964 |
| Backend Passed | 964 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Maven Build | SUCCESS |

Lệnh chạy kiểm thử toàn bộ Backend:

```powershell
$env:RUN_INTEGRATION_TESTS = "true"
$env:MQTT_INTEGRATION_TEST = "true"

.\mvnw.cmd clean verify
```

Sử dụng môi trường MySQL kiểm thử và MQTT Broker đã được cấu hình.

## 11. Giới hạn và lưu ý tích hợp Frontend

- Thanh toán payOS thật và xác nhận giao dịch qua webhook chưa được hoàn thiện trong TASK-039A.
- Không trình bày giao dịch mô phỏng dưới tên doanh thu thực tế.
- Số tiền giao dịch REFUNDED chưa phải báo cáo dòng tiền hoàn trả theo ngày do chưa có thời điểm hoàn tiền riêng.
- Bộ lọc địa điểm sử dụng vị trí hiện tại của máy, chưa lưu snapshot vị trí lịch sử tại thời điểm giao dịch.
- Chưa bổ sung thống kê dung tích xịt thực tế theo từng loại lệnh.
- Các nhóm dữ liệu null trong Overview phải được xử lý theo quyền truy cập.
- Frontend cần sử dụng tên thương hiệu, địa điểm và máy thay vì chỉ hiển thị ID.
- Frontend cần hỗ trợ tiếng Việt và tiếng Anh.
- Các chỉ số không có dữ liệu phải được trình bày rõ ràng, không gây nhầm lẫn giữa chưa xác định và giá trị bằng 0.

## 12. Kết luận

TASK-039A hoàn thành triển khai Dashboard & Reporting Backend với 13 REST API, bộ lọc phân cấp, phân quyền theo vai trò và 50 test thành công.

Toàn bộ Backend sau khi tích hợp TASK-038, TASK-039B và TASK-039A đạt 964/964 test PASS, không có Failures, Errors hoặc Skipped.

Sẵn sàng chuyển sang giai đoạn tích hợp Frontend Dashboard, Reporting và các module quản trị liên quan.