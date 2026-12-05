# TASK-027: IoT Monitoring & Alerts

## 1. Mục tiêu

- Lắng nghe các sự kiện IoT (`Heartbeat`, `Telemetry`, `DeviceFault`, `DeviceAck`, `DeviceResult`) thông qua Spring Events.
- Cập nhật trạng thái kết nối (`ONLINE` / `OFFLINE`) và thời điểm ping gần nhất (`lastPingAt`) của máy mà không thay đổi `operationalStatus`.
- Lưu trữ dữ liệu cảm biến (`sensor_readings`) và nhật ký sự kiện thiết bị (`device_events`), không ghi đè tồn kho `currentVolumeMl`.
- Tự động tạo và quản lý vòng đời 5 loại cảnh báo (`LOW_STOCK`, `EMPTY_SLOT`, `MACHINE_OFFLINE`, `DEVICE_ERROR`, `INVENTORY_MISMATCH`).
- Ngăn tạo trùng cảnh báo đang hoạt động.
- Cung cấp REST API cho Dashboard Monitoring và quản lý Alert.
- Đảm bảo phân quyền RBAC và cô lập dữ liệu theo `tenantId`.
- Đảm bảo tương thích với các module MQTT, Inventory, Order, Payment và Dispense hiện có.

## 2. Danh sách file triển khai

### Entity

- `Alert.java`
- `AlertStatus.java`
- `AlertType.java`
- `SensorReading.java`
- `DeviceEvent.java`

### Repository

- `AlertRepository.java`
- `SensorReadingRepository.java`
- `DeviceEventRepository.java`
- `MonitoringLockRepository.java`
- `MachineSlotRepository.java`

### DTO & Mapper

- `AlertResponse.java`
- `MonitoringOverviewResponse.java`
- `MachineMonitoringResponse.java`
- `SensorReadingResponse.java`
- `DeviceEventResponse.java`
- `MonitoringMapper.java`

### Service

- `AlertService.java`
- `MonitoringService.java`
- `StockAlertService.java`

### Event Handler & Scheduler

- `MonitoringEventHandler.java`
- `HeartbeatMonitor.java`
- `StockAlertJob.java`
- `InventoryAlertEventHandler.java`

### Controller

- `AlertController.java`
- `MonitoringController.java`

### MQTT & Exception Handling

- `MqttMessageRouter.java`
- `GlobalExceptionHandler.java`

### Configuration

- `application.properties`
- `application-cloud.properties`
- `application-integration.properties`

### Unit Test

- `AlertServiceTest.java`
- `MonitoringServiceTest.java`
- `HeartbeatMonitorTest.java`
- `StockAlertServiceTest.java`
- `StockAlertJobTest.java`
- `InventoryAlertEventHandlerTest.java`

### Controller Security Test

- `AlertControllerSecurityTest.java`
- `MonitoringControllerSecurityTest.java`

### Integration Test

- `MonitoringIntegrationTest.java`
- `MonitoringMqttIntegrationTest.java`

### Regression Test Adjustments

- `DispenseIntegrationTest.java`
- `DispenseMqttIntegrationTest.java`

## 3. Luồng xử lý & Vòng đời Alert

### 3.1. Heartbeat Monitoring

`MonitoringEventHandler` nhận sự kiện `Heartbeat` từ module MQTT.

- Kiểm tra `machineId` và `deviceIdentity`.
- Sử dụng `PESSIMISTIC_WRITE` để khóa bản ghi máy trong quá trình xử lý.
- Kiểm tra thứ tự thời gian của heartbeat.
- Cập nhật `lastPingAt`.
- Chuyển `connectionStatus` sang `ONLINE` khi nhận heartbeat hợp lệ.
- Tự động resolve cảnh báo `MACHINE_OFFLINE` khi máy kết nối trở lại.
- Không thay đổi `operationalStatus`.

### 3.2. Offline Detection

`HeartbeatMonitor` định kỳ kiểm tra các máy không gửi heartbeat trong khoảng thời gian cho phép.

- Mặc định ngưỡng offline là 90 giây.
- Mặc định chu kỳ kiểm tra là 30 giây.
- Kiểm tra lại trạng thái máy trong transaction trước khi cập nhật.
- Chuyển `connectionStatus` sang `OFFLINE`.
- Tạo cảnh báo `MACHINE_OFFLINE` nếu chưa có cảnh báo đang hoạt động.
- Không thay đổi `operationalStatus`.

### 3.3. Telemetry Monitoring

- Tiếp nhận dữ liệu cảm biến từ MQTT thông qua Spring Events.
- Kiểm tra thông tin định danh máy và slot liên quan.
- Lưu dữ liệu hợp lệ vào bảng `sensor_readings`.
- Lưu timestamp theo UTC.
- Không ghi đè `currentVolumeMl` từ dữ liệu cảm biến.
- Không tự động thay đổi trạng thái vận hành của máy.

### 3.4. Inventory Mismatch

Khi nhận dữ liệu cảm biến dung tích nước hoa:

- So sánh giá trị cảm biến với `currentVolumeMl` trong database.
- Nếu độ chênh lệch vượt ngưỡng cho phép, tạo cảnh báo `INVENTORY_MISMATCH`.
- Ngưỡng sai lệch mặc định là 15 ml và có thể cấu hình.
- Không tạo thêm cảnh báo cùng loại đang hoạt động cho cùng đối tượng.
- Giữ nguyên dữ liệu tồn kho của hệ thống.

### 3.5. Low Stock & Empty Slot

`StockAlertJob` kết hợp với `StockAlertService` để kiểm tra tồn kho.

- Sử dụng `lowStockThresholdMl` của từng slot thay vì ngưỡng cố định dùng chung.
- Tạo cảnh báo `LOW_STOCK` khi dung tích đạt ngưỡng tồn kho thấp.
- Tạo cảnh báo `EMPTY_SLOT` khi slot hết nước hoa.
- Đối soát cảnh báo khi tồn kho thay đổi.
- Tự động xử lý cảnh báo tồn kho không còn phù hợp với trạng thái hiện tại.
- Không trực tiếp thay đổi `currentVolumeMl`.

`InventoryAlertEventHandler` tiếp nhận sự kiện `InventoryChanged` sau khi transaction cập nhật tồn kho đã commit thành công để đối soát cảnh báo.

### 3.6. Device Fault Monitoring

Khi nhận sự kiện `DeviceFault`:

- Kiểm tra định danh thiết bị.
- Lưu thông tin lỗi vào bảng `device_events`.
- Lưu `eventCode`, `severity`, `message` và timestamp.
- Tạo cảnh báo `DEVICE_ERROR`.
- Bảo toàn mức độ nghiêm trọng của sự kiện lỗi.
- Liên kết cảnh báo với bản ghi `device_events` thông qua `device_event_id`.
- Các sự kiện lỗi hợp lệ tiếp tục được ghi nhận vào lịch sử.
- Không tạo trùng cảnh báo `DEVICE_ERROR` đang hoạt động.
- Không tự động thay đổi trạng thái kết nối, trạng thái vận hành hoặc tồn kho.

### 3.7. Device ACK & Result

- Tiếp nhận sự kiện `DeviceAck` và `DeviceResult` thông qua Spring Events.
- Ghi nhận thông tin sự kiện thiết bị phục vụ monitoring.
- Không thay thế logic xử lý Dispense Command của các module liên quan.

### 3.8. Alert Types

| Alert Type | Mô tả |
|---|---|
| `LOW_STOCK` | Dung tích nước hoa đạt ngưỡng tồn kho thấp |
| `EMPTY_SLOT` | Slot đã hết nước hoa |
| `MACHINE_OFFLINE` | Máy không gửi heartbeat trong thời gian cho phép |
| `DEVICE_ERROR` | Thiết bị gửi sự kiện báo lỗi |
| `INVENTORY_MISMATCH` | Dung tích cảm biến sai lệch so với tồn kho hệ thống |

### 3.9. Alert Lifecycle

Các trạng thái cảnh báo:

- `OPEN`
- `ACKNOWLEDGED`
- `RESOLVED`
- `DISMISSED`

Các chuyển đổi hợp lệ:

- `OPEN` → `ACKNOWLEDGED`
- `OPEN` → `RESOLVED`
- `OPEN` → `DISMISSED`
- `ACKNOWLEDGED` → `RESOLVED`
- `ACKNOWLEDGED` → `DISMISSED`

`RESOLVED` và `DISMISSED` là trạng thái kết thúc. Các chuyển đổi không hợp lệ bị từ chối.

Cảnh báo đang hoạt động bao gồm `OPEN` và `ACKNOWLEDGED`.

## 4. API Endpoints

### 4.1. Monitoring API

| Method | Endpoint | Chức năng |
|---|---|---|
| GET | `/api/v1/monitoring/overview` | Tổng quan monitoring |
| GET | `/api/v1/monitoring/machines/{machineId}` | Trạng thái monitoring của máy |
| GET | `/api/v1/monitoring/machines/{machineId}/sensor-readings` | Lịch sử dữ liệu cảm biến |
| GET | `/api/v1/monitoring/machines/{machineId}/device-events` | Lịch sử sự kiện thiết bị |

### 4.2. Alert API

| Method | Endpoint | Chức năng |
|---|---|---|
| GET | `/api/v1/alerts` | Danh sách cảnh báo |
| POST | `/api/v1/alerts/{id}/acknowledge` | Xác nhận cảnh báo |
| POST | `/api/v1/alerts/{id}/resolve` | Giải quyết cảnh báo |
| POST | `/api/v1/alerts/{id}/dismiss` | Bỏ qua cảnh báo |

### 4.3. Security & Tenant Isolation

- Sử dụng cơ chế xác thực JWT hiện có của hệ thống.
- Kiểm tra quyền truy cập theo RBAC.
- Giới hạn truy vấn dữ liệu theo phạm vi tenant được phép.
- Kiểm tra quyền truy cập tài nguyên trước khi thực hiện thao tác.
- Từ chối yêu cầu không có quyền truy cập.
- Xử lý lỗi API thông qua cơ chế exception handling chung của backend.
- Kiểm thử các trường hợp unauthorized, forbidden và truy cập sai tenant.

## 5. Giới hạn trách nhiệm & Giả định

- Không triển khai IoT Simulator trong TASK-027.
- Không thay đổi logic trừ kho `currentVolumeMl`.
- Không thay đổi nghiệp vụ Order, Payment hoặc Dispense Command.
- Không triển khai giao diện Frontend trong task này.
- Sử dụng các IoT contract của TASK-022.
- Điều chỉnh mapping trong `MqttMessageRouter` để bảo đảm đúng contract `DeviceFault`.
- Sử dụng schema database hiện có cho các bảng monitoring.
- Những điều chỉnh trong Dispense Integration Test phục vụ cô lập dữ liệu kiểm thử, không thay đổi nghiệp vụ Dispense.

## 6. Configuration

### 6.1. Environment Variables

| Environment Variable | Default | Description |
|---|---|---|
| `MONITORING_SCHEDULER_ENABLED` | false | Enable/disable monitoring schedulers |
| `MONITORING_HEARTBEAT_OFFLINE_THRESHOLD_SECONDS` | 90 | Heartbeat offline threshold |
| `MONITORING_HEARTBEAT_CHECK_INTERVAL_MS` | 30000 | Heartbeat check interval |
| `MONITORING_STOCK_CHECK_INTERVAL_MS` | 60000 | Stock check interval |
| `MONITORING_INVENTORY_MISMATCH_TOLERANCE_ML` | 15 | Inventory mismatch tolerance |

### 6.2. Local Development

Bật monitoring scheduler khi cần kiểm tra luồng offline detection và stock monitoring:

```powershell
$env:MONITORING_SCHEDULER_ENABLED = "true"

.\mvnw.cmd spring-boot:run
```

Cần cấu hình database và MQTT broker phù hợp với môi trường local.

### 6.3. Cloud Environment

Monitoring scheduler mặc định được tắt trong môi trường cloud dùng chung.

Chỉ bật scheduler trên backend instance được chỉ định để hạn chế nhiều instance cùng thực hiện background jobs.

Các secret và thông tin kết nối được cung cấp thông qua biến môi trường.

### 6.4. Integration Test Environment

```properties
dispense.scheduler.enabled=false
monitoring.scheduler.enabled=false
scentstation.mqtt.enabled=false
```

- Background scheduler được tắt mặc định.
- MQTT thực được tắt mặc định đối với Integration Test thông thường.
- Các MQTT Integration Test chuyên biệt chủ động bật MQTT.
- Các test sử dụng database kiểm thử riêng, không sử dụng database production/cloud dùng chung.

## 7. Regression Fixes

Trong lần chạy Full Backend Regression đầu tiên, phát hiện 13 test thất bại.

### 7.1. Dispense Integration Test

Nguyên nhân liên quan đến việc test phụ thuộc vào trạng thái ONLINE có sẵn của máy trong database kiểm thử.

Thay đổi:

- Chọn machine và slot đủ điều kiện nghiệp vụ.
- Lưu trạng thái ban đầu của machine và slot.
- Chủ động chuẩn bị trạng thái ONLINE trước khi chạy test.
- Khôi phục các trạng thái đã lưu sau khi chạy test.

### 7.2. MQTT Integration Test

Phát hiện hiện tượng dữ liệu MQTT bị xử lý trùng khi chạy nhiều Spring Application Context.

Thay đổi:

- Tắt MQTT mặc định trong integration profile.
- Chỉ bật MQTT cho các test cần broker thực.
- Điều chỉnh chuẩn bị và khôi phục dữ liệu kiểm thử.
- Kiểm tra lại các nhóm Dispense và Monitoring khi chạy chung.

Sau khi điều chỉnh, toàn bộ 849 backend test đã chạy thành công.

## 8. Testing & Verification

### 8.1. Service & Scheduler Unit Tests

| Test Group | Result |
|---|---|
| Alert Service |
PASS |
| Monitoring Service | PASS |
| Heartbeat Monitor | PASS |
| Stock Alert Service | PASS |
| Stock Alert Job | PASS |
| Inventory Alert Event Handler | PASS |
| Total | 43/43 PASS |

### 8.2. Controller Security Tests

| Test Class | Result |
|---|---|
| AlertControllerSecurityTest | 20/20 PASS |
| MonitoringControllerSecurityTest | 11/11 PASS |
| Total | 31/31 PASS |

### 8.3. Database Integration Tests

| Test Class | Result |
|---|---|
| MonitoringIntegrationTest | 21/21 PASS |

### 8.4. MQTT & Regression Tests

| Test Group | Result |
|---|---|
| MqttGatewayIntegrationTest | 1/1 PASS |
| MonitoringMqttIntegrationTest | 6/6 PASS |
| DispenseMqttIntegrationTest | 3/3 PASS |
| Combined MQTT Regression | 9/9 PASS |
| DispenseIntegrationTest | 8/8 PASS |
| Multi-context Regression | 56/56 PASS |

Các nhóm kiểm thử có thể chứa những test đã xuất hiện trong nhóm khác. Không cộng các kết quả này để tính tổng số test của backend.

### 8.5. Manual MQTT Verification

Kiểm thử thông qua Docker Mosquitto, PowerShell và MySQL Workbench.

| Scenario | Result |
|---|---|
| Heartbeat timeout chuyển máy OFFLINE | PASS |
| Heartbeat hợp lệ chuyển máy ONLINE | PASS |
| Tự động resolve MACHINE_OFFLINE | PASS |
| Lưu temperature telemetry | PASS |
| Lưu liquid level telemetry | PASS |
| Tạo INVENTORY_MISMATCH | PASS |
| Không ghi đè tồn kho từ telemetry | PASS |
| Không tạo trùng INVENTORY_MISMATCH | PASS |
| Lưu DEVICE_FAULT vào device_events | PASS |
| Tạo DEVICE_ERROR | PASS |
| Bảo toàn severity của device fault | PASS |
| Liên kết alert với device_event | PASS |
| Không tạo trùng DEVICE_ERROR đang hoạt động | PASS |
| Từ chối MQTT message có deviceIdentity sai | PASS |
| Không thay đổi operationalStatus | PASS |

### 8.6. Full Backend Regression

Command:

```powershell
$env:RUN_INTEGRATION_TESTS = "true"
$env:MQTT_INTEGRATION_TEST = "true"

.\mvnw.cmd clean test
```

Final result:

```text
Tests run: 849
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

| Metric | Result |
|---|---|
| Total Tests | 849 |
| Passed | 849 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Pass Rate | 100% |
| Execution Time | 1 minute 08 seconds |
| Verification Date | 2026-12-04 |

## 9. Build Verification

Command:

```powershell
.\mvnw.cmd package "-DskipTests"
```

Result:

```text
BUILD SUCCESS
```

Generated artifact:

```text
backend/target/scentstation-backend-0.0.1-SNAPSHOT.jar
```

- Artifact size: 61,770,260 bytes.
- Build time: 24.095 seconds.
- Spring Boot executable JAR packaging: successful.
- Verification date: 2026-12-04.

## 10. Implementation Status

- [x] IoT event processing.
- [x] Heartbeat monitoring.
- [x] Offline detection.
- [x] Sensor readings persistence.
- [x] Device events persistence.
- [x] Inventory mismatch detection.
- [x] Low stock and empty slot alerts.
- [x] Inventory event integration.
- [x] Device fault monitoring.
- [x] Alert severity and event association.
- [x] Alert deduplication.
- [x] Alert lifecycle.
- [x] Monitoring REST API.
- [x] Alert REST API.
- [x] RBAC and tenant isolation testing.
- [x] Unit tests.
- [x] Controller security tests.
- [x] Database integration tests.
- [x] Real MQTT verification.
- [x] Full backend regression — 849/849 PASS.
- [x] Build executable JAR.
- [ ] Final Git review and commit.
- [ ] Push changes to integration branch.
- [ ] Update Draft Pull Request.

Branch: `feature/sprint5-backend-integration`

Status: Implementation and testing completed. Pending final commit, push and pull request review.