# Hướng dẫn triển khai (kế hoạch)

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Trạng thái hiện tại
Đã có MySQL Cloud theo lịch sử dự án; chưa có bằng chứng deploy Backend, Frontend, MQTT công khai. Tài liệu này là hướng triển khai staging/demo, không tuyên bố production ready.

## 2. Kiến trúc đề xuất
Frontend static hosting + reverse proxy HTTPS, Spring Boot JAR chạy dịch vụ, MySQL Cloud qua TLS, MQTT broker qua TLS; JavaFX Simulator ở máy cửa hàng. Dùng origin chung cho `/api` hoặc cấu hình CORS phù hợp; Vite proxy chỉ có ở dev. SPA cần fallback về index.html cho route frontend, không rewrite API.

## 3. Build
```powershell
cd backend
.\mvnw.cmd clean package
cd ..\frontend
npm ci
npm run build
```
Chạy full regression theo testing-document trước build; deploy JAR trong target và frontend/dist. VITE_* là biến build-time công khai, không đặt secret trong đó. Backend dùng biến cloud từ secret store. Profile cloud mặc định tắt MQTT/scheduler; nếu có một instance dispatch đã xác định, bật CLOUD_MQTT_ENABLED, CLOUD_DISPENSE_SCHEDULER_ENABLED và MONITORING_SCHEDULER_ENABLED theo thiết kế. Không dùng run-cloud.ps1 hiện tại vì nó ép demo và localhost.

## 4. Điều kiện trước khi public
- Backup DB; verify 21 bảng, migration có kiểm soát; không chạy seed demo lên DB production.
- TLS HTTPS/MQTT, ACL, firewall, rotation JWT/Kiosk/MQTT/DB credentials, password demo; không public broker port 1883 plaintext.
- Review test authorization endpoints, legacy refill API, CORS, rate limiting và machine connection override; không vô hiệu guard để demo.
- Tách staging demo khỏi dữ liệu thật; tắt profile demo và demo flag khi production. Kiosk hiện phụ thuộc demo capability, nên production mua hàng chưa sẵn sàng nếu chưa có gateway thật và UI tương ứng.
- Giám sát CPU/DB pool, MQTT lag, log, alert và scheduler; backup/restore có kiểm thử.

## 5. Smoke test và rollback
Kiểm tra HTTPS, login từng role, tenant isolation, health, catalog, MQTT online, order demo, timeout/refill trên staging. Nếu lỗi, dừng dispatch trước rollback, khôi phục artifact phiên bản trước; không tự rollback dữ liệu phát sinh hoặc replay lệnh vật lý. Ghi release commit, cấu hình không chứa secret và kết quả smoke test. Hosting, domain, CI/CD và chi phí chưa được lựa chọn.


## 5. Release checklist chi tiết (chưa phải chứng nhận production)
- [ ] Chốt commit, xác nhận sạch working tree và không chứa secret.
- [ ] Backup MySQL, thử restore trên môi trường tách biệt.
- [ ] Đối chiếu 21 bảng và các constraint; Hibernate validate.
- [ ] Chạy backend regression đủ cờ, simulator test, lint và build.
- [ ] Đóng gói JAR và frontend dist theo hướng dẫn; kiểm tra checksum release.
- [ ] Cấu hình HTTPS, CORS, broker authentication/ACL/TLS và firewall.
- [ ] Tắt demo/mock khi không phải môi trường thử nghiệm; review endpoint test.
- [ ] Kiểm tra chỉ một dispatcher quản lý cùng thiết bị.
- [ ] Smoke test login, tenant scope, catalog, MQTT và ghi nhận tồn kho.
- [ ] Lưu kết quả, owner vận hành và phương án rollback.

## 6. Runbook rollback
1. Tạm ngừng nhận đơn mới nếu cần; bảo toàn trạng thái các đơn đang xử lý.
2. Lưu log, audit và SQLite evidence. Kiểm tra giao dịch tài chính và vật lý độc lập.
3. Khôi phục artifact phiên bản trước nếu schema tương thích. Nếu không, dùng migration rollback đã kiểm chứng hoặc restore có đánh giá mất dữ liệu.
4. Chạy health và smoke test. Đối soát lệnh chưa rõ trước khi mở bán.
5. Không khôi phục bằng cách replay tất cả command cũ. Không reset inventory bằng seed.

## 7. Hạ tầng chưa chốt
Cloud MySQL đã được nhóm dùng cho demo; chưa xác nhận hosting backend, frontend, broker public, domain, CI/CD hay gateway thật. Tài liệu triển khai là kế hoạch và gate, không phải biên bản deploy thành công.
