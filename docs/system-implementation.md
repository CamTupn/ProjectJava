# Triển khai mã nguồn

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Cấu trúc
| Đường dẫn | Nội dung |
|---|---|
| backend/src/main/java/com/scentstation | Controllers, services, repository, entities, MQTT, scheduler |
| backend/src/test | Unit, security, integration; ContainerDatabaseSupport |
| frontend/src | React routes, layouts, shared UI, services, i18n |
| iot/simulator | JavaFX, MQTT, SQLite, test |
| iot/protocol | Hợp đồng MQTT |
| database | schema, seed, migration |
| infra/mosquitto | Broker config và ACL mẫu |
| docs | Bộ tài liệu chính thức |

## 2. Kết nối module
Frontend route admin/tenant-admin/operations/technician/inventory; Kiosk public dùng LiveKioskPage. WorkInbox truy vấn API mỗi phút. Trạng thái nghiệp vụ là nguồn sự thật của danh sách việc; không ghi notification read/unread. Backend có audit logs cho quyết định, refill lock và recovery. Báo cáo tách tiền demo. Simulator lưu dữ liệu SQLite độc lập và cho tra command evidence read-only.

## 3. Quy tắc duy trì
Commit tiếng Việt theo chức năng; giữ schema 21 bảng; không xóa code còn liên kết qua reflection, JPA, Spring bean hoặc test. Khi đổi contract, cập nhật DTO/client, API doc, test và UAT. Không để test kết nối database ứng dụng. Các file cấu hình cá nhân không nằm trong patch.

## 4. Cleanup đợt này
Loại 7 khối CREATE TABLE lặp nguyên văn; bỏ rule gitignore trùng, tài nguyên frontend mẫu không tham chiếu, đổi title và bổ sung env mẫu. Không thay đổi logic Java/TS nghiệp vụ. Chưa chạy regression sau patch; cần chạy ở máy nhóm. Cảnh báo Vite chunk lớn/ineffective dynamic import giữ lại để tối ưu sau.


## 5. Bản đồ source theo trách nhiệm

### Xác thực và tài khoản

**Nghiệp vụ:** Kiểm tra tài khoản và mật khẩu; phát token; tải thông tin người dùng; điều hướng đúng role.

**Quy tắc:** Không trả password hash; kiểm tra tenant khi thao tác user.

**File liên quan:**
- [`AuthController`](../backend/src/main/java/com/scentstation/controller/AuthController.java)
- [`AuthorizationTestController`](../backend/src/main/java/com/scentstation/controller/AuthorizationTestController.java)
- [`UserController`](../backend/src/main/java/com/scentstation/controller/UserController.java)
- [`AuthService`](../backend/src/main/java/com/scentstation/service/AuthService.java)
- [`JwtService`](../backend/src/main/java/com/scentstation/service/JwtService.java)
- [`PasswordService`](../backend/src/main/java/com/scentstation/service/PasswordService.java)
- [`ProfileService`](../backend/src/main/java/com/scentstation/service/ProfileService.java)
- [`UserService`](../backend/src/main/java/com/scentstation/service/UserService.java)
- [`UserRepository`](../backend/src/main/java/com/scentstation/repository/UserRepository.java)
- [`AuthResponse`](../backend/src/main/java/com/scentstation/dto/response/AuthResponse.java)
- [`ProfileResponse`](../backend/src/main/java/com/scentstation/dto/response/ProfileResponse.java)
- [`UserResponse`](../backend/src/main/java/com/scentstation/dto/response/UserResponse.java)

### Quản trị thương hiệu

**Nghiệp vụ:** Chọn phạm vi; kiểm tra dữ liệu; lưu; tải lại danh sách.

**Quy tắc:** Tenant là ranh giới dữ liệu; không cấp quyền platform tùy ý.

**File liên quan:**
- [`TenantController`](../backend/src/main/java/com/scentstation/controller/TenantController.java)
- [`UserController`](../backend/src/main/java/com/scentstation/controller/UserController.java)
- [`TenantService`](../backend/src/main/java/com/scentstation/service/TenantService.java)
- [`UserService`](../backend/src/main/java/com/scentstation/service/UserService.java)
- [`TenantRepository`](../backend/src/main/java/com/scentstation/repository/TenantRepository.java)
- [`UserRepository`](../backend/src/main/java/com/scentstation/repository/UserRepository.java)
- [`TenantReportItemResponse`](../backend/src/main/java/com/scentstation/dto/response/TenantReportItemResponse.java)
- [`TenantResponse`](../backend/src/main/java/com/scentstation/dto/response/TenantResponse.java)
- [`UserResponse`](../backend/src/main/java/com/scentstation/dto/response/UserResponse.java)

### Danh mục và thiết bị

**Nghiệp vụ:** Kiểm tra liên kết tenant; xác thực giá và dung tích; lưu cấu hình; kiểm tra danh sách.

**Quy tắc:** Số khe hiển thị khác khóa chính slot ID; không dùng trạng thái vận hành thay heartbeat.

**File liên quan:**
- [`LocationController`](../backend/src/main/java/com/scentstation/controller/LocationController.java)
- [`MachineController`](../backend/src/main/java/com/scentstation/controller/MachineController.java)
- [`MachineSlotController`](../backend/src/main/java/com/scentstation/controller/MachineSlotController.java)
- [`ProductController`](../backend/src/main/java/com/scentstation/controller/ProductController.java)
- [`LocationService`](../backend/src/main/java/com/scentstation/service/LocationService.java)
- [`MachineService`](../backend/src/main/java/com/scentstation/service/MachineService.java)
- [`MachineSlotService`](../backend/src/main/java/com/scentstation/service/MachineSlotService.java)
- [`ProductService`](../backend/src/main/java/com/scentstation/service/ProductService.java)
- [`LocationRepository`](../backend/src/main/java/com/scentstation/repository/LocationRepository.java)
- [`MachineRepository`](../backend/src/main/java/com/scentstation/repository/MachineRepository.java)
- [`MachineSlotRepository`](../backend/src/main/java/com/scentstation/repository/MachineSlotRepository.java)
- [`ProductRepository`](../backend/src/main/java/com/scentstation/repository/ProductRepository.java)
- [`LocationResponse`](../backend/src/main/java/com/scentstation/dto/response/LocationResponse.java)
- [`MachineDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineDashboardResponse.java)
- [`MachineMonitoringResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineMonitoringResponse.java)
- [`MachinePerformanceItemResponse`](../backend/src/main/java/com/scentstation/dto/response/MachinePerformanceItemResponse.java)
- [`MachineResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineResponse.java)
- [`MachineSlotListResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineSlotListResponse.java)
- [`MachineSlotResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineSlotResponse.java)
- [`ProductResponse`](../backend/src/main/java/com/scentstation/dto/response/ProductResponse.java)

### Kiosk catalog

**Nghiệp vụ:** Tải catalog; chọn sản phẩm; kiểm tra trạng thái; hiển thị giá từ server.

**Quy tắc:** Không tin giá từ client; không dùng mock catalog thay backend.

**File liên quan:**
- [`KioskController`](../backend/src/main/java/com/scentstation/controller/KioskController.java)
- [`KioskCatalogService`](../backend/src/main/java/com/scentstation/service/KioskCatalogService.java)
- [`KioskProductResponse`](../backend/src/main/java/com/scentstation/dto/response/KioskProductResponse.java)

### Tạo đơn và hết hạn

**Nghiệp vụ:** Kiểm tra khe; tạo đơn; trả token; poll đến trạng thái kết thúc.

**Quy tắc:** Không phát lệnh xịt cho đơn chưa được xác nhận thanh toán.

**File liên quan:**
- [`OrderController`](../backend/src/main/java/com/scentstation/controller/OrderController.java)
- [`OrderEventHandler`](../backend/src/main/java/com/scentstation/service/OrderEventHandler.java)
- [`OrderExpiryJob`](../backend/src/main/java/com/scentstation/service/OrderExpiryJob.java)
- [`OrderIncidentClassifier`](../backend/src/main/java/com/scentstation/service/OrderIncidentClassifier.java)
- [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java)
- [`OrderRecoveryJob`](../backend/src/main/java/com/scentstation/service/OrderRecoveryJob.java)
- [`OrderService`](../backend/src/main/java/com/scentstation/service/OrderService.java)
- [`OrderRepository`](../backend/src/main/java/com/scentstation/repository/OrderRepository.java)
- [`OrderReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/OrderReconciliationRequest.java)
- [`OrderDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderDashboardResponse.java)
- [`OrderReportResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderReportResponse.java)
- [`OrderResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderResponse.java)

### Thanh toán mô phỏng

**Nghiệp vụ:** Xác thực phiên và cấu hình demo; xử lý giao dịch; cập nhật trạng thái; theo dõi lệnh.

**Quy tắc:** Không chuyển tiền thật; không tính giao dịch mock là doanh thu thật.

**File liên quan:**
- [`MockPaymentController`](../backend/src/main/java/com/scentstation/controller/MockPaymentController.java)
- [`PaymentController`](../backend/src/main/java/com/scentstation/controller/PaymentController.java)
- [`PaymentService`](../backend/src/main/java/com/scentstation/service/PaymentService.java)
- [`PaymentRepository`](../backend/src/main/java/com/scentstation/repository/PaymentRepository.java)
- [`MockPaymentCallbackRequest`](../backend/src/main/java/com/scentstation/dto/request/MockPaymentCallbackRequest.java)
- [`PaymentResponse`](../backend/src/main/java/com/scentstation/dto/response/PaymentResponse.java)

### Điều khiển xịt

**Nghiệp vụ:** Ghi command; dispatch MQTT; nhận ACK/RESULT; xử lý kết quả; cập nhật đơn.

**Quy tắc:** Kiểm tra định danh, chống xử lý trùng, không trừ kho hai lần.

**File liên quan:**
- [`DispenseController`](../backend/src/main/java/com/scentstation/controller/DispenseController.java)
- [`DispenseDispatchWorker`](../backend/src/main/java/com/scentstation/service/DispenseDispatchWorker.java)
- [`DispenseEventHandler`](../backend/src/main/java/com/scentstation/service/DispenseEventHandler.java)
- [`DispenseReconciliationService`](../backend/src/main/java/com/scentstation/service/DispenseReconciliationService.java)
- [`DispenseService`](../backend/src/main/java/com/scentstation/service/DispenseService.java)
- [`DispenseTimeoutJob`](../backend/src/main/java/com/scentstation/service/DispenseTimeoutJob.java)
- [`OrderEventHandler`](../backend/src/main/java/com/scentstation/service/OrderEventHandler.java)
- [`DispenseCommandRepository`](../backend/src/main/java/com/scentstation/repository/DispenseCommandRepository.java)
- [`DispenseExecutionRepository`](../backend/src/main/java/com/scentstation/repository/DispenseExecutionRepository.java)
- [`DispenseReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/DispenseReconciliationRequest.java)
- [`DispenseCommandResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseCommandResponse.java)
- [`DispenseDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseDashboardResponse.java)
- [`DispenseExecutionResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseExecutionResponse.java)
- [`DispenseReportResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseReportResponse.java)
- [`DispenseTypeSummary`](../backend/src/main/java/com/scentstation/dto/response/DispenseTypeSummary.java)

### Giám sát và cảnh báo

**Nghiệp vụ:** Nhận MQTT; lưu dữ liệu; đánh giá offline/tồn kho; hiển thị việc cần xử lý.

**Quy tắc:** Tồn kho ghi sổ và cảm biến là hai nguồn cần đối chiếu.

**File liên quan:**
- [`AlertController`](../backend/src/main/java/com/scentstation/controller/AlertController.java)
- [`MonitoringController`](../backend/src/main/java/com/scentstation/controller/MonitoringController.java)
- [`AlertAccessPolicy`](../backend/src/main/java/com/scentstation/service/AlertAccessPolicy.java)
- [`AlertService`](../backend/src/main/java/com/scentstation/service/AlertService.java)
- [`MonitoringService`](../backend/src/main/java/com/scentstation/service/MonitoringService.java)
- [`StockAlertService`](../backend/src/main/java/com/scentstation/service/StockAlertService.java)
- [`AlertRepository`](../backend/src/main/java/com/scentstation/repository/AlertRepository.java)
- [`MonitoringLockRepository`](../backend/src/main/java/com/scentstation/repository/MonitoringLockRepository.java)
- [`AlertDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/AlertDashboardResponse.java)
- [`AlertMachineOption`](../backend/src/main/java/com/scentstation/dto/response/AlertMachineOption.java)
- [`AlertResponse`](../backend/src/main/java/com/scentstation/dto/response/AlertResponse.java)
- [`MonitoringOverviewResponse`](../backend/src/main/java/com/scentstation/dto/response/MonitoringOverviewResponse.java)

### Đối soát

**Nghiệp vụ:** Mở sự cố; tra dữ liệu; kiểm tra bằng chứng; xử lý theo trạng thái.

**Quy tắc:** Không xịt lại để xử lý sự cố cũ.

**File liên quan:**
- [`ReconciliationController`](../backend/src/main/java/com/scentstation/controller/ReconciliationController.java)
- [`DispenseReconciliationService`](../backend/src/main/java/com/scentstation/service/DispenseReconciliationService.java)
- [`OrderIncidentClassifier`](../backend/src/main/java/com/scentstation/service/OrderIncidentClassifier.java)
- [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java)
- [`ReconciliationQueryService`](../backend/src/main/java/com/scentstation/service/ReconciliationQueryService.java)
- [`DispenseReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/DispenseReconciliationRequest.java)
- [`OrderReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/OrderReconciliationRequest.java)

### Xác minh kỹ thuật

**Nghiệp vụ:** Yêu cầu; phân công; tra UUID; gửi biên bản; duyệt hoặc từ chối.

**Quy tắc:** Tech không tự hoàn tiền; quyết định phải có audit.

**File liên quan:**
- [`TechnicalVerificationController`](../backend/src/main/java/com/scentstation/controller/TechnicalVerificationController.java)
- [`VerificationRequestController`](../backend/src/main/java/com/scentstation/controller/VerificationRequestController.java)
- [`TechnicalVerificationApprovalService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationApprovalService.java)
- [`TechnicalVerificationQueryService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationQueryService.java)
- [`TechnicalVerificationService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationService.java)
- [`VerificationRequestService`](../backend/src/main/java/com/scentstation/service/VerificationRequestService.java)
- [`TechnicalVerificationDecisionRequest`](../backend/src/main/java/com/scentstation/dto/request/TechnicalVerificationDecisionRequest.java)
- [`TechnicalVerificationRequest`](../backend/src/main/java/com/scentstation/dto/request/TechnicalVerificationRequest.java)

### Hoàn tiền hỗ trợ

**Nghiệp vụ:** Kiểm tra trạng thái và điều kiện; ghi hoàn mock; giữ kết quả vật lý chưa xác định.

**Quy tắc:** Không gọi gateway thật; không tự đổi UNCERTAIN thành FAILED.

**File liên quan:**
- [`PaymentController`](../backend/src/main/java/com/scentstation/controller/PaymentController.java)
- [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java)
- [`PaymentService`](../backend/src/main/java/com/scentstation/service/PaymentService.java)
- [`TechnicalVerificationApprovalService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationApprovalService.java)
- [`PaymentRepository`](../backend/src/main/java/com/scentstation/repository/PaymentRepository.java)
- [`OrderReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/OrderReconciliationRequest.java)
- [`PaymentResponse`](../backend/src/main/java/com/scentstation/dto/response/PaymentResponse.java)

### Phục hồi khe

**Nghiệp vụ:** Đưa máy bảo trì; kiểm tra an toàn; đối chiếu dung tích; ghi phục hồi.

**Quy tắc:** Không phát lại lệnh cũ; phục hồi không tự hoàn tiền.

**File liên quan:**
- [`SlotRecoveryController`](../backend/src/main/java/com/scentstation/controller/SlotRecoveryController.java)
- [`SlotRecoveryService`](../backend/src/main/java/com/scentstation/service/SlotRecoveryService.java)

### Nạp nước hoa có xác minh

**Nghiệp vụ:** Khóa khe còn nước; nạp thực tế; lấy telemetry mới; xác nhận; ghi sổ và mở bán.

**Quy tắc:** DISABLED + audit marker; khe EMPTY đã chặn bán; hủy khóa chỉ khi chưa nạp và có bằng chứng phù hợp.

**File liên quan:**
- [`InventoryController`](../backend/src/main/java/com/scentstation/controller/InventoryController.java)
- [`RefillController`](../backend/src/main/java/com/scentstation/controller/RefillController.java)
- [`VerifiedRefillController`](../backend/src/main/java/com/scentstation/controller/VerifiedRefillController.java)
- [`InventoryService`](../backend/src/main/java/com/scentstation/service/InventoryService.java)
- [`RefillService`](../backend/src/main/java/com/scentstation/service/RefillService.java)
- [`VerifiedRefillService`](../backend/src/main/java/com/scentstation/service/VerifiedRefillService.java)
- [`InventoryLockRepository`](../backend/src/main/java/com/scentstation/repository/InventoryLockRepository.java)
- [`InventoryTransactionRepository`](../backend/src/main/java/com/scentstation/repository/InventoryTransactionRepository.java)
- [`RefillRepository`](../backend/src/main/java/com/scentstation/repository/RefillRepository.java)
- [`VerifiedRefillRequest`](../backend/src/main/java/com/scentstation/dto/request/VerifiedRefillRequest.java)
- [`InventoryDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryDashboardResponse.java)
- [`InventoryResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryResponse.java)
- [`InventoryTransactionResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryTransactionResponse.java)
- [`RefillResponse`](../backend/src/main/java/com/scentstation/dto/response/RefillResponse.java)

### Bảo trì

**Nghiệp vụ:** Ops tạo/phân công; Tech thực hiện và ghi log; Ops nghiệm thu.

**Quy tắc:** Không tạo phiếu kỹ thuật chỉ vì lỗi thanh toán.

**File liên quan:**
- [`MaintenanceTicketController`](../backend/src/main/java/com/scentstation/controller/MaintenanceTicketController.java)
- [`MaintenanceTicketService`](../backend/src/main/java/com/scentstation/service/MaintenanceTicketService.java)
- [`MaintenanceTicketRepository`](../backend/src/main/java/com/scentstation/repository/MaintenanceTicketRepository.java)
- [`MaintenanceTicketResponse`](../backend/src/main/java/com/scentstation/dto/response/MaintenanceTicketResponse.java)

### Việc cần xử lý

**Nghiệp vụ:** Tải danh sách; mở liên kết; xử lý; làm mới.

**Quy tắc:** Không phải lịch sử notification đã đọc; polling mỗi phút.

**File liên quan:**
- [`WorkInboxController`](../backend/src/main/java/com/scentstation/controller/WorkInboxController.java)

### Dashboard và báo cáo

**Nghiệp vụ:** Chọn bộ lọc; truy vấn; xem số liệu; đối chiếu giao dịch.

**Quy tắc:** Phân biệt tiền mock, đơn hoàn tiền và doanh thu thật.

**File liên quan:**
- [`DashboardController`](../backend/src/main/java/com/scentstation/controller/DashboardController.java)
- [`ReportController`](../backend/src/main/java/com/scentstation/controller/ReportController.java)
- [`AnalyticsScopeService`](../backend/src/main/java/com/scentstation/service/AnalyticsScopeService.java)
- [`DashboardService`](../backend/src/main/java/com/scentstation/service/DashboardService.java)
- [`ReportService`](../backend/src/main/java/com/scentstation/service/ReportService.java)
- [`DashboardReportRepository`](../backend/src/main/java/com/scentstation/repository/DashboardReportRepository.java)
- [`ReportGroupBy`](../backend/src/main/java/com/scentstation/dto/request/ReportGroupBy.java)
- [`DashboardOverviewResponse`](../backend/src/main/java/com/scentstation/dto/response/DashboardOverviewResponse.java)
