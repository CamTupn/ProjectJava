# Đặc tả yêu cầu phần mềm (SRS)

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Phạm vi
Hệ thống web quản trị, kiosk công khai, API Spring Boot, MySQL, MQTT và simulator JavaFX/SQLite. Đối tượng dữ liệu quản lý theo tenant. URS là nguồn yêu cầu nghiệp vụ; bảng dưới là yêu cầu kỹ thuật có thể kiểm thử.

| ID | Yêu cầu chức năng | Điều kiện/kết quả |
|---|---|---|
| FR-01 | Xác thực JWT | Login, me, đổi mật khẩu; không có token hợp lệ bị từ chối |
| FR-02 | Quản trị tenant và user | Role hợp lệ; giới hạn tenant ở backend |
| FR-03 | CRUD địa điểm/sản phẩm/máy/khe | Kiểm tra liên kết, trạng thái, giá và dung tích; không xóa dữ liệu đang dùng tùy tiện |
| FR-04 | Kiosk catalog | Giá, lượng xịt, khả dụng theo máy/khe |
| FR-05 | Tạo đơn | Kiểm tra tồn kho, trạng thái thiết bị, đơn cạnh tranh; token gắn đơn |
| FR-06 | Thanh toán demo | Profile demo và máy được cấu hình; không thu tiền thật |
| FR-07 | Hết hạn | Không tạo giao dịch thành công cho phiên đã hết hạn; xử lý callback bất thường theo backend |
| FR-08 | Điều khiển xịt | MQTT command/ACK/RESULT, định danh UUID, cập nhật kết quả và tồn kho |
| FR-09 | Giám sát | Heartbeat, telemetry, offline và cảnh báo tồn kho |
| FR-10 | Đối soát | UNCERTAIN/REVIEW; kiểm tra bằng chứng trước quyết định; không phát lại lệnh |
| FR-11 | Xác minh | Brand/Ops yêu cầu, Ops phân công, Tech gửi biên bản, quản lý quyết định |
| FR-12 | Hoàn tiền | Chỉ luồng mock được hỗ trợ; UNKNOWN có quy trình riêng giữ nguyên UNCERTAIN |
| FR-13 | Phục hồi khe | Máy online/maintenance, đối chiếu tồn kho và điều kiện an toàn; audit |
| FR-14 | Nạp nước hoa | Khe còn nước cần khóa refill; telemetry mới khớp lượng dự kiến; lịch sử |
| FR-15 | Phiếu bảo trì | Ops tạo/phân công/đóng; Tech bắt đầu, ghi log, xử lý phiếu được giao |
| FR-16 | Work inbox | Danh sách việc theo role/tenant; làm mới định kỳ; bỏ khỏi danh sách khi hết điều kiện |
| FR-17 | Báo cáo | Dashboard và lọc nghiệp vụ; tiền mock không phải doanh thu thật |

## 2. Yêu cầu phi chức năng
- NFR-01: kiểm tra RBAC phía máy chủ, không dựa vào ẩn nút UI; truy vấn tenant phải được giới hạn.
- NFR-02: giao dịch tồn kho và quyết định đối soát có khóa/kiểm tra trạng thái; không ghi trùng khi retry.
- NFR-03: dữ liệu thời gian xử lý theo UTC, trình bày thời gian địa phương trên UI.
- NFR-04: kiểm thử DB cách ly bằng MySQL container; không dùng DB cloud cho regression.
- NFR-05: secret không commit; MQTT có authentication/ACL. TLS, giám sát production và quản trị secret cần hoàn thiện khi deploy.
- NFR-06: không đưa ra SLA hiệu năng khi chưa benchmark; cảnh báo bundle lớn và xử lý telemetry chậm còn cần theo dõi.

## 3. Traceability
FR-01–03 → module-core-security và API; FR-04–15 → business-workflows; FR-16–17 → system-implementation; toàn bộ → feature-checklist và uat-plan.


### SRS-FR-01 — Xác thực và tài khoản

| Thuộc tính | Nội dung |
|---|---|
| Actor | Nhân viên và quản trị |
| Ưu tiên đề xuất | Cao |
| Input | Tên đăng nhập, mật khẩu; JWT cho thao tác sau đăng nhập |
| Output | Phiên xác thực, thông tin tài khoản và quyền |

**Luồng chính:** Kiểm tra tài khoản và mật khẩu; phát token; tải thông tin người dùng; điều hướng đúng role.

**Luồng ngoại lệ:** Sai mật khẩu, token hết hạn, tài khoản bị khóa hoặc quyền không phù hợp: từ chối; không cấp quyền từ dữ liệu client.

**Quy tắc nghiệp vụ:** Không trả password hash; kiểm tra tenant khi thao tác user.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`AuthController`](../backend/src/main/java/com/scentstation/controller/AuthController.java), [`AuthorizationTestController`](../backend/src/main/java/com/scentstation/controller/AuthorizationTestController.java), [`UserController`](../backend/src/main/java/com/scentstation/controller/UserController.java), [`AuthService`](../backend/src/main/java/com/scentstation/service/AuthService.java), [`JwtService`](../backend/src/main/java/com/scentstation/service/JwtService.java), [`PasswordService`](../backend/src/main/java/com/scentstation/service/PasswordService.java), [`ProfileService`](../backend/src/main/java/com/scentstation/service/ProfileService.java), [`UserService`](../backend/src/main/java/com/scentstation/service/UserService.java).


### SRS-FR-02 — Quản trị thương hiệu

| Thuộc tính | Nội dung |
|---|---|
| Actor | Platform Super Admin; Brand Admin trong phạm vi được cấp |
| Ưu tiên đề xuất | Cao |
| Input | Thông tin thương hiệu, tài khoản, role |
| Output | Bản ghi tenant/user và trạng thái |

**Luồng chính:** Chọn phạm vi; kiểm tra dữ liệu; lưu; tải lại danh sách.

**Luồng ngoại lệ:** Trùng mã hoặc tài khoản, tenant ngoài phạm vi: từ chối.

**Quy tắc nghiệp vụ:** Tenant là ranh giới dữ liệu; không cấp quyền platform tùy ý.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`TenantController`](../backend/src/main/java/com/scentstation/controller/TenantController.java), [`UserController`](../backend/src/main/java/com/scentstation/controller/UserController.java), [`TenantService`](../backend/src/main/java/com/scentstation/service/TenantService.java), [`UserService`](../backend/src/main/java/com/scentstation/service/UserService.java).


### SRS-FR-03 — Danh mục và thiết bị

| Thuộc tính | Nội dung |
|---|---|
| Actor | Quản trị có quyền; Ops theo phạm vi API |
| Ưu tiên đề xuất | Cao |
| Input | Địa điểm, SKU, giá, lượng mỗi lượt, máy, khe và sản phẩm |
| Output | Danh mục đã lưu; trạng thái máy/khe |

**Luồng chính:** Kiểm tra liên kết tenant; xác thực giá và dung tích; lưu cấu hình; kiểm tra danh sách.

**Luồng ngoại lệ:** Sản phẩm/địa điểm đang dùng hoặc dữ liệu không hợp lệ: từ chối thao tác không an toàn.

**Quy tắc nghiệp vụ:** Số khe hiển thị khác khóa chính slot ID; không dùng trạng thái vận hành thay heartbeat.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`LocationController`](../backend/src/main/java/com/scentstation/controller/LocationController.java), [`MachineController`](../backend/src/main/java/com/scentstation/controller/MachineController.java), [`MachineSlotController`](../backend/src/main/java/com/scentstation/controller/MachineSlotController.java), [`ProductController`](../backend/src/main/java/com/scentstation/controller/ProductController.java), [`LocationService`](../backend/src/main/java/com/scentstation/service/LocationService.java), [`MachineService`](../backend/src/main/java/com/scentstation/service/MachineService.java), [`MachineSlotService`](../backend/src/main/java/com/scentstation/service/MachineSlotService.java), [`ProductService`](../backend/src/main/java/com/scentstation/service/ProductService.java).


### SRS-FR-04 — Kiosk catalog

| Thuộc tính | Nội dung |
|---|---|
| Actor | Khách kiosk |
| Ưu tiên đề xuất | Cao |
| Input | Machine ID, khe lựa chọn |
| Output | Danh sách giá, lượng xịt, khả dụng |

**Luồng chính:** Tải catalog; chọn sản phẩm; kiểm tra trạng thái; hiển thị giá từ server.

**Luồng ngoại lệ:** Máy offline hoặc khe hết/khóa: chặn mua.

**Quy tắc nghiệp vụ:** Không tin giá từ client; không dùng mock catalog thay backend.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`KioskController`](../backend/src/main/java/com/scentstation/controller/KioskController.java), [`KioskCatalogService`](../backend/src/main/java/com/scentstation/service/KioskCatalogService.java).


### SRS-FR-05 — Tạo đơn và hết hạn

| Thuộc tính | Nội dung |
|---|---|
| Actor | Khách kiosk; quản lý xem đơn |
| Ưu tiên đề xuất | Cao |
| Input | Machine ID, slot ID, token đơn khi truy vấn |
| Output | Đơn hàng và thời hạn thanh toán |

**Luồng chính:** Kiểm tra khe; tạo đơn; trả token; poll đến trạng thái kết thúc.

**Luồng ngoại lệ:** Đơn cạnh tranh, thiếu tồn kho, hết hạn: từ chối hoặc hiển thị trạng thái thích hợp.

**Quy tắc nghiệp vụ:** Không phát lệnh xịt cho đơn chưa được xác nhận thanh toán.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`OrderController`](../backend/src/main/java/com/scentstation/controller/OrderController.java), [`OrderEventHandler`](../backend/src/main/java/com/scentstation/service/OrderEventHandler.java), [`OrderExpiryJob`](../backend/src/main/java/com/scentstation/service/OrderExpiryJob.java), [`OrderIncidentClassifier`](../backend/src/main/java/com/scentstation/service/OrderIncidentClassifier.java), [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java), [`OrderRecoveryJob`](../backend/src/main/java/com/scentstation/service/OrderRecoveryJob.java), [`OrderService`](../backend/src/main/java/com/scentstation/service/OrderService.java).


### SRS-FR-06 — Thanh toán mô phỏng

| Thuộc tính | Nội dung |
|---|---|
| Actor | Khách kiosk; quản lý theo RBAC |
| Ưu tiên đề xuất | Cao |
| Input | Đơn, token, dữ liệu thanh toán demo |
| Output | Payment và trạng thái đơn |

**Luồng chính:** Xác thực phiên và cấu hình demo; xử lý giao dịch; cập nhật trạng thái; theo dõi lệnh.

**Luồng ngoại lệ:** Sai token, callback trùng, hết hạn hoặc sai số tiền: xử lý theo guard.

**Quy tắc nghiệp vụ:** Không chuyển tiền thật; không tính giao dịch mock là doanh thu thật.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`MockPaymentController`](../backend/src/main/java/com/scentstation/controller/MockPaymentController.java), [`PaymentController`](../backend/src/main/java/com/scentstation/controller/PaymentController.java), [`PaymentService`](../backend/src/main/java/com/scentstation/service/PaymentService.java).


### SRS-FR-08 — Điều khiển xịt

| Thuộc tính | Nội dung |
|---|---|
| Actor | Backend và IoT |
| Ưu tiên đề xuất | Cao |
| Input | Command UUID, máy, khe, lượng yêu cầu; ACK/RESULT |
| Output | Trạng thái lệnh, execution, biến động tồn |

**Luồng chính:** Ghi command; dispatch MQTT; nhận ACK/RESULT; xử lý kết quả; cập nhật đơn.

**Luồng ngoại lệ:** Timeout/mất kết nối: giữ UNCERTAIN khi chưa rõ; không tự phát lệnh mới.

**Quy tắc nghiệp vụ:** Kiểm tra định danh, chống xử lý trùng, không trừ kho hai lần.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`DispenseController`](../backend/src/main/java/com/scentstation/controller/DispenseController.java), [`DispenseDispatchWorker`](../backend/src/main/java/com/scentstation/service/DispenseDispatchWorker.java), [`DispenseEventHandler`](../backend/src/main/java/com/scentstation/service/DispenseEventHandler.java), [`DispenseReconciliationService`](../backend/src/main/java/com/scentstation/service/DispenseReconciliationService.java), [`DispenseService`](../backend/src/main/java/com/scentstation/service/DispenseService.java), [`DispenseTimeoutJob`](../backend/src/main/java/com/scentstation/service/DispenseTimeoutJob.java), [`OrderEventHandler`](../backend/src/main/java/com/scentstation/service/OrderEventHandler.java).


### SRS-FR-09 — Giám sát và cảnh báo

| Thuộc tính | Nội dung |
|---|---|
| Actor | Ops, Brand, Tech, Inventory theo quyền |
| Ưu tiên đề xuất | Cao |
| Input | Heartbeat, telemetry, bộ lọc cảnh báo |
| Output | Kết nối, cảnh báo và dữ liệu cảm biến |

**Luồng chính:** Nhận MQTT; lưu dữ liệu; đánh giá offline/tồn kho; hiển thị việc cần xử lý.

**Luồng ngoại lệ:** Telemetry cũ hoặc sai identity: không dùng làm bằng chứng mới.

**Quy tắc nghiệp vụ:** Tồn kho ghi sổ và cảm biến là hai nguồn cần đối chiếu.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`AlertController`](../backend/src/main/java/com/scentstation/controller/AlertController.java), [`MonitoringController`](../backend/src/main/java/com/scentstation/controller/MonitoringController.java), [`AlertAccessPolicy`](../backend/src/main/java/com/scentstation/service/AlertAccessPolicy.java), [`AlertService`](../backend/src/main/java/com/scentstation/service/AlertService.java), [`MonitoringService`](../backend/src/main/java/com/scentstation/service/MonitoringService.java), [`StockAlertService`](../backend/src/main/java/com/scentstation/service/StockAlertService.java).


### SRS-FR-10 — Đối soát

| Thuộc tính | Nội dung |
|---|---|
| Actor | Quản lý có quyền |
| Ưu tiên đề xuất | Cao |
| Input | Order/command ID, bằng chứng và lý do |
| Output | Quyết định đối soát và audit |

**Luồng chính:** Mở sự cố; tra dữ liệu; kiểm tra bằng chứng; xử lý theo trạng thái.

**Luồng ngoại lệ:** Thiếu bằng chứng: giữ REVIEW/UNCERTAIN; không khẳng định thất bại vì timeout.

**Quy tắc nghiệp vụ:** Không xịt lại để xử lý sự cố cũ.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`ReconciliationController`](../backend/src/main/java/com/scentstation/controller/ReconciliationController.java), [`DispenseReconciliationService`](../backend/src/main/java/com/scentstation/service/DispenseReconciliationService.java), [`OrderIncidentClassifier`](../backend/src/main/java/com/scentstation/service/OrderIncidentClassifier.java), [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java), [`ReconciliationQueryService`](../backend/src/main/java/com/scentstation/service/ReconciliationQueryService.java).


### SRS-FR-11 — Xác minh kỹ thuật

| Thuộc tính | Nội dung |
|---|---|
| Actor | Brand/Ops yêu cầu; Tech được giao; quản lý quyết định |
| Ưu tiên đề xuất | Cao |
| Input | Command ID, phiếu, outcome, lượng thực tế, mô tả bằng chứng |
| Output | Biên bản và quyết định |

**Luồng chính:** Yêu cầu; phân công; tra UUID; gửi biên bản; duyệt hoặc từ chối.

**Luồng ngoại lệ:** Không có local record: ghi UNKNOWN nếu chưa đủ bằng chứng; không dùng Last Result cũ.

**Quy tắc nghiệp vụ:** Tech không tự hoàn tiền; quyết định phải có audit.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`TechnicalVerificationController`](../backend/src/main/java/com/scentstation/controller/TechnicalVerificationController.java), [`VerificationRequestController`](../backend/src/main/java/com/scentstation/controller/VerificationRequestController.java), [`TechnicalVerificationApprovalService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationApprovalService.java), [`TechnicalVerificationQueryService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationQueryService.java), [`TechnicalVerificationService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationService.java), [`VerificationRequestService`](../backend/src/main/java/com/scentstation/service/VerificationRequestService.java).


### SRS-FR-12 — Hoàn tiền hỗ trợ

| Thuộc tính | Nội dung |
|---|---|
| Actor | Ops/Platform với UNKNOWN theo guard |
| Ưu tiên đề xuất | Cao |
| Input | Biên bản, payment, quyết định, bằng chứng phục hồi |
| Output | Đơn/payment REFUNDED nếu hợp lệ |

**Luồng chính:** Kiểm tra trạng thái và điều kiện; ghi hoàn mock; giữ kết quả vật lý chưa xác định.

**Luồng ngoại lệ:** Không đủ điều kiện: không thay đổi tài chính.

**Quy tắc nghiệp vụ:** Không gọi gateway thật; không tự đổi UNCERTAIN thành FAILED.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`PaymentController`](../backend/src/main/java/com/scentstation/controller/PaymentController.java), [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java), [`PaymentService`](../backend/src/main/java/com/scentstation/service/PaymentService.java), [`TechnicalVerificationApprovalService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationApprovalService.java).


### SRS-FR-13 — Phục hồi khe

| Thuộc tính | Nội dung |
|---|---|
| Actor | Quản lý có quyền |
| Ưu tiên đề xuất | Cao |
| Input | Command, máy, telemetry, ledger |
| Output | Bản ghi phục hồi và giải phóng khóa khi hợp lệ |

**Luồng chính:** Đưa máy bảo trì; kiểm tra an toàn; đối chiếu dung tích; ghi phục hồi.

**Luồng ngoại lệ:** Máy offline, thiếu bằng chứng an toàn hoặc tồn lệch: giữ khóa.

**Quy tắc nghiệp vụ:** Không phát lại lệnh cũ; phục hồi không tự hoàn tiền.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`SlotRecoveryController`](../backend/src/main/java/com/scentstation/controller/SlotRecoveryController.java), [`SlotRecoveryService`](../backend/src/main/java/com/scentstation/service/SlotRecoveryService.java).


### SRS-FR-14 — Nạp nước hoa có xác minh

| Thuộc tính | Nội dung |
|---|---|
| Actor | Inventory Staff, Brand, Ops, Platform theo API |
| Ưu tiên đề xuất | Cao |
| Input | Slot ID, lượng bổ sung, sản phẩm và dung tích dự kiến, xác nhận thực tế |
| Output | Phiếu refill, tồn kho và trạng thái khe |

**Luồng chính:** Khóa khe còn nước; nạp thực tế; lấy telemetry mới; xác nhận; ghi sổ và mở bán.

**Luồng ngoại lệ:** Telemetry cũ/lệch, vượt sức chứa, đơn đang chạy hoặc request timeout: không tự nạp lại.

**Quy tắc nghiệp vụ:** DISABLED + audit marker; khe EMPTY đã chặn bán; hủy khóa chỉ khi chưa nạp và có bằng chứng phù hợp.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`InventoryController`](../backend/src/main/java/com/scentstation/controller/InventoryController.java), [`RefillController`](../backend/src/main/java/com/scentstation/controller/RefillController.java), [`VerifiedRefillController`](../backend/src/main/java/com/scentstation/controller/VerifiedRefillController.java), [`InventoryService`](../backend/src/main/java/com/scentstation/service/InventoryService.java), [`RefillService`](../backend/src/main/java/com/scentstation/service/RefillService.java), [`VerifiedRefillService`](../backend/src/main/java/com/scentstation/service/VerifiedRefillService.java).


### SRS-FR-15 — Bảo trì

| Thuộc tính | Nội dung |
|---|---|
| Actor | Ops và Tech được phân công |
| Ưu tiên đề xuất | Cao |
| Input | Máy, nội dung phiếu, người được giao, nhật ký |
| Output | Phiếu bảo trì và lịch sử |

**Luồng chính:** Ops tạo/phân công; Tech thực hiện và ghi log; Ops nghiệm thu.

**Luồng ngoại lệ:** Sai người hoặc trạng thái không cho phép: từ chối.

**Quy tắc nghiệp vụ:** Không tạo phiếu kỹ thuật chỉ vì lỗi thanh toán.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`MaintenanceTicketController`](../backend/src/main/java/com/scentstation/controller/MaintenanceTicketController.java), [`MaintenanceTicketService`](../backend/src/main/java/com/scentstation/service/MaintenanceTicketService.java).


### SRS-FR-16 — Việc cần xử lý

| Thuộc tính | Nội dung |
|---|---|
| Actor | Brand, Ops, Tech, Inventory |
| Ưu tiên đề xuất | Cao |
| Input | Phiên người dùng và trạng thái nghiệp vụ |
| Output | Danh sách công việc theo vai trò |

**Luồng chính:** Tải danh sách; mở liên kết; xử lý; làm mới.

**Luồng ngoại lệ:** Việc không còn đủ điều kiện biến mất sau refresh.

**Quy tắc nghiệp vụ:** Không phải lịch sử notification đã đọc; polling mỗi phút.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`WorkInboxController`](../backend/src/main/java/com/scentstation/controller/WorkInboxController.java).


### SRS-FR-17 — Dashboard và báo cáo

| Thuộc tính | Nội dung |
|---|---|
| Actor | Quản lý theo phạm vi quyền |
| Ưu tiên đề xuất | Cao |
| Input | Khoảng ngày, tenant, máy, địa điểm theo API |
| Output | Số liệu tổng hợp và chi tiết |

**Luồng chính:** Chọn bộ lọc; truy vấn; xem số liệu; đối chiếu giao dịch.

**Luồng ngoại lệ:** Phạm vi sai hoặc bộ lọc không hợp lệ: từ chối/hiển thị phù hợp.

**Quy tắc nghiệp vụ:** Phân biệt tiền mock, đơn hoàn tiền và doanh thu thật.

**Tiêu chí chấp nhận:** kết quả đúng trên UI và dữ liệu; khi gặp ngoại lệ, không phát sinh thay đổi ngoài quy tắc nghiệp vụ. Đối chiếu [UAT](uat-plan.md).

**Nguồn triển khai:** [`DashboardController`](../backend/src/main/java/com/scentstation/controller/DashboardController.java), [`ReportController`](../backend/src/main/java/com/scentstation/controller/ReportController.java), [`AnalyticsScopeService`](../backend/src/main/java/com/scentstation/service/AnalyticsScopeService.java), [`DashboardService`](../backend/src/main/java/com/scentstation/service/DashboardService.java), [`ReportService`](../backend/src/main/java/com/scentstation/service/ReportService.java).


### SRS-FR-07 — Hết hạn thanh toán

Actor: khách kiosk và backend. Input: đơn chưa thanh toán và thời hạn. Output: EXPIRED. Hệ thống xác định hết hạn từ thời gian server, kiosk ngừng thanh toán và cho tạo đơn mới; kiểm tra trường hợp callback muộn. UAT: U04.

## Ma trận truy xuất

| FR | Thiết kế | Bằng chứng cần thu |
|---|---|---|
| FR-01 | Xác thực và tài khoản | Response, trạng thái trước/sau và test liên quan |
| FR-02 | Quản trị thương hiệu | Response, trạng thái trước/sau và test liên quan |
| FR-03 | Danh mục và thiết bị | Response, trạng thái trước/sau và test liên quan |
| FR-04 | Kiosk catalog | Response, trạng thái trước/sau và test liên quan |
| FR-05 | Tạo đơn và hết hạn | Response, trạng thái trước/sau và test liên quan |
| FR-06 | Thanh toán mô phỏng | Response, trạng thái trước/sau và test liên quan |
| FR-08 | Điều khiển xịt | Response, trạng thái trước/sau và test liên quan |
| FR-09 | Giám sát và cảnh báo | Response, trạng thái trước/sau và test liên quan |
| FR-10 | Đối soát | Response, trạng thái trước/sau và test liên quan |
| FR-11 | Xác minh kỹ thuật | Response, trạng thái trước/sau và test liên quan |
| FR-12 | Hoàn tiền hỗ trợ | Response, trạng thái trước/sau và test liên quan |
| FR-13 | Phục hồi khe | Response, trạng thái trước/sau và test liên quan |
| FR-14 | Nạp nước hoa có xác minh | Response, trạng thái trước/sau và test liên quan |
| FR-15 | Bảo trì | Response, trạng thái trước/sau và test liên quan |
| FR-16 | Việc cần xử lý | Response, trạng thái trước/sau và test liên quan |
| FR-17 | Dashboard và báo cáo | Response, trạng thái trước/sau và test liên quan |
