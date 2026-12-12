# ScentStation IoT Device Simulator (JavaFX)

Ứng dụng Desktop độc lập mô phỏng phần cứng thiết bị IoT (ESP32, máy bơm, vòi xịt, bình chứa nước hoa và cảm biến mức dung dịch) cho hệ thống **ScentStation — TASK-037**.

Simulator giao tiếp với Spring Boot Backend thông qua MQTT, sử dụng SQLite để lưu trữ trạng thái bình chứa và lịch sử xử lý lệnh.

## 1. Tính năng chính

- Giao diện Desktop sử dụng JavaFX.
- Kết nối MQTT với Authentication và ACL.
- Gửi Heartbeat định kỳ.
- Gửi Telemetry nhiệt độ và mức dung dịch của từng Slot.
- Tiếp nhận và xử lý Dispense Command từ Backend.
- Phản hồi DISPENSE_ACK và DISPENSE_RESULT.
- Mô phỏng trạng thái máy bơm và vòi xịt.
- Lưu trữ tồn kho và lịch sử Command bằng SQLite.
- Chống thực hiện trùng Command (Idempotency).
- Khôi phục dữ liệu sau khi khởi động lại.
- Tự động lưu và khôi phục cấu hình thiết bị.
- Không lưu mật khẩu MQTT vào file cấu hình cục bộ.
- Hỗ trợ các kịch bản lỗi phục vụ kiểm thử tích hợp.

## 2. Kiến trúc hệ thống

```text
Frontend / Kiosk
       |
       | REST API
       v
Spring Boot Backend <----> MySQL
       |
       | MQTT
       v
Eclipse Mosquitto Broker
       |
       | MQTT
       v
JavaFX IoT Simulator <----> SQLite
```

Simulator hoạt động như một thiết bị IoT độc lập, không truy cập trực tiếp database MySQL của Backend.

## 3. Yêu cầu môi trường

- Java 21 (JDK 21).
- Docker Desktop.
- Eclipse Mosquitto MQTT Broker.
- Maven Wrapper (`mvnw` / `mvnw.cmd`).
- Spring Boot Backend và MySQL khi kiểm thử End-to-End.

Maven Wrapper được cung cấp sẵn trong thư mục `iot/simulator/`.

## 4. Khởi động MQTT Broker

Tại thư mục gốc của ProjectJava:

```powershell
docker compose -f compose.mqtt.yml up -d
```

Kiểm tra trạng thái container:

```powershell
docker ps --filter "name=scentstation-mosquitto"
```

Broker mặc định:

```text
tcp://localhost:1883
```

Thông tin Authentication và ACL được quản lý tại `infra/mosquitto/`.

Không sử dụng tài khoản MQTT Backend để kết nối Simulator. Mỗi thiết bị sử dụng tài khoản MQTT tương ứng với Machine ID được cấp quyền.

## 5. Build và chạy Unit Test

Trên Windows PowerShell:

```powershell
cd iot\simulator

.\mvnw.cmd clean compile
.\mvnw.cmd clean test
```

## 6. Khởi chạy Simulator

```powershell
.\mvnw.cmd javafx:run
```

Simulator sử dụng cấu hình mặc định nếu chưa có cấu hình cục bộ được lưu.

Có thể chỉ định Machine ID và Device Identity bằng tham số CLI:

```powershell
.\mvnw.cmd javafx:run '-Djavafx.args=--machine-id=1 --device-identity=scent-device-0001'
```

Machine ID và Device Identity phải khớp với thông tin thiết bị đã đăng ký trên Backend.

Khi chạy nhiều instance, cần sử dụng Machine ID, Device Identity, MQTT credentials và thư mục dữ liệu phù hợp cho từng thiết bị. Khả năng chạy nhiều instance đồng thời với cấu hình riêng chưa được kiểm thử hồi quy đầy đủ.

## 7. Cấu hình thiết bị

Ví dụ cấu hình Machine 1 trong môi trường kiểm thử:

| Trường | Giá trị |
|---|---|
| Broker URL | tcp://localhost:1883 |
| Machine ID | 1 |
| Device Identity | scent-device-0001 |
| MQTT Username | 1 |
| MQTT Password | Mật khẩu được cấp cho thiết bị |
| Scenario | NORMAL |

Sau khi nhập thông tin, bấm **Connect Device**.

Khi kết nối thành công, Simulator hiển thị trạng thái `ONLINE (1)` và bắt đầu gửi Heartbeat, Telemetry.

Tiêu đề cửa sổ được cập nhật theo Machine ID hiện tại.

## 8. Configuration Persistence

Sau khi kết nối MQTT thành công, Simulator tự động lưu cấu hình tại:

```text
iot/simulator/data/simulator-settings.properties
```

Các thông tin được lưu:

- Broker URL.
- Machine ID.
- Device Identity.
- MQTT Username.

Ví dụ:

```properties
mqtt.broker-url=tcp\://localhost\:1883
mqtt.username=1
simulator.device-identity=scent-device-0001
simulator.machine-id=1
```

Khi khởi động lại, Simulator tự động khôi phục cấu hình đã lưu.

**MQTT Password không được lưu vào file cấu hình.** Người dùng cần nhập lại mật khẩu khi khởi động ứng dụng.

## 9. SQLite Persistence

Dữ liệu được lưu riêng theo Machine ID:

```text
iot/simulator/data/simulator-<machineId>.db
```

Ví dụ:

```text
iot/simulator/data/simulator-1.db
```

SQLite lưu trữ:

- Danh sách Cartridge Slots.
- Dung tích tối đa.
- Dung tích còn lại.
- Trạng thái Slot.
- Lịch sử xử lý Command.
- Kết quả Command đã hoàn thành.

Dữ liệu được giữ lại sau khi đóng và mở lại ứng dụng.

Thư mục `data/` được loại trừ khỏi Git bằng `.gitignore`.

Không xóa file SQLite nếu muốn giữ lại tồn kho và lịch sử xử lý Command.

## 10. MQTT Communication Contract

### 10.1. MQTT Topics

| Topic | Hướng truyền | Mục đích |
|---|---|---|
| scentstation/{machineId}/command | Backend → Simulator | Gửi lệnh điều khiển |
| scentstation/{machineId}/status | Simulator → Backend | Heartbeat và Telemetry |
| scentstation/{machineId}/event | Simulator → Backend | ACK và RESULT |

### 10.2. Heartbeat

```json
{
  "type": "HEARTBEAT",
  "machineId": 1,
  "deviceIdentity": "scent-device-0001",
  "status": "ONLINE",
  "firmwareVersion": "esp32-sim-1.0.0",
  "timestamp": "2026-12-05T17:00:00Z"
}
```

### 10.3. Temperature Telemetry

```json
{
  "type": "TELEMETRY",
  "machineId": 1,
  "deviceIdentity": "scent-device-0001",
  "sensorType": "TEMPERATURE",
  "sensorValue": 24.5,
  "unit": "C",
  "timestamp": "2026-12-05T17:00:00Z"
}
```

### 10.4. Liquid Level Telemetry

```json
{
  "type": "TELEMETRY",
  "machineId": 1,
  "deviceIdentity": "scent-device-0001",
  "slotId": 1,
  "sensorType": "LIQUID_LEVEL",
  "sensorValue": 77.72,
  "unit": "ml",
  "timestamp": "2026-12-05T17:00:00Z"
}
```

### 10.5. Dispense Command

Ví dụ Command được Backend gửi:

```json
{
  "commandId": "98451679-1e83-4e31-9272-65391384da5b",
  "machineId": 1,
  "deviceIdentity": "scent-device-0001",
  "slotId": 1,
  "volumeMl": 0.12,
  "timestamp": "2026-12-05T17:00:00Z"
}
```

Simulator kiểm tra thông tin thiết bị, Slot và dung tích trước khi thực hiện lệnh.

### 10.6. Dispense ACK

```json
{
  "type": "DISPENSE_ACK",
  "eventId": "example-ack-id",
  "commandId": "98451679-1e83-4e31-9272-65391384da5b",
  "machineId": 1,
  "deviceIdentity": "scent-device-0001",
  "status": "ACCEPTED",
  "timestamp": "2026-12-05T17:00:00Z"
}
```

### 10.7. Dispense RESULT

Ví dụ kết quả thành công:

```json
{
  "type": "DISPENSE_RESULT",
  "eventId": "example-result-id",
  "commandId": "98451679-1e83-4e31-9272-65391384da5b",
  "machineId": 1,
  "deviceIdentity": "scent-device-0001",
  "slotId": 1,
  "status": "SUCCESS",
  "volumeDispensedMl": 0.12,
  "timestamp": "2026-12-05T17:00:01Z"
}
```

Các trường định danh Machine, Slot và giá trị cảm biến sử dụng kiểu dữ liệu số phù hợp với Backend MQTT Contract.

## 11. Simulation Scenarios

| Scenario | Hành vi mô phỏng |
|---|---|
| NORMAL | Xịt thành công, cập nhật tồn kho và trả RESULT |
| DEVICE_ERROR | Mô phỏng lỗi thiết bị hoặc máy bơm |
| TIMEOUT | Gửi ACK, mô phỏng máy bơm nhưng không gửi RESULT |
| TIMEOUT_BEFORE_DISPENSE | Không xịt, lưu FAILED và 0 ml tại SQLite, không gửi RESULT lần đầu |
| TIMEOUT_AFTER_DISPENSE | Xịt và trừ tồn kho, lưu SUCCESS tại SQLite, không gửi RESULT lần đầu |
| OFFLINE | Ngừng gửi Heartbeat và Telemetry |

### NORMAL

- Gửi ACK.
- Chuyển máy bơm sang DISPENSING.
- Mô phỏng quá trình xịt.
- Cập nhật tồn kho SQLite.
- Gửi RESULT SUCCESS.
- Trở về trạng thái IDLE.

### DEVICE_ERROR

- Mô phỏng lỗi phần cứng.
- Gửi kết quả FAILED với mã lỗi DEVICE_ERROR.
- Không trừ tồn kho.

### Kiểm thử hết nước hoa (không phải Simulation Scenario)

- Tạo khe thử nghiệm riêng trên Backend với tồn kho 0 ml, sau đó tạo khe tương ứng trong Simulator bằng ID khe từ Backend, dung tích 100 ml và lượng còn lại 0 ml.
- Dùng NORMAL; Kiosk phải chặn mua khe hết hàng.
- Nếu thiết bị nhận lệnh khi SQLite không đủ lượng yêu cầu hoặc khe có trạng thái EMPTY, trả FAILED với mã EMPTY_SLOT và 0 ml, không trừ tồn kho.
- Không ghi đè tồn kho của các khe đang phục vụ hoặc xóa dữ liệu SQLite.

### TIMEOUT

- Gửi ACK.
- Mô phỏng máy bơm hoạt động.
- Không gửi RESULT.
- Không trừ tồn kho SQLite trong kịch bản mô phỏng hiện tại.
- Backend xử lý Command quá hạn và chuyển sang UNCERTAIN.
- Order chuyển sang REVIEW để phục vụ đối soát.

Timeout mặc định của Backend là 30 giây, với chu kỳ kiểm tra 5 giây.

### OFFLINE

- Ngừng gửi Heartbeat và Telemetry.
- Backend phát hiện thiết bị mất kết nối thông qua Heartbeat Monitor.

## 12. Command Idempotency

Mỗi Command được nhận diện bằng Command ID duy nhất.

Nếu Simulator nhận lại Command đã hoàn thành:

1. Tra cứu kết quả trong SQLite.
2. Không kích hoạt máy bơm lần thứ hai.
3. Không trừ tồn kho lần thứ hai.
4. Gửi lại ACK và RESULT đã lưu.
5. Cập nhật Last Result trên giao diện.

Cơ chế này vẫn hoạt động sau khi khởi động lại Simulator.

Ví dụ kiểm thử:

| Giai đoạn | Tồn kho Slot 1 |
|---|---:|
| Trước Command | 77.84 ml |
| Sau Command đầu tiên | 77.72 ml |
| Sau Command trùng | 77.72 ml |
| Sau khi restart | 77.72 ml |
| Gửi lại Command sau restart | 77.72 ml |

## 13. End-to-End Testing

Luồng kiểm thử tích hợp:

```text
Create Order
    |
Create Payment
    |
Mock Payment Callback
    |
Backend Dispense Command
    |
MQTT Broker
    |
IoT Simulator
    |
ACK / RESULT
    |
Backend cập nhật Order và tồn kho
```

Các kịch bản đã kiểm thử trong môi trường local:

| Test case | Kết quả |
|---|---|
| MQTT Authentication & ACL | PASS |
| Heartbeat & Telemetry | PASS |
| Offline Detection | PASS |
| Online Recovery | PASS |
| Inventory Mismatch | PASS |
| Alert Deduplication | PASS |
| Normal Dispense | PASS |
| Device Error | PASS |
| Empty Cartridge Slot | PASS |
| Command Idempotency | PASS |
| SQLite Restart Recovery | PASS |
| Timeout Handling | PASS |
| Configuration Persistence | PASS |
| Window Title Update | PASS |
| Cached Last Result Update | PASS |

### Timeout Test Evidence

- Order ID: 764.
- Command ID: 301.
- Payment Status: SUCCESS.
- Command Status: UNCERTAIN.
- Order Status: REVIEW.
- ACK: Received.
- RESULT: Not received.
- Timeout thực tế: 31 giây.
- Tồn kho Slot 3: 37.00 ml, không thay đổi.

## 14. Automated Testing

### Simulator Tests

```powershell
cd iot\simulator
.\mvnw.cmd clean test
```

Các class kiểm thử:

- SimulatorConfigTest.java
- MqttMessageHandlerTest.java
- ProcessedCommandRepositoryTest.java
- DispenseCommandServiceTest.java
- MqttStatusContractTest.java

Kết quả:

```text
Tests run: 28
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

### Backend Regression

Chạy trong môi trường kiểm thử riêng, với MySQL và MQTT Broker đã được cấu hình.

```powershell
cd backend

$env:RUN_INTEGRATION_TESTS = "true"
$env:MQTT_INTEGRATION_TEST = "true"

.\mvnw.cmd clean verify
```

Cần thiết lập các biến môi trường database, JWT và MQTT phù hợp trước khi chạy.

Không chạy Integration Test trên database production hoặc database dùng chung của nhóm.

Kết quả:

```text
Tests run: 849
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

### Tổng kết Regression

| Module | Passed | Failed |
|---|---:|---:|
| JavaFX Simulator | 28 | 0 |
| Spring Boot Backend | 849 | 0 |
| Total | 877 | 0 |

Kết quả kiểm thử ghi nhận ngày 06/12/2026.

## 15. Security Notes

- Sử dụng MQTT Authentication và ACL.
- Mỗi thiết bị sử dụng thông tin xác thực riêng.
- Không lưu mật khẩu MQTT trong local settings.
- Không commit database SQLite hoặc cấu hình cục bộ.
- Không commit mật khẩu, JWT Secret hoặc file môi trường chứa credentials.
- Simulator không truy cập trực tiếp MySQL.
- Kiểm tra Machine ID và Device Identity khi xử lý dữ liệu thiết bị.

## 16. Known Limitations

- Kiểm thử hiện tại tập trung vào môi trường local.
- Simulator mô phỏng phần cứng, không thay thế kiểm thử ESP32 và máy bơm thực tế.
- Kịch bản TIMEOUT chưa mô phỏng việc tiêu hao dung dịch vật lý khi thiết bị đã xịt nhưng mất RESULT.
- Chưa kiểm thử hồi quy đầy đủ nhiều Simulator chạy đồng thời với các thư mục dữ liệu độc lập.
- Kết quả 877 test thành công không đồng nghĩa với độ bao phủ source code 100%.

## 17. TASK-037 Status

- Simulator Implementation: Completed.
- MQTT Backend Integration: Completed.
- SQLite Persistence: Completed.
- Configuration Persistence: Completed.
- Command Idempotency: Completed.
- Manual End-to-End Testing: Passed.
- Simulator Regression: 28/28 Passed.
- Backend Regression: 849/849 Passed.
- Pull Request & Merge: Pending.

**ScentStation Project — TASK-037 IoT Device Simulator Integration.**