# Checklist chức năng và mức độ xác nhận

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

Quy ước: `[x]` có mã nguồn và/hoặc đã được nhóm kiểm thử trong lịch sử; không có nghĩa đã nghiệm thu production. Các mục cần kiểm tra sau cleanup để trống.

## 1. Core và quản trị
- [x] Login/logout, JWT, role guard, profile và đổi mật khẩu.
- [x] Tenant, users, roles; địa điểm, sản phẩm, máy, khe.
- [x] Quản lý trạng thái máy và giám sát heartbeat/telemetry.
- [x] Dashboard, báo cáo, cảnh báo, lọc nghiệp vụ.
- [x] Backend integration với MySQL local/cloud profile.

## 2. Kiosk, thanh toán và dispense
- [x] Catalog từ backend, giá/lượng xịt, tìm kiếm và chi tiết.
- [x] Tạo đơn, token, mock payment, expiry, polling.
- [x] MQTT command/ACK/RESULT, SQLite evidence.
- [x] NORMAL, DEVICE_ERROR, TIMEOUT_BEFORE, TIMEOUT_AFTER, OFFLINE.
- [x] Mã hỗ trợ, không tự replay lệnh chưa rõ.
- [x] Mock refund thất bại và UNKNOWN theo guard.

## 3. Vận hành và kho
- [x] Brand giám sát/yêu cầu xác minh; Ops tạo phiếu thường và xác minh, phân công/duyệt.
- [x] Tech nhận việc, ghi log/biên bản; Ops nghiệm thu.
- [x] Work inbox theo role/tenant, polling và deep link.
- [x] Khóa khe refill dùng DISABLED + audit; nạp khe rỗng và khe còn nước.
- [x] Telemetry xác minh, lịch sử refill, cảnh báo EMPTY/LOW_STOCK.
- [x] Phục hồi khe an toàn, giữ lịch sử UNCERTAIN khi chưa đủ bằng chứng.

## 4. Release gates
- [x] Backend baseline 1131/1131, simulator 30/30, frontend build/lint pass (trước cleanup).
- [x] Merge tích hợp vào main, commit 85d0d67.
- [ ] Review patch cleanup, chạy regression và UAT lại.
- [ ] Xác nhận tài liệu với nhóm, kiểm tra RBAC chi tiết và legacy API.
- [ ] Kiểm tra secret/seed, TLS, CORS/rate-limit, test endpoint trước public.
- [ ] Deploy staging Backend/Frontend/MQTT, smoke test.
- [ ] Gateway thật, refund thật, hardware thật nếu mở rộng production.

## 5. Traceability
Chi tiết yêu cầu FR trong SRS; quyền trong module-core-security; ca kiểm thử U01–U21 trong uat-plan; kết quả baseline trong testing-document. Không coi mục có code là bằng chứng mọi nhánh đều đã chạy.


## 6. Checklist theo module (review từng mục)

### FR-01 — Xác thực và tài khoản
- [x] Có thành phần triển khai trong snapshot: AuthController, AuthorizationTestController, UserController, AuthService, JwtService, PasswordService, ProfileService, UserService.
- [ ] Nghiệm thu luồng chính: Kiểm tra tài khoản và mật khẩu; phát token; tải thông tin người dùng; điều hướng đúng role.
- [ ] Nghiệm thu ngoại lệ: Sai mật khẩu, token hết hạn, tài khoản bị khóa hoặc quyền không phù hợp: từ chối; không cấp quyền từ dữ liệu client.
- [ ] Xác nhận quy tắc: Không trả password hash; kiểm tra tenant khi thao tác user.

### FR-02 — Quản trị thương hiệu
- [x] Có thành phần triển khai trong snapshot: TenantController, UserController, TenantService, UserService.
- [ ] Nghiệm thu luồng chính: Chọn phạm vi; kiểm tra dữ liệu; lưu; tải lại danh sách.
- [ ] Nghiệm thu ngoại lệ: Trùng mã hoặc tài khoản, tenant ngoài phạm vi: từ chối.
- [ ] Xác nhận quy tắc: Tenant là ranh giới dữ liệu; không cấp quyền platform tùy ý.

### FR-03 — Danh mục và thiết bị
- [x] Có thành phần triển khai trong snapshot: LocationController, MachineController, MachineSlotController, ProductController, LocationService, MachineService, MachineSlotService, ProductService.
- [ ] Nghiệm thu luồng chính: Kiểm tra liên kết tenant; xác thực giá và dung tích; lưu cấu hình; kiểm tra danh sách.
- [ ] Nghiệm thu ngoại lệ: Sản phẩm/địa điểm đang dùng hoặc dữ liệu không hợp lệ: từ chối thao tác không an toàn.
- [ ] Xác nhận quy tắc: Số khe hiển thị khác khóa chính slot ID; không dùng trạng thái vận hành thay heartbeat.

### FR-04 — Kiosk catalog
- [x] Có thành phần triển khai trong snapshot: KioskController, KioskCatalogService.
- [ ] Nghiệm thu luồng chính: Tải catalog; chọn sản phẩm; kiểm tra trạng thái; hiển thị giá từ server.
- [ ] Nghiệm thu ngoại lệ: Máy offline hoặc khe hết/khóa: chặn mua.
- [ ] Xác nhận quy tắc: Không tin giá từ client; không dùng mock catalog thay backend.

### FR-05 — Tạo đơn và hết hạn
- [x] Có thành phần triển khai trong snapshot: OrderController, OrderEventHandler, OrderExpiryJob, OrderIncidentClassifier, OrderReconciliationService, OrderRecoveryJob, OrderService.
- [ ] Nghiệm thu luồng chính: Kiểm tra khe; tạo đơn; trả token; poll đến trạng thái kết thúc.
- [ ] Nghiệm thu ngoại lệ: Đơn cạnh tranh, thiếu tồn kho, hết hạn: từ chối hoặc hiển thị trạng thái thích hợp.
- [ ] Xác nhận quy tắc: Không phát lệnh xịt cho đơn chưa được xác nhận thanh toán.

### FR-06 — Thanh toán mô phỏng
- [x] Có thành phần triển khai trong snapshot: MockPaymentController, PaymentController, PaymentService.
- [ ] Nghiệm thu luồng chính: Xác thực phiên và cấu hình demo; xử lý giao dịch; cập nhật trạng thái; theo dõi lệnh.
- [ ] Nghiệm thu ngoại lệ: Sai token, callback trùng, hết hạn hoặc sai số tiền: xử lý theo guard.
- [ ] Xác nhận quy tắc: Không chuyển tiền thật; không tính giao dịch mock là doanh thu thật.

### FR-08 — Điều khiển xịt
- [x] Có thành phần triển khai trong snapshot: DispenseController, DispenseDispatchWorker, DispenseEventHandler, DispenseReconciliationService, DispenseService, DispenseTimeoutJob, OrderEventHandler.
- [ ] Nghiệm thu luồng chính: Ghi command; dispatch MQTT; nhận ACK/RESULT; xử lý kết quả; cập nhật đơn.
- [ ] Nghiệm thu ngoại lệ: Timeout/mất kết nối: giữ UNCERTAIN khi chưa rõ; không tự phát lệnh mới.
- [ ] Xác nhận quy tắc: Kiểm tra định danh, chống xử lý trùng, không trừ kho hai lần.

### FR-09 — Giám sát và cảnh báo
- [x] Có thành phần triển khai trong snapshot: AlertController, MonitoringController, AlertAccessPolicy, AlertService, MonitoringService, StockAlertService.
- [ ] Nghiệm thu luồng chính: Nhận MQTT; lưu dữ liệu; đánh giá offline/tồn kho; hiển thị việc cần xử lý.
- [ ] Nghiệm thu ngoại lệ: Telemetry cũ hoặc sai identity: không dùng làm bằng chứng mới.
- [ ] Xác nhận quy tắc: Tồn kho ghi sổ và cảm biến là hai nguồn cần đối chiếu.

### FR-10 — Đối soát
- [x] Có thành phần triển khai trong snapshot: ReconciliationController, DispenseReconciliationService, OrderIncidentClassifier, OrderReconciliationService, ReconciliationQueryService.
- [ ] Nghiệm thu luồng chính: Mở sự cố; tra dữ liệu; kiểm tra bằng chứng; xử lý theo trạng thái.
- [ ] Nghiệm thu ngoại lệ: Thiếu bằng chứng: giữ REVIEW/UNCERTAIN; không khẳng định thất bại vì timeout.
- [ ] Xác nhận quy tắc: Không xịt lại để xử lý sự cố cũ.

### FR-11 — Xác minh kỹ thuật
- [x] Có thành phần triển khai trong snapshot: TechnicalVerificationController, VerificationRequestController, TechnicalVerificationApprovalService, TechnicalVerificationQueryService, TechnicalVerificationService, VerificationRequestService.
- [ ] Nghiệm thu luồng chính: Yêu cầu; phân công; tra UUID; gửi biên bản; duyệt hoặc từ chối.
- [ ] Nghiệm thu ngoại lệ: Không có local record: ghi UNKNOWN nếu chưa đủ bằng chứng; không dùng Last Result cũ.
- [ ] Xác nhận quy tắc: Tech không tự hoàn tiền; quyết định phải có audit.

### FR-12 — Hoàn tiền hỗ trợ
- [x] Có thành phần triển khai trong snapshot: PaymentController, OrderReconciliationService, PaymentService, TechnicalVerificationApprovalService.
- [ ] Nghiệm thu luồng chính: Kiểm tra trạng thái và điều kiện; ghi hoàn mock; giữ kết quả vật lý chưa xác định.
- [ ] Nghiệm thu ngoại lệ: Không đủ điều kiện: không thay đổi tài chính.
- [ ] Xác nhận quy tắc: Không gọi gateway thật; không tự đổi UNCERTAIN thành FAILED.

### FR-13 — Phục hồi khe
- [x] Có thành phần triển khai trong snapshot: SlotRecoveryController, SlotRecoveryService.
- [ ] Nghiệm thu luồng chính: Đưa máy bảo trì; kiểm tra an toàn; đối chiếu dung tích; ghi phục hồi.
- [ ] Nghiệm thu ngoại lệ: Máy offline, thiếu bằng chứng an toàn hoặc tồn lệch: giữ khóa.
- [ ] Xác nhận quy tắc: Không phát lại lệnh cũ; phục hồi không tự hoàn tiền.

### FR-14 — Nạp nước hoa có xác minh
- [x] Có thành phần triển khai trong snapshot: InventoryController, RefillController, VerifiedRefillController, InventoryService, RefillService, VerifiedRefillService.
- [ ] Nghiệm thu luồng chính: Khóa khe còn nước; nạp thực tế; lấy telemetry mới; xác nhận; ghi sổ và mở bán.
- [ ] Nghiệm thu ngoại lệ: Telemetry cũ/lệch, vượt sức chứa, đơn đang chạy hoặc request timeout: không tự nạp lại.
- [ ] Xác nhận quy tắc: DISABLED + audit marker; khe EMPTY đã chặn bán; hủy khóa chỉ khi chưa nạp và có bằng chứng phù hợp.

### FR-15 — Bảo trì
- [x] Có thành phần triển khai trong snapshot: MaintenanceTicketController, MaintenanceTicketService.
- [ ] Nghiệm thu luồng chính: Ops tạo/phân công; Tech thực hiện và ghi log; Ops nghiệm thu.
- [ ] Nghiệm thu ngoại lệ: Sai người hoặc trạng thái không cho phép: từ chối.
- [ ] Xác nhận quy tắc: Không tạo phiếu kỹ thuật chỉ vì lỗi thanh toán.

### FR-16 — Việc cần xử lý
- [x] Có thành phần triển khai trong snapshot: WorkInboxController.
- [ ] Nghiệm thu luồng chính: Tải danh sách; mở liên kết; xử lý; làm mới.
- [ ] Nghiệm thu ngoại lệ: Việc không còn đủ điều kiện biến mất sau refresh.
- [ ] Xác nhận quy tắc: Không phải lịch sử notification đã đọc; polling mỗi phút.

### FR-17 — Dashboard và báo cáo
- [x] Có thành phần triển khai trong snapshot: DashboardController, ReportController, AnalyticsScopeService, DashboardService, ReportService.
- [ ] Nghiệm thu luồng chính: Chọn bộ lọc; truy vấn; xem số liệu; đối chiếu giao dịch.
- [ ] Nghiệm thu ngoại lệ: Phạm vi sai hoặc bộ lọc không hợp lệ: từ chối/hiển thị phù hợp.
- [ ] Xác nhận quy tắc: Phân biệt tiền mock, đơn hoàn tiền và doanh thu thật.
