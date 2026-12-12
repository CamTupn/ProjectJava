# Module bảo mật và phân quyền

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Xác thực
SecurityConfig cho phép login/health và các đường kiosk định danh; phần còn lại yêu cầu authenticated. JWT filter xây dựng principal chứa user/tenant/roles. API kiosk tạo đơn công khai nhưng đọc/thanh toán đơn cần token HMAC gắn order. Demo payment cần profile `demo`, cờ bật và máy đúng cấu hình. Không coi UI route guard là ranh giới bảo mật.

Không có đăng ký tài khoản công khai. Platform Super Admin cấp tài khoản tenant; Brand Admin cấp Ops, Tech và Inventory Staff trong tenant của mình. Không cấp Platform Super Admin qua API user thông thường.

## 2. Phân quyền nghiệp vụ
| Chức năng | Platform | Brand | Ops | Tech | Inventory |
|---|---|---|---|---|---|
| Quản trị tenant | Toàn hệ thống | Không | Không | Không | Không |
| Cấu hình danh mục tenant | Theo quyền | Có | Chủ yếu xem | Xem máy theo API | Xem tồn kho |
| Đơn/payment | Xem/quản lý theo API | Giám sát/xử lý được cấp | Xử lý trực tiếp | Không quản lý payment | Không |
| Yêu cầu xác minh | Không qua endpoint request | Có | Có | Không | Không |
| Tạo phiếu bảo trì thường, phân công, đóng | Không qua endpoint manage | Xem | Có | Không | Không |
| Gửi biên bản | Không | Không | Không | Phiếu được giao | Không |
| Quyết định biên bản | API cho phép | API cho phép một số outcome | Có | Không | Không |
| Refund UNKNOWN | Có nếu hợp lệ | Không | Có nếu hợp lệ | Không | Không |
| Refill evidence/lock/cancel/record | Có | Có | Có | Không | Có |
| Work inbox | Không | Giám sát | Điều phối | Việc được giao | Cảnh báo kho |

Bảng phân quyền là tóm tắt theo controller/service, không mở rộng quyền ngoài code. Đặc biệt Brand có thể phê duyệt kết quả xác minh thông thường theo backend; UNKNOWN goodwill chỉ Ops/Platform. Tech có API đổi connection-status và operational-status theo code, không nên nhầm với heartbeat thực tế. Ops có quyền vận hành, không phải quyền đổi connection-status. Không thấy phân quyền theo từng cửa hàng độc lập ngoài tenant trong WorkInboxController; cần kiểm chứng nếu yêu cầu phân vùng location.

## 3. MQTT
Username thiết bị bằng machine ID; ACL chỉ publish status/event của chính máy và subscribe command của chính máy. Backend tài khoản riêng. Identity, timestamp và machine/topic phải khớp. Không bật anonymous. Broker local bind loopback; triển khai remote cần TLS và network policy.

## 4. Kiểm soát triển khai
Không commit `.env.cloud`, passwordfile, ACL runtime, JWT/Kiosk secret, SQLite data. Seed chỉ demo; đổi mật khẩu mặc định, xoay secret đã lộ trong ảnh hoặc lịch sử nếu còn dùng. Endpoint `/api/v1/test/authorization/*` và API refill cũ còn tồn tại, cần review/hạn chế trước production. Không tắt validation/audit để sửa lỗi test.


## 5. Threat model và kiểm thử âm
| Rủi ro | Biện pháp/tiêu chí |
|---|---|
| IDOR qua ID của tenant khác | Server kiểm tra phạm vi khi đọc và ghi; test hai tenant |
| Gọi API ngoài role | Spring Security + service guard; test 401/403 và không đổi dữ liệu |
| Giả mạo token đơn | Kiểm tra token gắn order, từ chối token sai/hết hạn theo contract |
| Callback trùng | Kiểm tra idempotency và trạng thái payment |
| MQTT thiết bị giả | ACL theo machine ID, kiểm tra identity/topic/timestamp |
| Replay lệnh xịt | UUID, trạng thái và evidence; không tự phát lại khi UNKNOWN |
| Refills không thật | Lock, telemetry mới, dung tích dự kiến, audit |
| Secret lộ | Không ghi log/token/password, xoay secret, giới hạn quyền |

## 6. Thành phần bảo mật cần đọc khi review
- [`KioskTokenService`](../backend/src/main/java/com/scentstation/security/KioskTokenService.java)
- [`JwtAuthenticationFilter`](../backend/src/main/java/com/scentstation/filter/JwtAuthenticationFilter.java)
- [`MqttClientConfiguration`](../backend/src/main/java/com/scentstation/config/MqttClientConfiguration.java)
- [`MqttConfig`](../backend/src/main/java/com/scentstation/config/MqttConfig.java)
- [`PasswordEncoderConfig`](../backend/src/main/java/com/scentstation/config/PasswordEncoderConfig.java)
- [`SecurityConfig`](../backend/src/main/java/com/scentstation/config/SecurityConfig.java)
- [`TimeConfig`](../backend/src/main/java/com/scentstation/config/TimeConfig.java)
- [`CurrentUserPrincipal`](../backend/src/main/java/com/scentstation/common/security/CurrentUserPrincipal.java)
- [`CurrentUserService`](../backend/src/main/java/com/scentstation/common/security/CurrentUserService.java)
