# Hướng dẫn chạy hệ thống

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Local demo
Mỗi tiến trình dùng terminal riêng. Broker từ root:
```powershell
docker compose -f compose.mqtt.yml up -d
```
Backend từ root (chỉ local demo; không dùng secret cloud):
```powershell
cd backend
$env:DB_USERNAME=Read-Host 'MySQL username'
$env:DB_PASSWORD=Read-Host 'MySQL password'
$env:JWT_SECRET=Read-Host 'JWT secret (base64 đủ dài)'
$env:KIOSK_TOKEN_SECRET=Read-Host 'Kiosk secret riêng (ít nhất 32 byte UTF-8)'
$env:MQTT_ENABLED='true'
$env:MQTT_USERNAME='scentstation-backend'
$env:MQTT_PASSWORD=Read-Host 'MQTT backend password'
$env:MONITORING_SCHEDULER_ENABLED='true'
$env:APP_KIOSK_DEMO_PAYMENT_ENABLED='true'
$env:APP_KIOSK_DEMO_MACHINE_ID='1'
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```
Dùng terminal riêng không kế thừa cloud env. Không hiển thị bí mật khi chia sẻ log. Máy demo ID 1 chỉ là ví dụ; xác nhận DB trước chạy.

## 2. Cloud DB demo từ máy local
```powershell
cd backend
.\run-cloud.ps1
```
Script hiện ép profile `cloud,demo`, MQTT localhost và scheduler true, demo machine 1. Chỉ một backend thực hiện dispatch trên DB/máy đó. Không dùng script này như production launcher.

## 3. Frontend và Simulator
```powershell
cd frontend
npm run dev
```
Terminal khác từ root:
```powershell
cd iot/simulator
.\mvnw.cmd javafx:run '-Djavafx.args=--machine-id=1 --device-identity=scent-device-0001'
```
Simulator nhập broker tcp://localhost:1883, username 1, password thiết bị, NORMAL, Connect. Không xóa SQLite cũ khi còn lệnh chưa đối soát. Đồng bộ đúng slot ID, dung tích, sức chứa trước demo.

## 4. Kiểm tra
```powershell
curl.exe -i http://localhost:8080/api/v1/health
curl.exe -i http://localhost:8080/api/v1/kiosk/machines/1/catalog
```
Web: http://localhost:5173/login và http://localhost:5173/kiosk/fragrances. Nếu 409 offline, kiểm tra heartbeat DB UTC, MQTT log, identity và broker credentials. Nếu telemetry stale/backlog, kiểm tra thời gian máy, delay xử lý, interval và DB latency. Không sửa ONLINE bằng SQL để bỏ qua nguyên nhân. Nếu refill request timeout kiểm tra lịch sử trước retry.


## 5. Quy trình chạy demo từng terminal
| Terminal | Working directory | Tiến trình |
|---|---|---|
| 1 | Root | Docker Compose MQTT |
| 2 | backend | Local hoặc cloud demo backend (chọn một) |
| 3 | frontend | Vite |
| 4 | iot/simulator | JavaFX |

Thứ tự xác minh: broker → backend health → simulator ONLINE → catalog → giao dịch thử. Sau khi demo, kiểm tra không còn lệnh đang chạy hoặc đơn chưa xử lý trước khi dừng simulator/backend. Nếu đang đối soát thì lưu UUID và bằng chứng trước.

## 6. Kiểm tra một đơn bằng SQL chỉ đọc
```sql
SELECT o.id AS order_id, o.status AS order_status,
       p.id AS payment_id, p.status AS payment_status, p.amount,
       c.id AS command_id, c.status AS command_status, c.command_token
FROM orders o
LEFT JOIN payments p ON p.order_id = o.id
LEFT JOIN dispense_commands c ON c.order_id = o.id
WHERE o.id = 14;
```
Thay ID theo ca kiểm thử và chọn schema đúng môi trường. Nhiều payment/command có thể tạo nhiều dòng JOIN; không dùng truy vấn này để cộng doanh thu. Không sửa trạng thái bằng SQL để ép test PASS.
