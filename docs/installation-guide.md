# Hướng dẫn cài đặt

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Chuẩn bị
Windows PowerShell, Git, JDK 21, Node/npm tương thích Vite 8, MySQL 8.x và MySQL Workbench, Docker Desktop chạy Linux containers. Maven Wrapper có sẵn. Kiểm tra:
```powershell
java -version
node -v
npm -v
docker version
git --version
```

## 2. Source và DB local
Clone repo hoặc dùng bản đang có. Trong MySQL Workbench local, chạy `database/schema.sql` trên schema mới, sau đó `database/seed.sql` nếu muốn dữ liệu demo. Không chạy seed lại trên database có dữ liệu. Kiểm tra 21 bảng bằng information_schema. Tạo user ứng dụng quyền phù hợp trên `scentstation` thay vì dùng root. Không cần tạo `scentstation_test` thường trực.

## 3. Broker
Tại thư mục gốc, copy `infra/mosquitto/config/aclfile.example` thành `aclfile` nếu chưa có. Dùng mosquitto_passwd tạo passwordfile cho tài khoản backend và machine ID. Ví dụ khởi tạo mới (không chạy `-c` nếu file đã tồn tại):
```powershell
$cfg = (Resolve-Path .\infra\mosquitto\config).Path
docker run --rm -it -v "${cfg}:/mosquitto/config" eclipse-mosquitto:2 mosquitto_passwd -c /mosquitto/config/passwordfile scentstation-backend
docker run --rm -it -v "${cfg}:/mosquitto/config" eclipse-mosquitto:2 mosquitto_passwd /mosquitto/config/passwordfile 1
docker compose -f compose.mqtt.yml up -d
```
Kiểm tra quyền file và docker logs nếu broker không lên. Không dùng mật khẩu thật trong lệnh/history.

## 4. Frontend
```powershell
cd frontend
npm ci
Copy-Item .env.example .env
```
Nếu `.env` đã có, giữ nguyên. Cấu hình machine ID/code theo DB. Vite dev proxy `/api` đến 8080.

## 5. Cloud và simulator
Copy `backend/.env.cloud.example` thành `.env.cloud` nếu chưa có; điền URL/username/password/JWT/Kiosk secret của môi trường được cấp, không gửi ảnh secret. Simulator cần JDK 21, broker, machine ID và device identity đúng bản ghi máy. Xem run-guide để chạy.


## 6. Xác minh từng lớp sau cài đặt
| Lớp | Lệnh/thao tác | Kỳ vọng |
|---|---|---|
| Java | `java -version` | JDK 21 |
| Wrapper | `cd backend; .\mvnw.cmd -v` | Java 21 và Maven chạy được |
| MySQL | `Test-NetConnection 127.0.0.1 -Port 3306` | TcpTestSucceeded True |
| Docker | `docker info` | Docker Engine hoạt động |
| MQTT | `docker compose -f compose.mqtt.yml ps` từ root | Broker running |
| API | `curl.exe -i http://localhost:8080/api/v1/health` | HTTP 200 |
| UI | `http://localhost:5173/login` | Trang đăng nhập |
| Device | Connect trong simulator | Heartbeat đúng machine và identity |

## 7. Chuẩn bị MySQL local
Chỉ chạy SQL schema/seed trên môi trường mới đã xác định đúng server. Với database đã tồn tại, backup và kiểm tra migration cần áp dụng. Kiểm tra số bảng:
```sql
SELECT COUNT(*) AS total_tables
FROM information_schema.tables
WHERE table_schema = 'scentstation' AND table_type = 'BASE TABLE';
```
Kỳ vọng 21 bảng. Không DROP schema đang dùng để sửa lỗi test. Cloud schema `main` dùng DDL tương ứng môi trường cloud; không chạy nguyên file có `USE scentstation` lên cloud. Dùng tài khoản ứng dụng giới hạn quyền trên schema được cấp; tài khoản triển khai migration riêng nếu cần.

## 8. Tạo JWT secret không in ra màn hình
```powershell
$bytes = New-Object byte[] 64
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```
Tạo secret riêng cho Kiosk và môi trường cloud theo yêu cầu cấu hình. Secret test dùng `TEST_JWT_SECRET`. Không dùng lại secret giữa các môi trường. Thay secret làm token cũ không còn hợp lệ.

## 9. Troubleshooting
| Triệu chứng | Kiểm tra | Hướng xử lý |
|---|---|---|
| Missing CLOUD_JWT_SECRET | Profile cloud và env | Nạp đúng env, không hardcode |
| Access denied MySQL | Server/schema/user | Sửa quyền hoặc mật khẩu đúng môi trường |
| Schema validation fail | DDL và migration | Đối chiếu schema, không đổi ddl-auto sang update để che lỗi |
| Missing TEST_JWT_SECRET | Terminal test | Sinh secret test riêng |
| Integration skipped | RUN_INTEGRATION_TESTS, MQTT_INTEGRATION_TEST | Bật cờ theo testing-document |
| Machine offline | Broker, identity, heartbeat | Khôi phục kết nối; không UPDATE ONLINE thủ công |
| Không ghi được refill | Fresh telemetry, lock, active order | Đọc bằng chứng và lịch sử trước retry |
| 401/403 | Token và role | Đăng nhập đúng tài khoản; kiểm tra backend guard |
| Vite không gọi API | API base, proxy, backend port | Kiểm tra Network tab và health |

## 10. Gỡ cài đặt an toàn
Dừng tiến trình dev và simulator, dừng broker nếu không còn dùng. Chỉ xóa build artifact có thể tái tạo. Giữ SQLite evidence, DB và backup nếu còn giao dịch cần đối soát. Không chạy Docker prune toàn hệ thống vì có thể ảnh hưởng dự án khác.
