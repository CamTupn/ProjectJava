# Báo cáo tổng hợp dự án

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Thành quả
ScentStation tích hợp web quản trị, kiosk, backend, MySQL và IoT simulator MQTT. Luồng mua thử nghiệm, lỗi thiết bị, timeout trước/sau xịt, offline, đối soát, hoàn mock, khóa khe và refill đã được thực hiện trong quá trình kiểm thử thủ công. Hệ thống giữ 21 bảng; tận dụng audit và maintenance logs cho xác minh, recovery và refill lock.

## 2. Mốc chất lượng
Backend 1131 tests pass không skip, Simulator 30 pass, frontend build/lint exit 0 trước cleanup. Tích hợp 9 commit đã merge `85d0d67`. Test DB chuyển sang Testcontainers MySQL 8.4, cách ly dữ liệu local/cloud. Hệ thống có DB cloud nhưng app cloud chưa được xác nhận triển khai.

## 3. Giới hạn
Tiền mock không phải doanh thu thật; simulator không phải đo vật lý. Cần review API legacy, quyền kết nối máy, test endpoints, seed và secret trước public. Work inbox polling, không phải push. Vite bundle warning chưa tối ưu. Không khẳng định SLA hoặc production readiness.

## 4. Bước tiếp theo
Review cleanup patch → full regression → UAT → commit docs/cleanup riêng → merge → deploy staging → smoke test. Gateway thật và phần cứng thật là phạm vi mở rộng. Tham khảo feature-checklist để đánh dấu tiến độ có bằng chứng.


## 5. Kết quả và giới hạn
| Thành phần | Bằng chứng trước cleanup | Việc còn lại |
|---|---|---|
| Backend | 1131 test, 0 failure/error/skip | Regression sau cleanup |
| Simulator | 30 test, 0 failure/error/skip | Kiểm thử hardware thật nếu có |
| Frontend | Build/lint exit 0 | Code splitting và UAT cuối |
| Database | 21 bảng; integration MySQL 8.4 container | Backup/restore và migration release |
| Payment | Mock success/refund/expiry | Gateway và refund tiền thật chưa nghiệm thu |
| Deployment | Cloud DB demo | Hosting app, TLS, smoke test production |

## 6. Bàn giao
Bộ tài liệu V2 dùng mã yêu cầu FR hiện có, bổ sung danh mục class/DTO/test trích từ snapshot. Review với nhóm trước khi gắn tag release. Không đồng nhất có source với nghiệm thu mọi trường hợp. Không ghi secret, thông tin tài khoản thật hoặc dữ liệu cá nhân vào tài liệu.
