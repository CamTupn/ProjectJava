# TÀI LIỆU THIẾT KẾ CHI TIẾT — SCENTSTATION

| Thuộc tính | Giá trị |
|---|---|
| Phiên bản | 2.2 — mở rộng nội dung các lớp phụ thuộc |
| Cơ sở | Tài liệu 2.0 và ScentStation-Final-Source.zip (baseline 85d0d67 theo lịch sử nhóm) |
| Phạm vi | Thiết kế hiện hành; không đặc tả phần cứng hay gateway thanh toán thật chưa nghiệm thu |
| Trạng thái | Bản rà soát tài liệu, chờ xác nhận trên GitHub |

## Mục lục

- [1. Phạm vi và quy ước](#1-phạm-vi-và-quy-ước)
- [2. Cấu trúc package](#2-cấu-trúc-package)
- [3. Thiết kế theo module](#3-thiết-kế-theo-module)
- [4. Entity và enum](#4-entity-và-enum)
- [5. Frontend và IoT](#5-frontend-và-iot)
- [6. Luồng và trạng thái](#6-luồng-và-trạng-thái)
- [7. Tra cứu lớp phụ thuộc](#7-tra-cứu-lớp-phụ-thuộc)

## 1. Phạm vi và quy ước

Đọc cùng [SRS](software-requirement-specifications.md), [API](api-documentation.md), [database](database-design.md) và [luồng nghiệp vụ](business-workflows.md).

- UML: `+` public, `-` private, `#` protected, `~` package-private. Mũi tên nét đứt mô tả phụ thuộc sử dụng; tam giác nét đứt mô tả triển khai interface. Kiểu nguyên thủy và kiểu giá trị chỉ nằm trong thuộc tính.
- Sơ đồ lớp hiển thị tối đa 5 thuộc tính, 4 phương thức và 5 phụ thuộc trực tiếp; mỗi lớp phụ thuộc cũng có tối đa 5 thuộc tính và 4 phương thức (ưu tiên lời gọi từ lớp chính). Interface không có trường instance thì ngăn thuộc tính để trống. Các thao tác CRUD kế thừa được ghi theo kiểu entity; chữ ký thư viện là tham chiếu API tiêu biểu, không phải khai báo của dự án. Sơ đồ entity tổng quan hiển thị tối đa 3 trường mỗi lớp; tham số dài được rút gọn thành `...` trong hình để tránh sơ đồ quá rộng. bảng chứa kiểu Java và tham số đầy đủ của phương thức public/protected khai báo trực tiếp. Không liệt kê constructor, phương thức private, trường static hoặc phương thức do thư viện sinh tự động. Record nội bộ được ghi riêng.
- Các mapping entity được đọc từ cú pháp Java, không phải đoạn source có thể biên dịch độc lập. Link source là nơi tra cứu triển khai đầy đủ.
- Module dùng chung lớp sẽ dẫn đến đặc tả đầu tiên, tránh lặp sơ đồ. Không suy diễn bội số quan hệ chỉ từ khóa ID.

## 2. Cấu trúc package

Danh mục lớp Backend theo package; mở nhóm bên dưới để tra cứu source.


<details>
<summary><b>common</b></summary>

- [`ApiResponse`](../backend/src/main/java/com/scentstation/common/response/ApiResponse.java)
- [`CurrentUserPrincipal`](../backend/src/main/java/com/scentstation/common/security/CurrentUserPrincipal.java)
- [`CurrentUserService`](../backend/src/main/java/com/scentstation/common/security/CurrentUserService.java)

</details>


<details>
<summary><b>config</b></summary>

- [`MqttClientConfiguration`](../backend/src/main/java/com/scentstation/config/MqttClientConfiguration.java)
- [`MqttConfig`](../backend/src/main/java/com/scentstation/config/MqttConfig.java)
- [`PasswordEncoderConfig`](../backend/src/main/java/com/scentstation/config/PasswordEncoderConfig.java)
- [`SecurityConfig`](../backend/src/main/java/com/scentstation/config/SecurityConfig.java)
- [`TimeConfig`](../backend/src/main/java/com/scentstation/config/TimeConfig.java)

</details>


<details>
<summary><b>contract</b></summary>

- [`CommandView`](../backend/src/main/java/com/scentstation/contract/CommandView.java)
- [`DeviceAck`](../backend/src/main/java/com/scentstation/contract/DeviceAck.java)
- [`DeviceCommand`](../backend/src/main/java/com/scentstation/contract/DeviceCommand.java)
- [`DeviceFault`](../backend/src/main/java/com/scentstation/contract/DeviceFault.java)
- [`DeviceResult`](../backend/src/main/java/com/scentstation/contract/DeviceResult.java)
- [`DispenseNotice`](../backend/src/main/java/com/scentstation/contract/DispenseNotice.java)
- [`DispensePort`](../backend/src/main/java/com/scentstation/contract/DispensePort.java)
- [`DispensePublisher`](../backend/src/main/java/com/scentstation/contract/DispensePublisher.java)
- [`DispenseRequest`](../backend/src/main/java/com/scentstation/contract/DispenseRequest.java)
- [`DispenseResultEvent`](../backend/src/main/java/com/scentstation/contract/DispenseResultEvent.java)
- [`Heartbeat`](../backend/src/main/java/com/scentstation/contract/Heartbeat.java)
- [`InventoryChanged`](../backend/src/main/java/com/scentstation/contract/InventoryChanged.java)
- [`InventoryPort`](../backend/src/main/java/com/scentstation/contract/InventoryPort.java)
- [`MqttPort`](../backend/src/main/java/com/scentstation/contract/MqttPort.java)
- [`OrderPort`](../backend/src/main/java/com/scentstation/contract/OrderPort.java)
- [`OrderSnapshot`](../backend/src/main/java/com/scentstation/contract/OrderSnapshot.java)
- [`PaymentNotice`](../backend/src/main/java/com/scentstation/contract/PaymentNotice.java)
- [`PaymentPort`](../backend/src/main/java/com/scentstation/contract/PaymentPort.java)
- [`PaymentResultEvent`](../backend/src/main/java/com/scentstation/contract/PaymentResultEvent.java)
- [`PaymentView`](../backend/src/main/java/com/scentstation/contract/PaymentView.java)
- [`Telemetry`](../backend/src/main/java/com/scentstation/contract/Telemetry.java)

</details>


<details>
<summary><b>controller</b></summary>

- [`AlertController`](../backend/src/main/java/com/scentstation/controller/AlertController.java)
- [`AuditLogController`](../backend/src/main/java/com/scentstation/controller/AuditLogController.java)
- [`AuthController`](../backend/src/main/java/com/scentstation/controller/AuthController.java)
- [`AuthorizationTestController`](../backend/src/main/java/com/scentstation/controller/AuthorizationTestController.java)
- [`DashboardController`](../backend/src/main/java/com/scentstation/controller/DashboardController.java)
- [`DispenseController`](../backend/src/main/java/com/scentstation/controller/DispenseController.java)
- [`HealthController`](../backend/src/main/java/com/scentstation/controller/HealthController.java)
- [`InventoryController`](../backend/src/main/java/com/scentstation/controller/InventoryController.java)
- [`KioskController`](../backend/src/main/java/com/scentstation/controller/KioskController.java)
- [`LocationController`](../backend/src/main/java/com/scentstation/controller/LocationController.java)
- [`MachineController`](../backend/src/main/java/com/scentstation/controller/MachineController.java)
- [`MachineSlotController`](../backend/src/main/java/com/scentstation/controller/MachineSlotController.java)
- [`MaintenanceTicketController`](../backend/src/main/java/com/scentstation/controller/MaintenanceTicketController.java)
- [`MockPaymentController`](../backend/src/main/java/com/scentstation/controller/MockPaymentController.java)
- [`MonitoringController`](../backend/src/main/java/com/scentstation/controller/MonitoringController.java)
- [`OrderController`](../backend/src/main/java/com/scentstation/controller/OrderController.java)
- [`PaymentController`](../backend/src/main/java/com/scentstation/controller/PaymentController.java)
- [`ProductController`](../backend/src/main/java/com/scentstation/controller/ProductController.java)
- [`ReconciliationController`](../backend/src/main/java/com/scentstation/controller/ReconciliationController.java)
- [`RefillController`](../backend/src/main/java/com/scentstation/controller/RefillController.java)
- [`ReportController`](../backend/src/main/java/com/scentstation/controller/ReportController.java)
- [`SlotRecoveryController`](../backend/src/main/java/com/scentstation/controller/SlotRecoveryController.java)
- [`TechnicalVerificationController`](../backend/src/main/java/com/scentstation/controller/TechnicalVerificationController.java)
- [`TenantController`](../backend/src/main/java/com/scentstation/controller/TenantController.java)
- [`UserController`](../backend/src/main/java/com/scentstation/controller/UserController.java)
- [`VerificationRequestController`](../backend/src/main/java/com/scentstation/controller/VerificationRequestController.java)
- [`VerifiedRefillController`](../backend/src/main/java/com/scentstation/controller/VerifiedRefillController.java)
- [`WorkInboxController`](../backend/src/main/java/com/scentstation/controller/WorkInboxController.java)

</details>


<details>
<summary><b>dto</b></summary>

- [`AssignMaintenanceRequest`](../backend/src/main/java/com/scentstation/dto/request/AssignMaintenanceRequest.java)
- [`AuditLogFilterRequest`](../backend/src/main/java/com/scentstation/dto/request/AuditLogFilterRequest.java)
- [`CancelMaintenanceRequest`](../backend/src/main/java/com/scentstation/dto/request/CancelMaintenanceRequest.java)
- [`ChangePasswordRequest`](../backend/src/main/java/com/scentstation/dto/request/ChangePasswordRequest.java)
- [`CloseMaintenanceRequest`](../backend/src/main/java/com/scentstation/dto/request/CloseMaintenanceRequest.java)
- [`CreateLocationRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateLocationRequest.java)
- [`CreateMachineRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateMachineRequest.java)
- [`CreateMachineSlotRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateMachineSlotRequest.java)
- [`CreateMaintenanceTicketRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateMaintenanceTicketRequest.java)
- [`CreateOrderRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateOrderRequest.java)
- [`CreateProductRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateProductRequest.java)
- [`CreateRefillRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateRefillRequest.java)
- [`CreateTenantRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateTenantRequest.java)
- [`CreateUserRequest`](../backend/src/main/java/com/scentstation/dto/request/CreateUserRequest.java)
- [`DispenseReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/DispenseReconciliationRequest.java)
- [`LoginRequest`](../backend/src/main/java/com/scentstation/dto/request/LoginRequest.java)
- [`MaintenanceLogRequest`](../backend/src/main/java/com/scentstation/dto/request/MaintenanceLogRequest.java)
- [`MockPaymentCallbackRequest`](../backend/src/main/java/com/scentstation/dto/request/MockPaymentCallbackRequest.java)
- [`OrderReconciliationRequest`](../backend/src/main/java/com/scentstation/dto/request/OrderReconciliationRequest.java)
- [`ReportGroupBy`](../backend/src/main/java/com/scentstation/dto/request/ReportGroupBy.java)
- [`ResetPasswordRequest`](../backend/src/main/java/com/scentstation/dto/request/ResetPasswordRequest.java)
- [`ResolveMaintenanceRequest`](../backend/src/main/java/com/scentstation/dto/request/ResolveMaintenanceRequest.java)
- [`TechnicalVerificationDecisionRequest`](../backend/src/main/java/com/scentstation/dto/request/TechnicalVerificationDecisionRequest.java)
- [`TechnicalVerificationRequest`](../backend/src/main/java/com/scentstation/dto/request/TechnicalVerificationRequest.java)
- [`UpdateLocationRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateLocationRequest.java)
- [`UpdateMachineRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateMachineRequest.java)
- [`UpdateMachineSlotRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateMachineSlotRequest.java)
- [`UpdateMachineSlotStatusRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateMachineSlotStatusRequest.java)
- [`UpdateProductRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateProductRequest.java)
- [`UpdateTenantRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateTenantRequest.java)
- [`UpdateUserRequest`](../backend/src/main/java/com/scentstation/dto/request/UpdateUserRequest.java)
- [`VerifiedRefillRequest`](../backend/src/main/java/com/scentstation/dto/request/VerifiedRefillRequest.java)
- [`AlertDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/AlertDashboardResponse.java)
- [`AlertMachineOption`](../backend/src/main/java/com/scentstation/dto/response/AlertMachineOption.java)
- [`AlertResponse`](../backend/src/main/java/com/scentstation/dto/response/AlertResponse.java)
- [`AuditLogResponse`](../backend/src/main/java/com/scentstation/dto/response/AuditLogResponse.java)
- [`AuthResponse`](../backend/src/main/java/com/scentstation/dto/response/AuthResponse.java)
- [`CreateOrderResponse`](../backend/src/main/java/com/scentstation/dto/response/CreateOrderResponse.java)
- [`DashboardOverviewResponse`](../backend/src/main/java/com/scentstation/dto/response/DashboardOverviewResponse.java)
- [`DeviceEventResponse`](../backend/src/main/java/com/scentstation/dto/response/DeviceEventResponse.java)
- [`DispenseCommandResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseCommandResponse.java)
- [`DispenseDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseDashboardResponse.java)
- [`DispenseExecutionResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseExecutionResponse.java)
- [`DispenseReportResponse`](../backend/src/main/java/com/scentstation/dto/response/DispenseReportResponse.java)
- [`DispenseTypeSummary`](../backend/src/main/java/com/scentstation/dto/response/DispenseTypeSummary.java)
- [`InventoryDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryDashboardResponse.java)
- [`InventoryResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryResponse.java)
- [`InventoryTransactionResponse`](../backend/src/main/java/com/scentstation/dto/response/InventoryTransactionResponse.java)
- [`KioskProductResponse`](../backend/src/main/java/com/scentstation/dto/response/KioskProductResponse.java)
- [`LocationResponse`](../backend/src/main/java/com/scentstation/dto/response/LocationResponse.java)
- [`MachineDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineDashboardResponse.java)
- [`MachineMonitoringResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineMonitoringResponse.java)
- [`MachinePerformanceItemResponse`](../backend/src/main/java/com/scentstation/dto/response/MachinePerformanceItemResponse.java)
- [`MachineResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineResponse.java)
- [`MachineSlotListResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineSlotListResponse.java)
- [`MachineSlotResponse`](../backend/src/main/java/com/scentstation/dto/response/MachineSlotResponse.java)
- [`MaintenanceDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/MaintenanceDashboardResponse.java)
- [`MaintenanceLogResponse`](../backend/src/main/java/com/scentstation/dto/response/MaintenanceLogResponse.java)
- [`MaintenanceTicketResponse`](../backend/src/main/java/com/scentstation/dto/response/MaintenanceTicketResponse.java)
- [`MonitoringOverviewResponse`](../backend/src/main/java/com/scentstation/dto/response/MonitoringOverviewResponse.java)
- [`OrderDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderDashboardResponse.java)
- [`OrderReportResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderReportResponse.java)
- [`OrderResponse`](../backend/src/main/java/com/scentstation/dto/response/OrderResponse.java)
- [`PageResponse`](../backend/src/main/java/com/scentstation/dto/response/PageResponse.java)
- [`PaymentResponse`](../backend/src/main/java/com/scentstation/dto/response/PaymentResponse.java)
- [`ProductResponse`](../backend/src/main/java/com/scentstation/dto/response/ProductResponse.java)
- [`ProfileResponse`](../backend/src/main/java/com/scentstation/dto/response/ProfileResponse.java)
- [`RefillResponse`](../backend/src/main/java/com/scentstation/dto/response/RefillResponse.java)
- [`RevenueDashboardResponse`](../backend/src/main/java/com/scentstation/dto/response/RevenueDashboardResponse.java)
- [`RevenueReportResponse`](../backend/src/main/java/com/scentstation/dto/response/RevenueReportResponse.java)
- [`SensorReadingResponse`](../backend/src/main/java/com/scentstation/dto/response/SensorReadingResponse.java)
- [`TenantReportItemResponse`](../backend/src/main/java/com/scentstation/dto/response/TenantReportItemResponse.java)
- [`TenantResponse`](../backend/src/main/java/com/scentstation/dto/response/TenantResponse.java)
- [`UserResponse`](../backend/src/main/java/com/scentstation/dto/response/UserResponse.java)

</details>


<details>
<summary><b>entity</b></summary>

- [`Alert`](../backend/src/main/java/com/scentstation/entity/Alert.java)
- [`AlertStatus`](../backend/src/main/java/com/scentstation/entity/AlertStatus.java)
- [`AlertType`](../backend/src/main/java/com/scentstation/entity/AlertType.java)
- [`AuditAction`](../backend/src/main/java/com/scentstation/entity/AuditAction.java)
- [`AuditLog`](../backend/src/main/java/com/scentstation/entity/AuditLog.java)
- [`DeviceEvent`](../backend/src/main/java/com/scentstation/entity/DeviceEvent.java)
- [`DispenseCommand`](../backend/src/main/java/com/scentstation/entity/DispenseCommand.java)
- [`DispenseCommandStatus`](../backend/src/main/java/com/scentstation/entity/DispenseCommandStatus.java)
- [`DispenseCommandType`](../backend/src/main/java/com/scentstation/entity/DispenseCommandType.java)
- [`DispenseExecution`](../backend/src/main/java/com/scentstation/entity/DispenseExecution.java)
- [`DispenseExecutionStatus`](../backend/src/main/java/com/scentstation/entity/DispenseExecutionStatus.java)
- [`InventoryTransaction`](../backend/src/main/java/com/scentstation/entity/InventoryTransaction.java)
- [`Location`](../backend/src/main/java/com/scentstation/entity/Location.java)
- [`Machine`](../backend/src/main/java/com/scentstation/entity/Machine.java)
- [`MachineSlot`](../backend/src/main/java/com/scentstation/entity/MachineSlot.java)
- [`MachineSlotStatus`](../backend/src/main/java/com/scentstation/entity/MachineSlotStatus.java)
- [`MaintenanceLog`](../backend/src/main/java/com/scentstation/entity/MaintenanceLog.java)
- [`MaintenancePriority`](../backend/src/main/java/com/scentstation/entity/MaintenancePriority.java)
- [`MaintenanceTicket`](../backend/src/main/java/com/scentstation/entity/MaintenanceTicket.java)
- [`MaintenanceTicketStatus`](../backend/src/main/java/com/scentstation/entity/MaintenanceTicketStatus.java)
- [`Order`](../backend/src/main/java/com/scentstation/entity/Order.java)
- [`Payment`](../backend/src/main/java/com/scentstation/entity/Payment.java)
- [`PaymentStatus`](../backend/src/main/java/com/scentstation/entity/PaymentStatus.java)
- [`Product`](../backend/src/main/java/com/scentstation/entity/Product.java)
- [`ReconciliationEvidenceType`](../backend/src/main/java/com/scentstation/entity/ReconciliationEvidenceType.java)
- [`ReconciliationReason`](../backend/src/main/java/com/scentstation/entity/ReconciliationReason.java)
- [`Refill`](../backend/src/main/java/com/scentstation/entity/Refill.java)
- [`Role`](../backend/src/main/java/com/scentstation/entity/Role.java)
- [`SensorReading`](../backend/src/main/java/com/scentstation/entity/SensorReading.java)
- [`Tenant`](../backend/src/main/java/com/scentstation/entity/Tenant.java)
- [`User`](../backend/src/main/java/com/scentstation/entity/User.java)

</details>


<details>
<summary><b>exception</b></summary>

- [`GlobalExceptionHandler`](../backend/src/main/java/com/scentstation/exception/GlobalExceptionHandler.java)
- [`ResourceConflictException`](../backend/src/main/java/com/scentstation/exception/ResourceConflictException.java)
- [`ResourceNotFoundException`](../backend/src/main/java/com/scentstation/exception/ResourceNotFoundException.java)

</details>


<details>
<summary><b>filter</b></summary>

- [`JwtAuthenticationFilter`](../backend/src/main/java/com/scentstation/filter/JwtAuthenticationFilter.java)

</details>


<details>
<summary><b>mapper</b></summary>

- [`DispenseMapper`](../backend/src/main/java/com/scentstation/mapper/DispenseMapper.java)
- [`InventoryMapper`](../backend/src/main/java/com/scentstation/mapper/InventoryMapper.java)
- [`LocationMapper`](../backend/src/main/java/com/scentstation/mapper/LocationMapper.java)
- [`MachineMapper`](../backend/src/main/java/com/scentstation/mapper/MachineMapper.java)
- [`MachineSlotMapper`](../backend/src/main/java/com/scentstation/mapper/MachineSlotMapper.java)
- [`MonitoringMapper`](../backend/src/main/java/com/scentstation/mapper/MonitoringMapper.java)
- [`OrderMapper`](../backend/src/main/java/com/scentstation/mapper/OrderMapper.java)
- [`PaymentMapper`](../backend/src/main/java/com/scentstation/mapper/PaymentMapper.java)
- [`ProductMapper`](../backend/src/main/java/com/scentstation/mapper/ProductMapper.java)
- [`TenantMapper`](../backend/src/main/java/com/scentstation/mapper/TenantMapper.java)
- [`UserMapper`](../backend/src/main/java/com/scentstation/mapper/UserMapper.java)

</details>


<details>
<summary><b>mqtt</b></summary>

- [`DisabledMqttGateway`](../backend/src/main/java/com/scentstation/mqtt/DisabledMqttGateway.java)
- [`DispenseMqttPublisher`](../backend/src/main/java/com/scentstation/mqtt/DispenseMqttPublisher.java)
- [`MqttEventSubscriber`](../backend/src/main/java/com/scentstation/mqtt/MqttEventSubscriber.java)
- [`MqttGateway`](../backend/src/main/java/com/scentstation/mqtt/MqttGateway.java)
- [`MqttMessageRouter`](../backend/src/main/java/com/scentstation/mqtt/MqttMessageRouter.java)
- [`MqttProperties`](../backend/src/main/java/com/scentstation/mqtt/MqttProperties.java)
- [`MqttSubscriber`](../backend/src/main/java/com/scentstation/mqtt/MqttSubscriber.java)

</details>


<details>
<summary><b>payment</b></summary>

- [`MockPaymentProvider`](../backend/src/main/java/com/scentstation/payment/MockPaymentProvider.java)
- [`PaymentProvider`](../backend/src/main/java/com/scentstation/payment/PaymentProvider.java)

</details>


<details>
<summary><b>repository</b></summary>

- [`AlertRepository`](../backend/src/main/java/com/scentstation/repository/AlertRepository.java)
- [`AuditLogRepository`](../backend/src/main/java/com/scentstation/repository/AuditLogRepository.java)
- [`DashboardReportRepository`](../backend/src/main/java/com/scentstation/repository/DashboardReportRepository.java)
- [`DeviceEventRepository`](../backend/src/main/java/com/scentstation/repository/DeviceEventRepository.java)
- [`DispenseCommandRepository`](../backend/src/main/java/com/scentstation/repository/DispenseCommandRepository.java)
- [`DispenseExecutionRepository`](../backend/src/main/java/com/scentstation/repository/DispenseExecutionRepository.java)
- [`InventoryLockRepository`](../backend/src/main/java/com/scentstation/repository/InventoryLockRepository.java)
- [`InventoryTransactionRepository`](../backend/src/main/java/com/scentstation/repository/InventoryTransactionRepository.java)
- [`LocationRepository`](../backend/src/main/java/com/scentstation/repository/LocationRepository.java)
- [`MachineRepository`](../backend/src/main/java/com/scentstation/repository/MachineRepository.java)
- [`MachineSlotRepository`](../backend/src/main/java/com/scentstation/repository/MachineSlotRepository.java)
- [`MaintenanceLogRepository`](../backend/src/main/java/com/scentstation/repository/MaintenanceLogRepository.java)
- [`MaintenanceTicketRepository`](../backend/src/main/java/com/scentstation/repository/MaintenanceTicketRepository.java)
- [`MonitoringLockRepository`](../backend/src/main/java/com/scentstation/repository/MonitoringLockRepository.java)
- [`OrderRepository`](../backend/src/main/java/com/scentstation/repository/OrderRepository.java)
- [`PaymentRepository`](../backend/src/main/java/com/scentstation/repository/PaymentRepository.java)
- [`ProductRepository`](../backend/src/main/java/com/scentstation/repository/ProductRepository.java)
- [`RefillRepository`](../backend/src/main/java/com/scentstation/repository/RefillRepository.java)
- [`RoleRepository`](../backend/src/main/java/com/scentstation/repository/RoleRepository.java)
- [`SensorReadingRepository`](../backend/src/main/java/com/scentstation/repository/SensorReadingRepository.java)
- [`TenantRepository`](../backend/src/main/java/com/scentstation/repository/TenantRepository.java)
- [`UserRepository`](../backend/src/main/java/com/scentstation/repository/UserRepository.java)

</details>


<details>
<summary><b>scheduler</b></summary>

- [`HeartbeatMonitor`](../backend/src/main/java/com/scentstation/scheduler/HeartbeatMonitor.java)
- [`InventoryAlertEventHandler`](../backend/src/main/java/com/scentstation/scheduler/InventoryAlertEventHandler.java)
- [`MonitoringEventHandler`](../backend/src/main/java/com/scentstation/scheduler/MonitoringEventHandler.java)
- [`StockAlertJob`](../backend/src/main/java/com/scentstation/scheduler/StockAlertJob.java)

</details>


<details>
<summary><b>security</b></summary>

- [`KioskTokenService`](../backend/src/main/java/com/scentstation/security/KioskTokenService.java)

</details>


<details>
<summary><b>service</b></summary>

- [`AlertAccessPolicy`](../backend/src/main/java/com/scentstation/service/AlertAccessPolicy.java)
- [`AlertService`](../backend/src/main/java/com/scentstation/service/AlertService.java)
- [`AnalyticsScopeService`](../backend/src/main/java/com/scentstation/service/AnalyticsScopeService.java)
- [`AuditLogService`](../backend/src/main/java/com/scentstation/service/AuditLogService.java)
- [`AuthService`](../backend/src/main/java/com/scentstation/service/AuthService.java)
- [`DashboardService`](../backend/src/main/java/com/scentstation/service/DashboardService.java)
- [`DispenseDispatchWorker`](../backend/src/main/java/com/scentstation/service/DispenseDispatchWorker.java)
- [`DispenseEventHandler`](../backend/src/main/java/com/scentstation/service/DispenseEventHandler.java)
- [`DispenseReconciliationService`](../backend/src/main/java/com/scentstation/service/DispenseReconciliationService.java)
- [`DispenseService`](../backend/src/main/java/com/scentstation/service/DispenseService.java)
- [`DispenseTimeoutJob`](../backend/src/main/java/com/scentstation/service/DispenseTimeoutJob.java)
- [`InventoryService`](../backend/src/main/java/com/scentstation/service/InventoryService.java)
- [`JwtService`](../backend/src/main/java/com/scentstation/service/JwtService.java)
- [`KioskCatalogService`](../backend/src/main/java/com/scentstation/service/KioskCatalogService.java)
- [`LocationService`](../backend/src/main/java/com/scentstation/service/LocationService.java)
- [`MachineService`](../backend/src/main/java/com/scentstation/service/MachineService.java)
- [`MachineSlotService`](../backend/src/main/java/com/scentstation/service/MachineSlotService.java)
- [`MaintenanceTicketService`](../backend/src/main/java/com/scentstation/service/MaintenanceTicketService.java)
- [`MonitoringService`](../backend/src/main/java/com/scentstation/service/MonitoringService.java)
- [`OrderEventHandler`](../backend/src/main/java/com/scentstation/service/OrderEventHandler.java)
- [`OrderExpiryJob`](../backend/src/main/java/com/scentstation/service/OrderExpiryJob.java)
- [`OrderIncidentClassifier`](../backend/src/main/java/com/scentstation/service/OrderIncidentClassifier.java)
- [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java)
- [`OrderRecoveryJob`](../backend/src/main/java/com/scentstation/service/OrderRecoveryJob.java)
- [`OrderService`](../backend/src/main/java/com/scentstation/service/OrderService.java)
- [`PasswordService`](../backend/src/main/java/com/scentstation/service/PasswordService.java)
- [`PaymentService`](../backend/src/main/java/com/scentstation/service/PaymentService.java)
- [`ProductService`](../backend/src/main/java/com/scentstation/service/ProductService.java)
- [`ProfileService`](../backend/src/main/java/com/scentstation/service/ProfileService.java)
- [`ReconciliationQueryService`](../backend/src/main/java/com/scentstation/service/ReconciliationQueryService.java)
- [`RefillService`](../backend/src/main/java/com/scentstation/service/RefillService.java)
- [`ReportService`](../backend/src/main/java/com/scentstation/service/ReportService.java)
- [`SlotRecoveryService`](../backend/src/main/java/com/scentstation/service/SlotRecoveryService.java)
- [`StalledOrderRecoveryService`](../backend/src/main/java/com/scentstation/service/StalledOrderRecoveryService.java)
- [`StockAlertService`](../backend/src/main/java/com/scentstation/service/StockAlertService.java)
- [`TechnicalVerificationApprovalService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationApprovalService.java)
- [`TechnicalVerificationQueryService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationQueryService.java)
- [`TechnicalVerificationService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationService.java)
- [`TenantService`](../backend/src/main/java/com/scentstation/service/TenantService.java)
- [`UserService`](../backend/src/main/java/com/scentstation/service/UserService.java)
- [`VerificationRequestService`](../backend/src/main/java/com/scentstation/service/VerificationRequestService.java)
- [`VerifiedRefillService`](../backend/src/main/java/com/scentstation/service/VerifiedRefillService.java)

</details>


## 3. Thiết kế theo module

### 3.1 Xác thực và tài khoản

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Nhân viên và quản trị |
| Input | Tên đăng nhập, mật khẩu; JWT cho thao tác sau đăng nhập |
| Output | Phiên xác thực, thông tin tài khoản và quyền |
| Luồng | Kiểm tra tài khoản và mật khẩu; phát token; tải thông tin người dùng; điều hướng đúng role |
| Ngoại lệ | Sai mật khẩu, token hết hạn, tài khoản bị khóa hoặc quyền không phù hợp: từ chối; không cấp quyền từ dữ liệu client |
| Quy tắc | Không trả password hash; kiểm tra tenant khi thao tác user. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    AuthController --> AuthService
    AuthController --> ProfileService
    AuthController --> PasswordService
    UserController --> UserService
```

<a id="class-authcontroller"></a>
#### AuthController

**Mã nguồn:** [`AuthController`](../backend/src/main/java/com/scentstation/controller/AuthController.java).

```mermaid
classDiagram
direction TB
class AuthController {
    -AuthService authService
    -ProfileService profileService
    -PasswordService passwordService
    +login(LoginRequest request) ResponseEntity
    +getMyProfile() ResponseEntity
    +changePassword(ChangePasswordRequest request) ResponseEntity
}
class AuthService {
    -UserRepository userRepository
    -PasswordEncoder passwordEncoder
    -JwtService jwtService
    +login(LoginRequest request) AuthResponse
}
class ProfileService {
    -UserRepository userRepository
    -CurrentUserService currentUserService
    +getMyProfile() ProfileResponse
}
class PasswordService {
    -UserRepository userRepository
    -PasswordEncoder passwordEncoder
    -CurrentUserService currentUserService
    -AuditLogService auditLogService
    +changePassword(ChangePasswordRequest request) void
    +resetPassword(Long userId, ResetPasswordRequest request) void
}
AuthController ..> AuthService
AuthController ..> ProfileService
AuthController ..> PasswordService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `AuthService` | `authService` |
| - | `ProfileService` | `profileService` |
| - | `PasswordService` | `passwordService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `login(LoginRequest request)` | `ResponseEntity<ApiResponse<AuthResponse>>` |
| `getMyProfile()` | `ResponseEntity<ApiResponse<ProfileResponse>>` |
| `changePassword(ChangePasswordRequest request)` | `ResponseEntity<ApiResponse<Void>>` |


<a id="class-authorizationtestcontroller"></a>
#### AuthorizationTestController

**Mã nguồn:** [`AuthorizationTestController`](../backend/src/main/java/com/scentstation/controller/AuthorizationTestController.java).

```mermaid
classDiagram
direction TB
class AuthorizationTestController {
    +brandAdminOnly() String
    +technicianOnly() String
    +platformAdminOnly() String
}
```

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `brandAdminOnly()` | `String` |
| `technicianOnly()` | `String` |
| `platformAdminOnly()` | `String` |


<a id="class-usercontroller"></a>
#### UserController

**Mã nguồn:** [`UserController`](../backend/src/main/java/com/scentstation/controller/UserController.java).

```mermaid
classDiagram
direction TB
class UserController {
    -UserService userService
    +getAllUsers() ResponseEntity
    +getUserById(Long id) ResponseEntity
    +updateUser(...) ResponseEntity
    +updateUserStatus(...) ResponseEntity
}
class UserService {
    -UserRepository userRepository
    -UserMapper userMapper
    -CurrentUserService currentUserService
    -TenantRepository tenantRepository
    -RoleRepository roleRepository
    +getAllUsers() List~UserResponse~
    +getUserById(Long userId) UserResponse
    +updateUser(Long userId, UpdateUserRequest request) UserResponse
    +updateUserStatus(Long userId, String status) UserResponse
}
UserController ..> UserService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `UserService` | `userService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAllUsers()` | `ResponseEntity<List<UserResponse>>` |
| `getUserById(Long id)` | `ResponseEntity<UserResponse>` |
| `updateUser(Long id, UpdateUserRequest request)` | `ResponseEntity<UserResponse>` |
| `updateUserStatus(Long id, String status)` | `ResponseEntity<UserResponse>` |
| `createUser(CreateUserRequest request)` | `ResponseEntity<UserResponse>` |
| `resetPassword(Long id, ResetPasswordRequest request)` | `ResponseEntity<ApiResponse<Void>>` |


<a id="class-authservice"></a>
#### AuthService

**Mã nguồn:** [`AuthService`](../backend/src/main/java/com/scentstation/service/AuthService.java).

```mermaid
classDiagram
direction TB
class AuthService {
    -UserRepository userRepository
    -PasswordEncoder passwordEncoder
    -JwtService jwtService
    +login(LoginRequest request) AuthResponse
}
class UserRepository {
    +findByUsername(String username) Optional~User~
    +findByEmail(String email) Optional~User~
    +existsByUsername(String username) boolean
    +existsByEmail(String email) boolean
}
<<interface>> UserRepository
class PasswordEncoder {
    +matches(CharSequence rawPassword, String encodedPassword) boolean
    +encode(CharSequence rawPassword) String
}
<<interface>> PasswordEncoder
class JwtService {
    -SecretKey secretKey
    -long expiration
    +generateToken(String username, Map claims) String
    +extractUsername(String token) String
    +extractUserId(String token) Long
    +extractTenantId(String token) Long
}
AuthService ..> UserRepository
AuthService ..> PasswordEncoder
AuthService ..> JwtService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `UserRepository` | `userRepository` |
| - | `PasswordEncoder` | `passwordEncoder` |
| - | `JwtService` | `jwtService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `login(LoginRequest request)` | `AuthResponse` |


<a id="class-jwtservice"></a>
#### JwtService

**Mã nguồn:** [`JwtService`](../backend/src/main/java/com/scentstation/service/JwtService.java).

```mermaid
classDiagram
direction TB
class JwtService {
    -SecretKey secretKey
    -long expiration
    +generateToken(...) String
    +extractUsername(String token) String
    +extractUserId(String token) Long
    +extractTenantId(String token) Long
}
class SecretKey {
    +getAlgorithm() String
    +getFormat() String
    +getEncoded() byte[]
}
<<interface>> SecretKey
JwtService ..> SecretKey
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `SecretKey` | `secretKey` |
| - | `long` | `expiration` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `generateToken(String username, Map<String, Object> claims)` | `String` |
| `extractUsername(String token)` | `String` |
| `extractUserId(String token)` | `Long` |
| `extractTenantId(String token)` | `Long` |
| `extractTenantCode(String token)` | `String` |
| `extractFullName(String token)` | `String` |
| `extractRoles(String token)` | `List<String>` |
| `extractClaim(String token, Function<Claims, T> claimsResolver)` | `<T> T` |
| `isTokenExpired(String token)` | `boolean` |
| `isTokenValid(String token, String username)` | `boolean` |
| `extractTokenVersion(String token)` | `Long` |


<a id="class-passwordservice"></a>
#### PasswordService

**Mã nguồn:** [`PasswordService`](../backend/src/main/java/com/scentstation/service/PasswordService.java).

```mermaid
classDiagram
direction TB
class PasswordService {
    -UserRepository userRepository
    -PasswordEncoder passwordEncoder
    -CurrentUserService currentUserService
    -AuditLogService auditLogService
    +changePassword(ChangePasswordRequest request) void
    +resetPassword(...) void
}
class UserRepository {
    +save(User entity) User
    +findByIdForUpdate(Long id) Optional~User~
    +findByUsername(String username) Optional~User~
    +findByEmail(String email) Optional~User~
}
<<interface>> UserRepository
class PasswordEncoder {
    +matches(CharSequence rawPassword, String encodedPassword) boolean
    +encode(CharSequence rawPassword) String
}
<<interface>> PasswordEncoder
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class AuditLogService {
    -AuditLogRepository auditLogRepository
    -CurrentUserService currentUserService
    -ObjectMapper objectMapper
    +record(AuditAction, String, Long, Long, Long, Map, Map) AuditLog
    +hasRefillLock(Long tenantId, Long slotId) boolean
    +recordUserCreated(User createdUser) AuditLog
    +recordUserStatusChanged(User targetUser, String oldStatus, String newStatus) AuditLog
}
PasswordService ..> UserRepository
PasswordService ..> PasswordEncoder
PasswordService ..> CurrentUserService
PasswordService ..> AuditLogService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `UserRepository` | `userRepository` |
| - | `PasswordEncoder` | `passwordEncoder` |
| - | `CurrentUserService` | `currentUserService` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `changePassword(ChangePasswordRequest request)` | `void` |
| `resetPassword(Long userId, ResetPasswordRequest request)` | `void` |


<a id="class-profileservice"></a>
#### ProfileService

**Mã nguồn:** [`ProfileService`](../backend/src/main/java/com/scentstation/service/ProfileService.java).

```mermaid
classDiagram
direction TB
class ProfileService {
    -UserRepository userRepository
    -CurrentUserService currentUserService
    +getMyProfile() ProfileResponse
}
class UserRepository {
    +findById(Long id) Optional~User~
    +findByUsername(String username) Optional~User~
    +findByEmail(String email) Optional~User~
    +existsByUsername(String username) boolean
}
<<interface>> UserRepository
class CurrentUserService {
    +getCurrentUserId() Long
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
ProfileService ..> UserRepository
ProfileService ..> CurrentUserService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `UserRepository` | `userRepository` |
| - | `CurrentUserService` | `currentUserService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getMyProfile()` | `ProfileResponse` |


<a id="class-userservice"></a>
#### UserService

**Mã nguồn:** [`UserService`](../backend/src/main/java/com/scentstation/service/UserService.java).

```mermaid
classDiagram
direction TB
class UserService {
    -UserRepository userRepository
    -UserMapper userMapper
    -CurrentUserService currentUserService
    -TenantRepository tenantRepository
    -RoleRepository roleRepository
    +resetPassword(...) void
    +getAllUsers() List
    +getUserById(Long userId) UserResponse
    +updateUser(...) UserResponse
}
class UserRepository {
    +save(User entity) User
    +saveAndFlush(User entity) User
    +findAll() List~User~
    +findAllByTenant_Id(Long tenantId) List~User~
}
<<interface>> UserRepository
class UserMapper {
    +toResponse(User user) UserResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class TenantRepository {
    +findById(Long id) Optional~Tenant~
    +findByCode(String code) Optional~Tenant~
    +existsByCode(String code) boolean
    +existsByCodeAndIdNot(String code, Long id) boolean
}
<<interface>> TenantRepository
class RoleRepository {
    +findByCode(String code) Optional~Role~
    +existsByCode(String code) boolean
}
<<interface>> RoleRepository
UserService ..> UserRepository
UserService ..> UserMapper
UserService ..> CurrentUserService
UserService ..> TenantRepository
UserService ..> RoleRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `UserRepository` | `userRepository` |
| - | `UserMapper` | `userMapper` |
| - | `CurrentUserService` | `currentUserService` |
| - | `TenantRepository` | `tenantRepository` |
| - | `RoleRepository` | `roleRepository` |
| - | `PasswordEncoder` | `passwordEncoder` |
| - | `PasswordService` | `passwordService` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `resetPassword(Long userId, ResetPasswordRequest request)` | `void` |
| `getAllUsers()` | `List<UserResponse>` |
| `getUserById(Long userId)` | `UserResponse` |
| `updateUser(Long userId, UpdateUserRequest request)` | `UserResponse` |
| `updateUserStatus(Long userId, String status)` | `UserResponse` |
| `createUser(CreateUserRequest request)` | `UserResponse` |


### 3.2 Quản trị thương hiệu

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Platform Super Admin; Brand Admin trong phạm vi được cấp |
| Input | Thông tin thương hiệu, tài khoản, role |
| Output | Bản ghi tenant/user và trạng thái |
| Luồng | Chọn phạm vi; kiểm tra dữ liệu; lưu; tải lại danh sách |
| Ngoại lệ | Trùng mã hoặc tài khoản, tenant ngoài phạm vi: từ chối |
| Quy tắc | Tenant là ranh giới dữ liệu; không cấp quyền platform tùy ý. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    TenantController --> TenantService
    UserController --> UserService
```

<a id="class-tenantcontroller"></a>
#### TenantController

**Mã nguồn:** [`TenantController`](../backend/src/main/java/com/scentstation/controller/TenantController.java).

```mermaid
classDiagram
direction TB
class TenantController {
    -TenantService tenantService
    +getAllTenants() ResponseEntity
    +getTenantById(Long id) ResponseEntity
    +updateTenant(...) ResponseEntity
    +createTenant(CreateTenantRequest request) ResponseEntity
}
class TenantService {
    -TenantRepository tenantRepository
    -TenantMapper tenantMapper
    -CurrentUserService currentUserService
    -AuditLogService auditLogService
    +getAllTenants() List~TenantResponse~
    +getTenantById(Long id) TenantResponse
    +updateTenant(Long id, UpdateTenantRequest request) TenantResponse
    +createTenant(CreateTenantRequest request) TenantResponse
}
TenantController ..> TenantService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `TenantService` | `tenantService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAllTenants()` | `ResponseEntity<List<TenantResponse>>` |
| `getTenantById(Long id)` | `ResponseEntity<TenantResponse>` |
| `updateTenant(Long id, UpdateTenantRequest request)` | `ResponseEntity<TenantResponse>` |
| `createTenant(CreateTenantRequest request)` | `ResponseEntity<TenantResponse>` |


#### UserController

Xem [đặc tả UserController](#class-usercontroller) ở module đã mô tả trước đó.


<a id="class-tenantservice"></a>
#### TenantService

**Mã nguồn:** [`TenantService`](../backend/src/main/java/com/scentstation/service/TenantService.java).

```mermaid
classDiagram
direction TB
class TenantService {
    -TenantRepository tenantRepository
    -TenantMapper tenantMapper
    -CurrentUserService currentUserService
    -AuditLogService auditLogService
    +getAllTenants() List
    +getTenantById(Long id) TenantResponse
    +updateTenant(...) TenantResponse
    +validateTenantCode(String code) void
}
class TenantRepository {
    +findAll() List~Tenant~
    +save(Tenant entity) Tenant
    +findById(Long id) Optional~Tenant~
    +saveAndFlush(Tenant entity) Tenant
}
<<interface>> TenantRepository
class TenantMapper {
    +toResponse(Tenant tenant) TenantResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class AuditLogService {
    -AuditLogRepository auditLogRepository
    -CurrentUserService currentUserService
    -ObjectMapper objectMapper
    +record(AuditAction, String, Long, Long, Long, Map, Map) AuditLog
    +hasRefillLock(Long tenantId, Long slotId) boolean
    +recordUserCreated(User createdUser) AuditLog
    +recordUserStatusChanged(User targetUser, String oldStatus, String newStatus) AuditLog
}
TenantService ..> TenantRepository
TenantService ..> TenantMapper
TenantService ..> CurrentUserService
TenantService ..> AuditLogService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `TenantRepository` | `tenantRepository` |
| - | `TenantMapper` | `tenantMapper` |
| - | `CurrentUserService` | `currentUserService` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAllTenants()` | `List<TenantResponse>` |
| `getTenantById(Long id)` | `TenantResponse` |
| `updateTenant(Long id, UpdateTenantRequest request)` | `TenantResponse` |
| `validateTenantCode(String code)` | `void` |
| `createTenant(CreateTenantRequest request)` | `TenantResponse` |


#### UserService

Xem [đặc tả UserService](#class-userservice) ở module đã mô tả trước đó.


### 3.3 Danh mục và thiết bị

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Quản trị có quyền; Ops theo phạm vi API |
| Input | Địa điểm, SKU, giá, lượng mỗi lượt, máy, khe và sản phẩm |
| Output | Danh mục đã lưu; trạng thái máy/khe |
| Luồng | Kiểm tra liên kết tenant; xác thực giá và dung tích; lưu cấu hình; kiểm tra danh sách |
| Ngoại lệ | Sản phẩm/địa điểm đang dùng hoặc dữ liệu không hợp lệ: từ chối thao tác không an toàn |
| Quy tắc | Số khe hiển thị khác khóa chính slot ID; không dùng trạng thái vận hành thay heartbeat. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    LocationController --> LocationService
    MachineController --> MachineService
    MachineSlotController --> MachineSlotService
    ProductController --> ProductService
```

<a id="class-locationcontroller"></a>
#### LocationController

**Mã nguồn:** [`LocationController`](../backend/src/main/java/com/scentstation/controller/LocationController.java).

```mermaid
classDiagram
direction TB
class LocationController {
    -LocationService service
    +getAll(...) ResponseEntity
    +getById(Long id) ResponseEntity
    +create(CreateLocationRequest request) ResponseEntity
    +update(...) ResponseEntity
}
class LocationService {
    -LocationRepository locations
    -TenantRepository tenants
    -LocationMapper mapper
    -CurrentUserService currentUsers
    -AuditLogService auditLogService
    +getAll(String status, String name, Long requestedTenantId) List~LocationResponse~
    +getById(Long id) LocationResponse
    +create(CreateLocationRequest request) LocationResponse
    +update(Long id, UpdateLocationRequest request) LocationResponse
}
LocationController ..> LocationService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `LocationService` | `service` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAll(String status, String name, Long tenantId)` | `ResponseEntity<List<LocationResponse>>` |
| `getById(Long id)` | `ResponseEntity<LocationResponse>` |
| `create(CreateLocationRequest request)` | `ResponseEntity<LocationResponse>` |
| `update(Long id, UpdateLocationRequest request)` | `ResponseEntity<LocationResponse>` |
| `delete(Long id)` | `ResponseEntity<ApiResponse<Void>>` |


<a id="class-machinecontroller"></a>
#### MachineController

**Mã nguồn:** [`MachineController`](../backend/src/main/java/com/scentstation/controller/MachineController.java).

```mermaid
classDiagram
direction TB
class MachineController {
    -MachineService machineService
    +getAllMachines(...) ResponseEntity
    +getMachineById(Long id) ResponseEntity
    +createMachine(CreateMachineRequest request) ResponseEntity
    +updateMachine(...) ResponseEntity
}
class MachineService {
    -MachineRepository machineRepository
    -LocationRepository locationRepository
    -TenantRepository tenantRepository
    -MachineMapper machineMapper
    -CurrentUserService currentUserService
    +getAll(String, String, Long, Long) List~MachineResponse~
    +getById(Long id) MachineResponse
    +create(CreateMachineRequest request) MachineResponse
    +update(Long id, UpdateMachineRequest request) MachineResponse
}
MachineController ..> MachineService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MachineService` | `machineService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAllMachines(String connectionStatus, String operationalStatus, Long locationId, Long tenantId)` | `ResponseEntity<List<MachineResponse>>` |
| `getMachineById(Long id)` | `ResponseEntity<MachineResponse>` |
| `createMachine(CreateMachineRequest request)` | `ResponseEntity<MachineResponse>` |
| `updateMachine(Long id, UpdateMachineRequest request)` | `ResponseEntity<MachineResponse>` |
| `deleteMachine(Long id)` | `ResponseEntity<ApiResponse<Void>>` |
| `updateOperationalStatus(Long id, String status)` | `ResponseEntity<MachineResponse>` |
| `updateConnectionStatus(Long id, String status)` | `ResponseEntity<MachineResponse>` |


<a id="class-machineslotcontroller"></a>
#### MachineSlotController

**Mã nguồn:** [`MachineSlotController`](../backend/src/main/java/com/scentstation/controller/MachineSlotController.java).

```mermaid
classDiagram
direction TB
class MachineSlotController {
    -MachineSlotService machineSlotService
    +getSlotsByMachine(Long machineId) ResponseEntity
    +getSlot(Long id) ResponseEntity
    +createSlot(...) ResponseEntity
    +updateSlot(...) ResponseEntity
}
class MachineSlotService {
    -MachineRepository machineRepository
    -ProductRepository productRepository
    -MachineSlotRepository machineSlotRepository
    -InventoryTransactionRepository inventoryTransactionRepository
    -MachineSlotMapper machineSlotMapper
    +getSlotsByMachine(Long machineId) MachineSlotListResponse
    +getSlot(Long id) MachineSlotResponse
    +createSlot(Long machineId, CreateMachineSlotRequest request) MachineSlotResponse
    +updateSlot(Long id, UpdateMachineSlotRequest request) MachineSlotResponse
}
MachineSlotController ..> MachineSlotService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MachineSlotService` | `machineSlotService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getSlotsByMachine(Long machineId)` | `ResponseEntity<MachineSlotListResponse>` |
| `getSlot(Long id)` | `ResponseEntity<MachineSlotResponse>` |
| `createSlot(Long machineId, CreateMachineSlotRequest request)` | `ResponseEntity<MachineSlotResponse>` |
| `updateSlot(Long id, UpdateMachineSlotRequest request)` | `ResponseEntity<MachineSlotResponse>` |
| `updateSlotStatus(Long id, UpdateMachineSlotStatusRequest request)` | `ResponseEntity<MachineSlotResponse>` |
| `disableSlot(Long id)` | `ResponseEntity<MachineSlotResponse>` |


<a id="class-productcontroller"></a>
#### ProductController

**Mã nguồn:** [`ProductController`](../backend/src/main/java/com/scentstation/controller/ProductController.java).

```mermaid
classDiagram
direction TB
class ProductController {
    -ProductService service
    +getAll(...) ResponseEntity
    +getById(Long id) ResponseEntity
    +create(CreateProductRequest request) ResponseEntity
    +update(...) ResponseEntity
}
class ProductService {
    -ProductRepository products
    -TenantRepository tenants
    -ProductMapper mapper
    -CurrentUserService currentUsers
    -AuditLogService auditLogService
    +getAll(String status, String name, Long requestedTenantId) List~ProductResponse~
    +getById(Long id) ProductResponse
    +create(CreateProductRequest request) ProductResponse
    +update(Long id, UpdateProductRequest request) ProductResponse
}
ProductController ..> ProductService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `ProductService` | `service` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAll(String status, String name, Long tenantId)` | `ResponseEntity<List<ProductResponse>>` |
| `getById(Long id)` | `ResponseEntity<ProductResponse>` |
| `create(CreateProductRequest request)` | `ResponseEntity<ProductResponse>` |
| `update(Long id, UpdateProductRequest request)` | `ResponseEntity<ProductResponse>` |
| `delete(Long id)` | `ResponseEntity<ApiResponse<Void>>` |


<a id="class-locationservice"></a>
#### LocationService

**Mã nguồn:** [`LocationService`](../backend/src/main/java/com/scentstation/service/LocationService.java).

```mermaid
classDiagram
direction TB
class LocationService {
    -LocationRepository locations
    -TenantRepository tenants
    -LocationMapper mapper
    -CurrentUserService currentUsers
    -AuditLogService auditLogService
    +getAll(...) List
    +getById(Long id) LocationResponse
    +create(CreateLocationRequest request) LocationResponse
    +update(...) LocationResponse
}
class LocationRepository {
    +save(Location entity) Location
    +findById(Long id) Optional~Location~
    +search(Long tenantId, String status, String name) List~Location~
    +countMachinesByLocationId(Long locationId) long
}
<<interface>> LocationRepository
class TenantRepository {
    +findById(Long id) Optional~Tenant~
    +findByCode(String code) Optional~Tenant~
    +existsByCode(String code) boolean
    +existsByCodeAndIdNot(String code, Long id) boolean
}
<<interface>> TenantRepository
class LocationMapper {
    +toResponse(Location l) LocationResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class AuditLogService {
    -AuditLogRepository auditLogRepository
    -CurrentUserService currentUserService
    -ObjectMapper objectMapper
    +record(AuditAction, String, Long, Long, Long, Map, Map) AuditLog
    +hasRefillLock(Long tenantId, Long slotId) boolean
    +recordUserCreated(User createdUser) AuditLog
    +recordUserStatusChanged(User targetUser, String oldStatus, String newStatus) AuditLog
}
LocationService ..> LocationRepository
LocationService ..> TenantRepository
LocationService ..> LocationMapper
LocationService ..> CurrentUserService
LocationService ..> AuditLogService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `LocationRepository` | `locations` |
| - | `TenantRepository` | `tenants` |
| - | `LocationMapper` | `mapper` |
| - | `CurrentUserService` | `currentUsers` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAll(String status, String name, Long requestedTenantId)` | `List<LocationResponse>` |
| `getById(Long id)` | `LocationResponse` |
| `create(CreateLocationRequest request)` | `LocationResponse` |
| `update(Long id, UpdateLocationRequest request)` | `LocationResponse` |
| `delete(Long id)` | `void` |


<a id="class-machineservice"></a>
#### MachineService

**Mã nguồn:** [`MachineService`](../backend/src/main/java/com/scentstation/service/MachineService.java).

```mermaid
classDiagram
direction TB
class MachineService {
    -MachineRepository machineRepository
    -LocationRepository locationRepository
    -TenantRepository tenantRepository
    -MachineMapper machineMapper
    -CurrentUserService currentUserService
    +getAll(...) List
    +getById(Long id) MachineResponse
    +create(CreateMachineRequest request) MachineResponse
    +update(...) MachineResponse
}
class MachineRepository {
    +saveAndFlush(Machine entity) Machine
    +save(Machine entity) Machine
    +search(Long, String, String, Long) List~Machine~
    +existsByMachineCode(String machineCode) boolean
}
<<interface>> MachineRepository
class LocationRepository {
    +findById(Long id) Optional~Location~
    +findByIdAndTenantId(Long id, Long tenantId) Optional~Location~
    +search(Long tenantId, String status, String name) List~Location~
    +countMachinesByLocationId(Long locationId) long
}
<<interface>> LocationRepository
class TenantRepository {
    +findById(Long id) Optional~Tenant~
    +findByCode(String code) Optional~Tenant~
    +existsByCode(String code) boolean
    +existsByCodeAndIdNot(String code, Long id) boolean
}
<<interface>> TenantRepository
class MachineMapper {
    +toResponse(Machine machine) MachineResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
MachineService ..> MachineRepository
MachineService ..> LocationRepository
MachineService ..> TenantRepository
MachineService ..> MachineMapper
MachineService ..> CurrentUserService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MachineRepository` | `machineRepository` |
| - | `LocationRepository` | `locationRepository` |
| - | `TenantRepository` | `tenantRepository` |
| - | `MachineMapper` | `machineMapper` |
| - | `CurrentUserService` | `currentUserService` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAll(String connectionStatus, String operationalStatus, Long locationId, Long requestedTenantId)` | `List<MachineResponse>` |
| `getById(Long id)` | `MachineResponse` |
| `create(CreateMachineRequest request)` | `MachineResponse` |
| `update(Long id, UpdateMachineRequest request)` | `MachineResponse` |
| `delete(Long id)` | `void` |
| `updateOperationalStatus(Long id, String status)` | `MachineResponse` |
| `updateConnectionStatus(Long id, String status)` | `MachineResponse` |


<a id="class-machineslotservice"></a>
#### MachineSlotService

**Mã nguồn:** [`MachineSlotService`](../backend/src/main/java/com/scentstation/service/MachineSlotService.java).

```mermaid
classDiagram
direction TB
class MachineSlotService {
    -MachineRepository machineRepository
    -ProductRepository productRepository
    -MachineSlotRepository machineSlotRepository
    -InventoryTransactionRepository inventoryTransactionRepository
    -MachineSlotMapper machineSlotMapper
    +getSlotsByMachine(Long machineId) MachineSlotListResponse
    +getSlot(Long id) MachineSlotResponse
    +createSlot(...) MachineSlotResponse
    +updateSlot(...) MachineSlotResponse
}
class MachineRepository {
    +findById(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class ProductRepository {
    +findById(Long id) Optional~Product~
    +search(Long tenantId, String status, String name) List~Product~
    +findByIdAndTenantId(Long id, Long tenantId) Optional~Product~
    +existsByTenantIdAndSku(Long tenantId, String sku) boolean
}
<<interface>> ProductRepository
class MachineSlotRepository {
    +saveAndFlush(MachineSlot entity) MachineSlot
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +existsByMachine_IdAndSlotNumber(Long machineId, Integer slotNumber) boolean
    +existsByMachine_IdAndSlotNumberAndIdNot(Long machineId, Integer slotNumber, Long id) boolean
}
<<interface>> MachineSlotRepository
class InventoryTransactionRepository {
    +saveAndFlush(InventoryTransaction entity) InventoryTransaction
    +findBySlot_IdOrderByCreatedAtDescIdDesc(Long slotId, Pageable pageable) List~InventoryTransaction~
}
<<interface>> InventoryTransactionRepository
class MachineSlotMapper {
    +toResponse(MachineSlot slot) MachineSlotResponse
}
MachineSlotService ..> MachineRepository
MachineSlotService ..> ProductRepository
MachineSlotService ..> MachineSlotRepository
MachineSlotService ..> InventoryTransactionRepository
MachineSlotService ..> MachineSlotMapper
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MachineRepository` | `machineRepository` |
| - | `ProductRepository` | `productRepository` |
| - | `MachineSlotRepository` | `machineSlotRepository` |
| - | `InventoryTransactionRepository` | `inventoryTransactionRepository` |
| - | `MachineSlotMapper` | `machineSlotMapper` |
| - | `CurrentUserService` | `currentUserService` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getSlotsByMachine(Long machineId)` | `MachineSlotListResponse` |
| `getSlot(Long id)` | `MachineSlotResponse` |
| `createSlot(Long machineId, CreateMachineSlotRequest request)` | `MachineSlotResponse` |
| `updateSlot(Long id, UpdateMachineSlotRequest request)` | `MachineSlotResponse` |
| `updateSlotStatus(Long id, String requestedStatus)` | `MachineSlotResponse` |
| `disableSlot(Long id)` | `MachineSlotResponse` |


<a id="class-productservice"></a>
#### ProductService

**Mã nguồn:** [`ProductService`](../backend/src/main/java/com/scentstation/service/ProductService.java).

```mermaid
classDiagram
direction TB
class ProductService {
    -ProductRepository products
    -TenantRepository tenants
    -ProductMapper mapper
    -CurrentUserService currentUsers
    -AuditLogService auditLogService
    +getAll(...) List
    +getById(Long id) ProductResponse
    +create(CreateProductRequest request) ProductResponse
    +update(...) ProductResponse
}
class ProductRepository {
    +save(Product entity) Product
    +findById(Long id) Optional~Product~
    +search(Long tenantId, String status, String name) List~Product~
    +existsByTenantIdAndSku(Long tenantId, String sku) boolean
}
<<interface>> ProductRepository
class TenantRepository {
    +findById(Long id) Optional~Tenant~
    +findByCode(String code) Optional~Tenant~
    +existsByCode(String code) boolean
    +existsByCodeAndIdNot(String code, Long id) boolean
}
<<interface>> TenantRepository
class ProductMapper {
    +toResponse(Product p) ProductResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class AuditLogService {
    -AuditLogRepository auditLogRepository
    -CurrentUserService currentUserService
    -ObjectMapper objectMapper
    +record(AuditAction, String, Long, Long, Long, Map, Map) AuditLog
    +hasRefillLock(Long tenantId, Long slotId) boolean
    +recordUserCreated(User createdUser) AuditLog
    +recordUserStatusChanged(User targetUser, String oldStatus, String newStatus) AuditLog
}
ProductService ..> ProductRepository
ProductService ..> TenantRepository
ProductService ..> ProductMapper
ProductService ..> CurrentUserService
ProductService ..> AuditLogService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `ProductRepository` | `products` |
| - | `TenantRepository` | `tenants` |
| - | `ProductMapper` | `mapper` |
| - | `CurrentUserService` | `currentUsers` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAll(String status, String name, Long requestedTenantId)` | `List<ProductResponse>` |
| `getById(Long id)` | `ProductResponse` |
| `create(CreateProductRequest request)` | `ProductResponse` |
| `update(Long id, UpdateProductRequest request)` | `ProductResponse` |
| `delete(Long id)` | `void` |


### 3.4 Kiosk catalog

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Khách kiosk |
| Input | Machine ID, khe lựa chọn |
| Output | Danh sách giá, lượng xịt, khả dụng |
| Luồng | Tải catalog; chọn sản phẩm; kiểm tra trạng thái; hiển thị giá từ server |
| Ngoại lệ | Máy offline hoặc khe hết/khóa: chặn mua |
| Quy tắc | Không tin giá từ client; không dùng mock catalog thay backend. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    KioskController --> KioskCatalogService
```

<a id="class-kioskcontroller"></a>
#### KioskController

**Mã nguồn:** [`KioskController`](../backend/src/main/java/com/scentstation/controller/KioskController.java).

```mermaid
classDiagram
direction TB
class KioskController {
    -KioskCatalogService kioskCatalogService
    -OrderService orderService
    +getAvailableProducts(Long machineId) ResponseEntity
    +getCatalog(Long machineId) ApiResponse
    +createOrder(CreateOrderRequest request) ResponseEntity
    +getKioskOrder(...) ResponseEntity
}
class KioskCatalogService {
    -MachineRepository machineRepository
    -MachineSlotRepository machineSlotRepository
    -InventoryPort inventoryPort
    -OrderRepository orderRepository
    +getAvailableProducts(Long machineId) List~KioskProductResponse~
    +getCatalog(Long machineId) List~KioskProductResponse~
}
class OrderService {
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    -MachineSlotRepository machineSlotRepository
    -OrderMapper orderMapper
    -KioskTokenService kioskTokenService
    +createOrder(CreateOrderRequest request) CreateOrderResponse
    +getKioskOrder(Long orderId, String orderToken) CreateOrderResponse
    +findOrderById(Long orderId) Optional~OrderSnapshot~
    +getOrderById(Long orderId) OrderSnapshot
}
KioskController ..> KioskCatalogService
KioskController ..> OrderService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `KioskCatalogService` | `kioskCatalogService` |
| - | `OrderService` | `orderService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAvailableProducts(Long machineId)` | `ResponseEntity<ApiResponse<List<KioskProductResponse>>>` |
| `getCatalog(Long machineId)` | `ApiResponse<List<KioskProductResponse>>` |
| `createOrder(CreateOrderRequest request)` | `ResponseEntity<ApiResponse<CreateOrderResponse>>` |
| `getKioskOrder(Long orderId, String orderToken)` | `ResponseEntity<ApiResponse<CreateOrderResponse>>` |


<a id="class-kioskcatalogservice"></a>
#### KioskCatalogService

**Mã nguồn:** [`KioskCatalogService`](../backend/src/main/java/com/scentstation/service/KioskCatalogService.java).

```mermaid
classDiagram
direction TB
class KioskCatalogService {
    -MachineRepository machineRepository
    -MachineSlotRepository machineSlotRepository
    -InventoryPort inventoryPort
    -OrderRepository orderRepository
    +getAvailableProducts(Long machineId) List
    +getCatalog(Long machineId) List
}
class MachineRepository {
    +findById(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class MachineSlotRepository {
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +findById(Long id) Optional~MachineSlot~
    +findByIdForUpdate(Long id) Optional~MachineSlot~
    +findStockAlertCandidates() List
}
<<interface>> MachineSlotRepository
class InventoryPort {
    +hasUnreconciledCommands(Long slotId) boolean
    +recordSuccessfulDispense(Long executionId) Optional~InventoryChanged~
}
<<interface>> InventoryPort
class OrderRepository {
    +countActiveOrdersBySlotId(Long slotId, LocalDateTime now) long
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +findByIdForUpdate(Long id) Optional~Order~
    +search(Long tenantId, Long machineId, String status) List~Order~
}
<<interface>> OrderRepository
KioskCatalogService ..> MachineRepository
KioskCatalogService ..> MachineSlotRepository
KioskCatalogService ..> InventoryPort
KioskCatalogService ..> OrderRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MachineRepository` | `machineRepository` |
| - | `MachineSlotRepository` | `machineSlotRepository` |
| - | `InventoryPort` | `inventoryPort` |
| - | `OrderRepository` | `orderRepository` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getAvailableProducts(Long machineId)` | `List<KioskProductResponse>` |
| `getCatalog(Long machineId)` | `List<KioskProductResponse>` |


### 3.5 Tạo đơn và hết hạn

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Khách kiosk; quản lý xem đơn |
| Input | Machine ID, slot ID, token đơn khi truy vấn |
| Output | Đơn hàng và thời hạn thanh toán |
| Luồng | Kiểm tra khe; tạo đơn; trả token; poll đến trạng thái kết thúc |
| Ngoại lệ | Đơn cạnh tranh, thiếu tồn kho, hết hạn: từ chối hoặc hiển thị trạng thái thích hợp |
| Quy tắc | Không phát lệnh xịt cho đơn chưa được xác nhận thanh toán. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    OrderController --> OrderService
```

<a id="class-ordercontroller"></a>
#### OrderController

**Mã nguồn:** [`OrderController`](../backend/src/main/java/com/scentstation/controller/OrderController.java).

```mermaid
classDiagram
direction TB
class OrderController {
    -OrderService orderService
    +getOrders(...) ResponseEntity
    +getOrder(Long id) ResponseEntity
}
class OrderService {
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    -MachineSlotRepository machineSlotRepository
    -OrderMapper orderMapper
    -KioskTokenService kioskTokenService
    +getOrders(Long machineId, String status) List~OrderResponse~
    +getOrder(Long orderId) OrderResponse
    +findOrderById(Long orderId) Optional~OrderSnapshot~
    +getOrderById(Long orderId) OrderSnapshot
}
OrderController ..> OrderService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `OrderService` | `orderService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getOrders(Long machineId, String status)` | `ResponseEntity<ApiResponse<List<OrderResponse>>>` |
| `getOrder(Long id)` | `ResponseEntity<ApiResponse<OrderResponse>>` |


<a id="class-ordereventhandler"></a>
#### OrderEventHandler

**Mã nguồn:** [`OrderEventHandler`](../backend/src/main/java/com/scentstation/service/OrderEventHandler.java).

```mermaid
classDiagram
direction TB
class OrderEventHandler {
    -OrderService orderService
    +onPaymentNotice(PaymentNotice notice) void
    +onDispenseResult(DispenseResultEvent event) void
}
class OrderService {
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    -MachineSlotRepository machineSlotRepository
    -OrderMapper orderMapper
    -KioskTokenService kioskTokenService
    +processPaymentResult(PaymentResultEvent event) Optional~DispenseDispatchPlan~
    +markDispenseDispatchFailed(Long orderId) void
    +processDispenseResult(DispenseResultEvent event) void
    +findOrderById(Long orderId) Optional~OrderSnapshot~
}
OrderEventHandler ..> OrderService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `OrderService` | `orderService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `onPaymentNotice(PaymentNotice notice)` | `void` |
| `onDispenseResult(DispenseResultEvent event)` | `void` |


<a id="class-orderexpiryjob"></a>
#### OrderExpiryJob

**Mã nguồn:** [`OrderExpiryJob`](../backend/src/main/java/com/scentstation/service/OrderExpiryJob.java).

```mermaid
classDiagram
direction TB
class OrderExpiryJob {
    -OrderService orderService
    +expireOrders() void
}
class OrderService {
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    -MachineSlotRepository machineSlotRepository
    -OrderMapper orderMapper
    -KioskTokenService kioskTokenService
    +expirePendingOrders(LocalDateTime now) int
    +findOrderById(Long orderId) Optional~OrderSnapshot~
    +getOrderById(Long orderId) OrderSnapshot
    +existsById(Long orderId) boolean
}
OrderExpiryJob ..> OrderService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `OrderService` | `orderService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `expireOrders()` | `void` |


<a id="class-orderincidentclassifier"></a>
#### OrderIncidentClassifier

**Mã nguồn:** [`OrderIncidentClassifier`](../backend/src/main/java/com/scentstation/service/OrderIncidentClassifier.java).

```mermaid
classDiagram
direction TB
class OrderIncidentClassifier {
    +classify(...) Incident
}
```

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `classify(OrderResponse order, CommandContext context, List<PaymentEvidence> ledger)` | `Incident` |

**Record nội bộ:** `record Incident(Code code, Team team, boolean canSynchronize, Long executionId)`


<a id="class-orderreconciliationservice"></a>
#### OrderReconciliationService

**Mã nguồn:** [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java).

```mermaid
classDiagram
direction TB
class OrderReconciliationService {
    -OrderRepository orders
    -MachineRepository machines
    -MachineSlotRepository slots
    -DispenseCommandRepository commands
    -DispenseExecutionRepository executions
    +reconcile(...) Result
}
class OrderRepository {
    +saveAndFlush(Order entity) Order
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +findByIdForUpdate(Long id) Optional~Order~
    +search(Long tenantId, Long machineId, String status) List~Order~
}
<<interface>> OrderRepository
class MachineRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class MachineSlotRepository {
    +findByIdForUpdate(Long id) Optional~MachineSlot~
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +findById(Long id) Optional~MachineSlot~
    +findStockAlertCandidates() List
}
<<interface>> MachineSlotRepository
class DispenseCommandRepository {
    +findByOrderIdForUpdate(Long orderId) Optional~DispenseCommand~
    +findById(Long id) Optional~DispenseCommand~
    +findFirstAckTime(Long machineId, String message) LocalDateTime
    +findByCommandToken(String commandToken) Optional~DispenseCommand~
}
<<interface>> DispenseCommandRepository
class DispenseExecutionRepository {
    +findByCommand_Id(Long commandId) Optional~DispenseExecution~
}
<<interface>> DispenseExecutionRepository
OrderReconciliationService ..> OrderRepository
OrderReconciliationService ..> MachineRepository
OrderReconciliationService ..> MachineSlotRepository
OrderReconciliationService ..> DispenseCommandRepository
OrderReconciliationService ..> DispenseExecutionRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `OrderRepository` | `orders` |
| - | `MachineRepository` | `machines` |
| - | `MachineSlotRepository` | `slots` |
| - | `DispenseCommandRepository` | `commands` |
| - | `DispenseExecutionRepository` | `executions` |
| - | `PaymentRepository` | `payments` |
| - | `DispenseReconciliationService` | `dispense` |
| - | `AuditLogService` | `audit` |
| - | `CurrentUserService` | `users` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `reconcile(Long orderId, OrderReconciliationRequest request)` | `Result` |

**Record nội bộ:** `record Result(Long orderId, String status, boolean orderChanged, boolean inventoryChanged, String disposition)`


<a id="class-orderrecoveryjob"></a>
#### OrderRecoveryJob

**Mã nguồn:** [`OrderRecoveryJob`](../backend/src/main/java/com/scentstation/service/OrderRecoveryJob.java).

```mermaid
classDiagram
direction TB
class OrderRecoveryJob {
    -OrderRepository orderRepository
    -StalledOrderRecoveryService recovery
    +detectStalledOrders() void
}
class OrderRepository {
    +findStalledOrdersWithoutCommand(LocalDateTime cutoff, Pageable pageable) List~Order~
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +findByIdForUpdate(Long id) Optional~Order~
    +search(Long tenantId, Long machineId, String status) List~Order~
}
<<interface>> OrderRepository
class StalledOrderRecoveryService {
    -OrderRepository orders
    -DispenseCommandRepository commands
    +recover(Long id, LocalDateTime cutoff) boolean
}
OrderRecoveryJob ..> OrderRepository
OrderRecoveryJob ..> StalledOrderRecoveryService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `OrderRepository` | `orderRepository` |
| - | `StalledOrderRecoveryService` | `recovery` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `detectStalledOrders()` | `void` |


<a id="class-orderservice"></a>
#### OrderService

**Mã nguồn:** [`OrderService`](../backend/src/main/java/com/scentstation/service/OrderService.java).

```mermaid
classDiagram
direction TB
class OrderService {
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    -MachineSlotRepository machineSlotRepository
    -OrderMapper orderMapper
    -KioskTokenService kioskTokenService
    +findOrderById(Long orderId) Optional
    +getOrderById(Long orderId) OrderSnapshot
    +existsById(Long orderId) boolean
    +createOrder(CreateOrderRequest request) CreateOrderResponse
}
class OrderRepository {
    +findById(Long id) Optional~Order~
    +existsById(Long id) boolean
    +save(Order entity) Order
    +countActiveOrdersBySlotId(Long slotId, LocalDateTime now) long
}
<<interface>> OrderRepository
class MachineRepository {
    +findById(Long id) Optional~Machine~
    +findByIdForUpdate(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
}
<<interface>> MachineRepository
class MachineSlotRepository {
    +findByIdForUpdate(Long id) Optional~MachineSlot~
    +findById(Long id) Optional~MachineSlot~
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +findStockAlertCandidates() List
}
<<interface>> MachineSlotRepository
class OrderMapper {
    +toKioskResponse(Order order, String accessToken) CreateOrderResponse
    +toSnapshot(Order order) OrderSnapshot
    +toResponse(Order order) OrderResponse
}
class KioskTokenService {
    -String secret
    +issue(Long orderId) String
    +verify(String token, Long orderId) boolean
}
OrderService ..> OrderRepository
OrderService ..> MachineRepository
OrderService ..> MachineSlotRepository
OrderService ..> OrderMapper
OrderService ..> KioskTokenService
class OrderPort
<<interface>> OrderPort
OrderPort <|.. OrderService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `OrderRepository` | `orderRepository` |
| - | `MachineRepository` | `machineRepository` |
| - | `MachineSlotRepository` | `machineSlotRepository` |
| - | `OrderMapper` | `orderMapper` |
| - | `KioskTokenService` | `kioskTokenService` |
| - | `CurrentUserService` | `currentUserService` |
| - | `DispensePort` | `dispensePort` |
| - | `InventoryPort` | `inventoryPort` |
| - | `long` | `orderExpiryMinutes` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `findOrderById(Long orderId)` | `Optional<OrderSnapshot>` |
| `getOrderById(Long orderId)` | `OrderSnapshot` |
| `existsById(Long orderId)` | `boolean` |
| `createOrder(CreateOrderRequest request)` | `CreateOrderResponse` |
| `getKioskOrder(Long orderId, String orderToken)` | `CreateOrderResponse` |
| `getOrders(Long machineId, String status)` | `List<OrderResponse>` |
| `getOrder(Long orderId)` | `OrderResponse` |
| `processPaymentResult(PaymentResultEvent event)` | `Optional<DispenseDispatchPlan>` |
| `dispatchToIoT(DispenseDispatchPlan plan)` | `void` |
| `markDispenseDispatchFailed(Long orderId)` | `void` |
| `processDispenseResult(DispenseResultEvent event)` | `void` |
| `expirePendingOrders(LocalDateTime now)` | `int` |

**Record nội bộ:** `record DispenseDispatchPlan(OrderSnapshot orderSnapshot, BigDecimal volumeMl)`


### 3.6 Thanh toán mô phỏng

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Khách kiosk; quản lý theo RBAC |
| Input | Đơn, token, dữ liệu thanh toán demo |
| Output | Payment và trạng thái đơn |
| Luồng | Xác thực phiên và cấu hình demo; xử lý giao dịch; cập nhật trạng thái; theo dõi lệnh |
| Ngoại lệ | Sai token, callback trùng, hết hạn hoặc sai số tiền: xử lý theo guard |
| Quy tắc | Không chuyển tiền thật; không tính giao dịch mock là doanh thu thật. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    MockPaymentController --> PaymentService
    PaymentController --> PaymentService
```

<a id="class-mockpaymentcontroller"></a>
#### MockPaymentController

**Mã nguồn:** [`MockPaymentController`](../backend/src/main/java/com/scentstation/controller/MockPaymentController.java).

```mermaid
classDiagram
direction TB
class MockPaymentController {
    -PaymentService paymentService
    -MockPaymentProvider provider
    +callback(MockPaymentCallbackRequest request) ResponseEntity
}
class PaymentService {
    -PaymentRepository paymentRepository
    -OrderRepository orderRepository
    -PaymentMapper paymentMapper
    -CurrentUserService currentUserService
    -ApplicationEventPublisher eventPublisher
    +processManagementCallback(PaymentNotice notice) PaymentView
    +createPayment(Long orderId) PaymentView
    +simulateKioskPayment(Long orderId, Long demoMachineId) PaymentView
    +processCallback(PaymentNotice notice) PaymentView
}
class MockPaymentProvider {
    +verify(MockPaymentCallbackRequest request) PaymentNotice
    +name() String
}
MockPaymentController ..> PaymentService
MockPaymentController ..> MockPaymentProvider
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `PaymentService` | `paymentService` |
| - | `MockPaymentProvider` | `provider` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `callback(MockPaymentCallbackRequest request)` | `ResponseEntity<PaymentResponse>` |


<a id="class-paymentcontroller"></a>
#### PaymentController

**Mã nguồn:** [`PaymentController`](../backend/src/main/java/com/scentstation/controller/PaymentController.java).

```mermaid
classDiagram
direction TB
class PaymentController {
    -PaymentService paymentService
    -KioskTokenService kioskTokenService
    -Environment environment
    +createKioskPayment(...) ResponseEntity
    +kioskDemoCapability(Long machineId) Map
    +simulateKioskPayment(...) ResponseEntity
    +getKioskPayments(...) ResponseEntity
}
class PaymentService {
    -PaymentRepository paymentRepository
    -OrderRepository orderRepository
    -PaymentMapper paymentMapper
    -CurrentUserService currentUserService
    -ApplicationEventPublisher eventPublisher
    +createPayment(Long orderId) PaymentView
    +simulateKioskPayment(Long orderId, Long demoMachineId) PaymentView
    +findPaymentsForKiosk(Long orderId, PaymentStatus status) List~Payment~
    +findPayments(Long orderId, PaymentStatus status) List~Payment~
}
class KioskTokenService {
    -String secret
    +verify(String token, Long orderId) boolean
    +issue(Long orderId) String
}
PaymentController ..> PaymentService
PaymentController ..> KioskTokenService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `PaymentService` | `paymentService` |
| - | `KioskTokenService` | `kioskTokenService` |
| - | `org.springframework.core.env.Environment` | `environment` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `createKioskPayment(Long orderId, String orderToken)` | `ResponseEntity<PaymentResponse>` |
| `kioskDemoCapability(Long machineId)` | `java.util.Map<String, Boolean>` |
| `simulateKioskPayment(Long orderId, String orderToken)` | `ResponseEntity<PaymentResponse>` |
| `getKioskPayments(Long orderId, String orderToken, PaymentStatus status)` | `ResponseEntity<List<PaymentResponse>>` |
| `getPayments(Long orderId, PaymentStatus status)` | `ResponseEntity<List<PaymentResponse>>` |
| `getPayment(Long id)` | `ResponseEntity<PaymentResponse>` |


<a id="class-paymentservice"></a>
#### PaymentService

**Mã nguồn:** [`PaymentService`](../backend/src/main/java/com/scentstation/service/PaymentService.java).

```mermaid
classDiagram
direction TB
class PaymentService {
    -PaymentRepository paymentRepository
    -OrderRepository orderRepository
    -PaymentMapper paymentMapper
    -CurrentUserService currentUserService
    -ApplicationEventPublisher eventPublisher
    +createPayment(Long orderId) PaymentView
    +simulateKioskPayment(...) PaymentView
    +processManagementCallback(PaymentNotice notice) PaymentView
    +processCallback(PaymentNotice notice) PaymentView
}
class PaymentRepository {
    +saveAndFlush(Payment entity) Payment
    +findFirstByOrder_IdAndStatusOrderByCreatedAtDesc(Long orderId, PaymentStatus status) Optional~Payment~
    +findByOrder_IdOrderByCreatedAtDesc(Long orderId) List~Payment~
    +findByPaymentRefForUpdate(String paymentRef) Optional~Payment~
}
<<interface>> PaymentRepository
class OrderRepository {
    +existsById(Long id) boolean
    +findByIdForUpdate(Long id) Optional~Order~
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +search(Long tenantId, Long machineId, String status) List~Order~
}
<<interface>> OrderRepository
class PaymentMapper {
    +toView(Payment payment) PaymentView
    +toResponse(Payment payment) PaymentResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class ApplicationEventPublisher {
    +publishEvent(Object event) void
}
<<interface>> ApplicationEventPublisher
PaymentService ..> PaymentRepository
PaymentService ..> OrderRepository
PaymentService ..> PaymentMapper
PaymentService ..> CurrentUserService
PaymentService ..> ApplicationEventPublisher
class PaymentPort
<<interface>> PaymentPort
PaymentPort <|.. PaymentService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `PaymentRepository` | `paymentRepository` |
| - | `OrderRepository` | `orderRepository` |
| - | `PaymentMapper` | `paymentMapper` |
| - | `CurrentUserService` | `currentUserService` |
| - | `ApplicationEventPublisher` | `eventPublisher` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `createPayment(Long orderId)` | `PaymentView` |
| `simulateKioskPayment(Long orderId, Long demoMachineId)` | `PaymentView` |
| `processManagementCallback(PaymentNotice notice)` | `PaymentView` |
| `processCallback(PaymentNotice notice)` | `PaymentView` |
| `findPayments(Long orderId, PaymentStatus status)` | `List<Payment>` |
| `findPaymentsForKiosk(Long orderId, PaymentStatus status)` | `List<Payment>` |
| `getPayment(Long id)` | `Payment` |


### 3.7 Điều khiển xịt

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Backend và IoT |
| Input | Command UUID, máy, khe, lượng yêu cầu; ACK/RESULT |
| Output | Trạng thái lệnh, execution, biến động tồn |
| Luồng | Ghi command; dispatch MQTT; nhận ACK/RESULT; xử lý kết quả; cập nhật đơn |
| Ngoại lệ | Timeout/mất kết nối: giữ UNCERTAIN khi chưa rõ; không tự phát lệnh mới |
| Quy tắc | Kiểm tra định danh, chống xử lý trùng, không trừ kho hai lần. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    DispenseController --> DispenseService
```

<a id="class-dispensecontroller"></a>
#### DispenseController

**Mã nguồn:** [`DispenseController`](../backend/src/main/java/com/scentstation/controller/DispenseController.java).

```mermaid
classDiagram
direction TB
class DispenseController {
    -DispenseService dispenseService
    +list(...) ResponseEntity
    +get(Long id) ResponseEntity
    +getExecution(Long id) ResponseEntity
}
class DispenseService {
    -ApplicationEventPublisher eventPublisher
    -DispenseCommandRepository commandRepository
    -DispenseExecutionRepository executionRepository
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    +findCommands(Long machineId, DispenseCommandStatus status) List~DispenseCommand~
    +getCommand(Long id) DispenseCommand
    +getAcknowledgedAt(Long id) LocalDateTime
    +getExecution(Long commandId) DispenseExecution
}
DispenseController ..> DispenseService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseService` | `dispenseService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `list(Long machineId, DispenseCommandStatus status)` | `ResponseEntity<List<DispenseCommandResponse>>` |
| `get(Long id)` | `ResponseEntity<DispenseCommandResponse>` |
| `getExecution(Long id)` | `ResponseEntity<DispenseExecutionResponse>` |


<a id="class-dispensedispatchworker"></a>
#### DispenseDispatchWorker

**Mã nguồn:** [`DispenseDispatchWorker`](../backend/src/main/java/com/scentstation/service/DispenseDispatchWorker.java).

```mermaid
classDiagram
direction TB
class DispenseDispatchWorker {
    -DispenseCommandRepository commandRepository
    -DispenseService dispenseService
    -ObjectProvider publisherProvider
    +dispatchPendingCommands() void
    +dispatch(...) void
}
class DispenseCommandRepository {
    +findByStatusIn(Collection~DispenseCommandStatus~ statuses) List~DispenseCommand~
    +findById(Long id) Optional~DispenseCommand~
    +findFirstAckTime(Long machineId, String message) LocalDateTime
    +findByCommandToken(String commandToken) Optional~DispenseCommand~
}
<<interface>> DispenseCommandRepository
class DispenseService {
    -ApplicationEventPublisher eventPublisher
    -DispenseCommandRepository commandRepository
    -DispenseExecutionRepository executionRepository
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    +claimForDispatch(Long id) DispenseCommand
    +markUncertain(DispenseCommand command) void
    +setApplicationEventPublisher(ApplicationEventPublisher publisher) void
    +createCommand(DispenseRequest request) CommandView
}
class ObjectProvider {
    +getIfAvailable() T
}
<<interface>> ObjectProvider
DispenseDispatchWorker ..> DispenseCommandRepository
DispenseDispatchWorker ..> DispenseService
DispenseDispatchWorker ..> ObjectProvider
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseCommandRepository` | `commandRepository` |
| - | `DispenseService` | `dispenseService` |
| - | `ObjectProvider<DispensePublisher>` | `publisherProvider` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `dispatchPendingCommands()` | `void` |
| `dispatch(DispenseCommand command, DispensePublisher publisher)` | `void` |


<a id="class-dispenseeventhandler"></a>
#### DispenseEventHandler

**Mã nguồn:** [`DispenseEventHandler`](../backend/src/main/java/com/scentstation/service/DispenseEventHandler.java).

```mermaid
classDiagram
direction TB
class DispenseEventHandler {
    -DispenseService dispenseService
    +onDeviceAck(DeviceAck ack) void
    +onDeviceResult(DeviceResult result) void
    +handleResult(DispenseNotice notice) DispenseExecution
}
class DispenseService {
    -ApplicationEventPublisher eventPublisher
    -DispenseCommandRepository commandRepository
    -DispenseExecutionRepository executionRepository
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    +acknowledge(String token, Long machineId) void
    +recordNotice(DispenseNotice notice) DispenseExecution
    +setApplicationEventPublisher(ApplicationEventPublisher publisher) void
    +createCommand(DispenseRequest request) CommandView
}
DispenseEventHandler ..> DispenseService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseService` | `dispenseService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `onDeviceAck(DeviceAck ack)` | `void` |
| `onDeviceResult(DeviceResult result)` | `void` |
| `handleResult(DispenseNotice notice)` | `DispenseExecution` |


<a id="class-dispensereconciliationservice"></a>
#### DispenseReconciliationService

**Mã nguồn:** [`DispenseReconciliationService`](../backend/src/main/java/com/scentstation/service/DispenseReconciliationService.java).

```mermaid
classDiagram
direction TB
class DispenseReconciliationService {
    -DispenseCommandRepository commands
    -DispenseExecutionRepository executions
    -MachineRepository machines
    -MachineSlotRepository slots
    -OrderRepository orders
    +reconcile(...) Result
}
class DispenseCommandRepository {
    +saveAndFlush(DispenseCommand entity) DispenseCommand
    +findReconciliationCandidate(Long id) Optional~DispatchCandidate~
    +findByIdForUpdate(Long id) Optional~DispenseCommand~
    +isSlotRecoveryRecorded(Long commandId, Long tenantId) boolean
}
<<interface>> DispenseCommandRepository
class DispenseExecutionRepository {
    +saveAndFlush(DispenseExecution entity) DispenseExecution
    +findByCommand_Id(Long commandId) Optional~DispenseExecution~
}
<<interface>> DispenseExecutionRepository
class MachineRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class MachineSlotRepository {
    +findByIdForUpdate(Long id) Optional~MachineSlot~
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +findById(Long id) Optional~MachineSlot~
    +findStockAlertCandidates() List
}
<<interface>> MachineSlotRepository
class OrderRepository {
    +saveAndFlush(Order entity) Order
    +findByIdForUpdate(Long id) Optional~Order~
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +search(Long tenantId, Long machineId, String status) List~Order~
}
<<interface>> OrderRepository
DispenseReconciliationService ..> DispenseCommandRepository
DispenseReconciliationService ..> DispenseExecutionRepository
DispenseReconciliationService ..> MachineRepository
DispenseReconciliationService ..> MachineSlotRepository
DispenseReconciliationService ..> OrderRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseCommandRepository` | `commands` |
| - | `DispenseExecutionRepository` | `executions` |
| - | `MachineRepository` | `machines` |
| - | `MachineSlotRepository` | `slots` |
| - | `OrderRepository` | `orders` |
| - | `DeviceEventRepository` | `events` |
| - | `InventoryPort` | `inventory` |
| - | `AuditLogService` | `audit` |
| - | `CurrentUserService` | `users` |
| - | `ObjectMapper` | `json` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `reconcile(Long id, DispenseReconciliationRequest request)` | `Result` |

**Record nội bộ:** `record Result(Long commandId, Long executionId, String status, boolean inventoryChanged, boolean slotHasUnreconciledCommands)`


<a id="class-dispenseservice"></a>
#### DispenseService

**Mã nguồn:** [`DispenseService`](../backend/src/main/java/com/scentstation/service/DispenseService.java).

```mermaid
classDiagram
direction TB
class DispenseService {
    -ApplicationEventPublisher eventPublisher
    -DispenseCommandRepository commandRepository
    -DispenseExecutionRepository executionRepository
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    +setApplicationEventPublisher(ApplicationEventPublisher publisher) void
    +createCommand(DispenseRequest request) CommandView
    +findCommands(...) List
    +getCommand(Long id) DispenseCommand
}
class ApplicationEventPublisher {
    +publishEvent(Object event) void
}
<<interface>> ApplicationEventPublisher
class DispenseCommandRepository {
    +saveAndFlush(DispenseCommand entity) DispenseCommand
    +save(DispenseCommand entity) DispenseCommand
    +findByOrder_Id(Long orderId) Optional~DispenseCommand~
    +existsBySlot_IdAndStatusIn(Long slotId, Collection~DispenseCommandStatus~ statuses) boolean
}
<<interface>> DispenseCommandRepository
class DispenseExecutionRepository {
    +save(DispenseExecution entity) DispenseExecution
    +flush() void
    +findByCommand_Id(Long commandId) Optional~DispenseExecution~
}
<<interface>> DispenseExecutionRepository
class OrderRepository {
    +findByIdForUpdate(Long id) Optional~Order~
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +search(Long tenantId, Long machineId, String status) List~Order~
    +findByIdAndTenantId(Long id, Long tenantId) Optional~Order~
}
<<interface>> OrderRepository
class MachineRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
DispenseService ..> ApplicationEventPublisher
DispenseService ..> DispenseCommandRepository
DispenseService ..> DispenseExecutionRepository
DispenseService ..> OrderRepository
DispenseService ..> MachineRepository
class DispensePort
<<interface>> DispensePort
DispensePort <|.. DispenseService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `ApplicationEventPublisher` | `eventPublisher` |
| - | `DispenseCommandRepository` | `commandRepository` |
| - | `DispenseExecutionRepository` | `executionRepository` |
| - | `OrderRepository` | `orderRepository` |
| - | `MachineRepository` | `machineRepository` |
| - | `MachineSlotRepository` | `slotRepository` |
| - | `CurrentUserService` | `currentUserService` |
| - | `InventoryPort` | `inventoryPort` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `setApplicationEventPublisher(ApplicationEventPublisher publisher)` | `void` |
| `createCommand(DispenseRequest request)` | `CommandView` |
| `findCommands(Long machineId, DispenseCommandStatus status)` | `List<DispenseCommand>` |
| `getCommand(Long id)` | `DispenseCommand` |
| `getAcknowledgedAt(Long id)` | `LocalDateTime` |
| `getExecution(Long commandId)` | `DispenseExecution` |
| `claimForDispatch(Long id)` | `DispenseCommand` |
| `acknowledge(String token, Long machineId)` | `void` |
| `recordNotice(DispenseNotice notice)` | `DispenseExecution` |
| `markUncertain(DispenseCommand command)` | `void` |
| `cancelExpiredPending(Long id, LocalDateTime cutoff)` | `void` |
| `markTimedOut(Long id, LocalDateTime cutoff)` | `void` |


<a id="class-dispensetimeoutjob"></a>
#### DispenseTimeoutJob

**Mã nguồn:** [`DispenseTimeoutJob`](../backend/src/main/java/com/scentstation/service/DispenseTimeoutJob.java).

```mermaid
classDiagram
direction TB
class DispenseTimeoutJob {
    -DispenseCommandRepository commandRepository
    -DispenseService dispenseService
    -Duration timeout
    +markTimedOutCommands() void
    +cancelExpiredPendingCommands() void
}
class DispenseCommandRepository {
    +findByStatusIn(Collection~DispenseCommandStatus~ statuses) List~DispenseCommand~
    +findById(Long id) Optional~DispenseCommand~
    +findFirstAckTime(Long machineId, String message) LocalDateTime
    +findByCommandToken(String commandToken) Optional~DispenseCommand~
}
<<interface>> DispenseCommandRepository
class DispenseService {
    -ApplicationEventPublisher eventPublisher
    -DispenseCommandRepository commandRepository
    -DispenseExecutionRepository executionRepository
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    +markTimedOut(Long id, LocalDateTime cutoff) void
    +cancelExpiredPending(Long id, LocalDateTime cutoff) void
    +setApplicationEventPublisher(ApplicationEventPublisher publisher) void
    +createCommand(DispenseRequest request) CommandView
}
DispenseTimeoutJob ..> DispenseCommandRepository
DispenseTimeoutJob ..> DispenseService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseCommandRepository` | `commandRepository` |
| - | `DispenseService` | `dispenseService` |
| - | `Duration` | `timeout` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `markTimedOutCommands()` | `void` |
| `cancelExpiredPendingCommands()` | `void` |


#### OrderEventHandler

Xem [đặc tả OrderEventHandler](#class-ordereventhandler) ở module đã mô tả trước đó.


### 3.8 Giám sát và cảnh báo

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Ops, Brand, Tech, Inventory theo quyền |
| Input | Heartbeat, telemetry, bộ lọc cảnh báo |
| Output | Kết nối, cảnh báo và dữ liệu cảm biến |
| Luồng | Nhận MQTT; lưu dữ liệu; đánh giá offline/tồn kho; hiển thị việc cần xử lý |
| Ngoại lệ | Telemetry cũ hoặc sai identity: không dùng làm bằng chứng mới |
| Quy tắc | Tồn kho ghi sổ và cảm biến là hai nguồn cần đối chiếu. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    AlertController --> AlertService
    MonitoringController --> MonitoringService
```

<a id="class-alertcontroller"></a>
#### AlertController

**Mã nguồn:** [`AlertController`](../backend/src/main/java/com/scentstation/controller/AlertController.java).

```mermaid
classDiagram
direction TB
class AlertController {
    -AlertService alertService
    -CurrentUserService currentUserService
    +listAlerts(...) ResponseEntity
    +machineOptions(Long tenantId) List
    +acknowledge(Long id) ResponseEntity
    +resolve(...) ResponseEntity
}
class AlertService {
    -AlertRepository alertRepository
    -MonitoringMapper mapper
    -MonitoringLockRepository lockRepository
    -AuditLogService auditLogService
    +searchAlerts(Long, AlertStatus, Long, Long, AlertType, String, String, Pageable) Page~AlertResponse~
    +getAlerts(Long tenantId, AlertStatus status, Long machineId, Pageable pageable) Page~AlertResponse~
    +machineOptions(Long tenantId) List~AlertMachineOption~
    +acknowledge(Long alertId, Long tenantId, Long userId) AlertResponse
}
class CurrentUserService {
    +isPlatformAdmin() boolean
    +getCurrentTenantId() Long
    +getCurrentUserId() Long
    +getCurrentUser() CurrentUserPrincipal
}
AlertController ..> AlertService
AlertController ..> CurrentUserService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `AlertService` | `alertService` |
| - | `CurrentUserService` | `currentUserService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `listAlerts(Long tenantId, AlertStatus status, Long machineId, Long locationId, AlertType type, String severity, String search, Pageable pageable)` | `ResponseEntity<Page<AlertResponse>>` |
| `machineOptions(Long tenantId)` | `List<AlertMachineOption>` |
| `acknowledge(Long id)` | `ResponseEntity<AlertResponse>` |
| `resolve(Long id, Authentication authentication)` | `ResponseEntity<AlertResponse>` |
| `dismiss(Long id, Authentication authentication)` | `ResponseEntity<AlertResponse>` |


<a id="class-monitoringcontroller"></a>
#### MonitoringController

**Mã nguồn:** [`MonitoringController`](../backend/src/main/java/com/scentstation/controller/MonitoringController.java).

```mermaid
classDiagram
direction TB
class MonitoringController {
    -MonitoringService monitoringService
    -CurrentUserService currentUserService
    +getOverview(Long tenantId) ResponseEntity
    +getMachineMonitoring(...) ResponseEntity
    +getSensorReadings(...) ResponseEntity
    +getDeviceEvents(...) ResponseEntity
}
class MonitoringService {
    -MonitoringLockRepository lockRepository
    -MachineSlotRepository machineSlotRepository
    -SensorReadingRepository sensorReadingRepository
    -DeviceEventRepository deviceEventRepository
    -AlertRepository alertRepository
    +getOverview(Long tenantId) MonitoringOverviewResponse
    +getMachineMonitoring(Long machineId, Long tenantId) MachineMonitoringResponse
    +getSensorReadings(Long machineId, Long tenantId, Pageable pageable) Page~SensorReadingResponse~
    +getDeviceEvents(Long machineId, Long tenantId, Pageable pageable) Page~DeviceEventResponse~
}
class CurrentUserService {
    +isPlatformAdmin() boolean
    +getCurrentTenantId() Long
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
}
MonitoringController ..> MonitoringService
MonitoringController ..> CurrentUserService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MonitoringService` | `monitoringService` |
| - | `CurrentUserService` | `currentUserService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getOverview(Long tenantId)` | `ResponseEntity<MonitoringOverviewResponse>` |
| `getMachineMonitoring(Long machineId, Long tenantId)` | `ResponseEntity<MachineMonitoringResponse>` |
| `getSensorReadings(Long machineId, Long tenantId, Pageable pageable)` | `ResponseEntity<Page<SensorReadingResponse>>` |
| `getDeviceEvents(Long machineId, Long tenantId, Pageable pageable)` | `ResponseEntity<Page<DeviceEventResponse>>` |


<a id="class-alertaccesspolicy"></a>
#### AlertAccessPolicy

**Mã nguồn:** [`AlertAccessPolicy`](../backend/src/main/java/com/scentstation/service/AlertAccessPolicy.java).

```mermaid
classDiagram
direction TB
class AlertAccessPolicy {
    +canResolve(...) boolean
    +canDismiss(...) boolean
}
```

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `canResolve(Set<String> roles, AlertType type)` | `boolean` |
| `canDismiss(Set<String> roles)` | `boolean` |


<a id="class-alertservice"></a>
#### AlertService

**Mã nguồn:** [`AlertService`](../backend/src/main/java/com/scentstation/service/AlertService.java).

```mermaid
classDiagram
direction TB
class AlertService {
    -AlertRepository alertRepository
    -MonitoringMapper mapper
    -MonitoringLockRepository lockRepository
    -AuditLogService auditLogService
    +createIfAbsent(...) Alert
    +createIfAbsent(...) Alert
    +resolveByType(...) void
    +resolveBySlotAndType(...) void
}
class AlertRepository {
    +save(Alert entity) Alert
    +findActiveAlertsForUpdate(Long, Long, AlertType, Collection~AlertStatus~) List~Alert~
    +findByMachineIdAndTypeAndStatusIn(Long machineId, AlertType type, Collection~AlertStatus~ statuses) List~Alert~
    +findByTenantIdAndMachineIdAndStatusOrderByCreatedAtDesc(Long tenantId, Long machineId, AlertStatus status, Pageable pageable) Page~Alert~
}
<<interface>> AlertRepository
class MonitoringMapper {
    +toAlertResponse(Alert alert) AlertResponse
    +toSensorReadingResponse(SensorReading reading) SensorReadingResponse
    +toDeviceEventResponse(DeviceEvent event) DeviceEventResponse
}
class MonitoringLockRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +findOnlineMachineIdsTimedOut(LocalDateTime cutoff) List~Long~
    +findByTenantId(Long tenantId) List~Machine~
    +findByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MonitoringLockRepository
class AuditLogService {
    -AuditLogRepository auditLogRepository
    -CurrentUserService currentUserService
    -ObjectMapper objectMapper
    +record(AuditAction, String, Long, Long, Long, Map, Map) AuditLog
    +hasRefillLock(Long tenantId, Long slotId) boolean
    +recordUserCreated(User createdUser) AuditLog
    +recordUserStatusChanged(User targetUser, String oldStatus, String newStatus) AuditLog
}
AlertService ..> AlertRepository
AlertService ..> MonitoringMapper
AlertService ..> MonitoringLockRepository
AlertService ..> AuditLogService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `AlertRepository` | `alertRepository` |
| - | `MonitoringMapper` | `mapper` |
| - | `MonitoringLockRepository` | `lockRepository` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `createIfAbsent(Machine machine, MachineSlot slot, AlertType type, String message)` | `Alert` |
| `createIfAbsent(Machine machine, MachineSlot slot, AlertType type, String message, DeviceEvent deviceEvent, String severity)` | `Alert` |
| `resolveByType(Machine machine, AlertType type)` | `void` |
| `resolveBySlotAndType(Machine machine, MachineSlot slot, AlertType type)` | `void` |
| `getAlerts(Long tenantId, AlertStatus status, Long machineId, Pageable pageable)` | `Page<AlertResponse>` |
| `searchAlerts(Long tenantId, AlertStatus status, Long machineId, Long locationId, AlertType type, String severity, String search, Pageable pageable)` | `Page<AlertResponse>` |
| `machineOptions(Long tenantId)` | `List<com.scentstation.dto.response.AlertMachineOption>` |
| `acknowledge(Long alertId, Long tenantId, Long userId)` | `AlertResponse` |
| `resolve(Long alertId, Long tenantId, Long userId, Set<String> roles)` | `AlertResponse` |
| `dismiss(Long alertId, Long tenantId, Long userId, Set<String> roles)` | `AlertResponse` |


<a id="class-monitoringservice"></a>
#### MonitoringService

**Mã nguồn:** [`MonitoringService`](../backend/src/main/java/com/scentstation/service/MonitoringService.java).

```mermaid
classDiagram
direction TB
class MonitoringService {
    -MonitoringLockRepository lockRepository
    -MachineSlotRepository machineSlotRepository
    -SensorReadingRepository sensorReadingRepository
    -DeviceEventRepository deviceEventRepository
    -AlertRepository alertRepository
    +processHeartbeat(Heartbeat hb) void
    +processTelemetry(Telemetry telemetry) void
    +processDeviceFault(DeviceFault fault) void
    +processDeviceAck(DeviceAck ack) void
}
class MonitoringLockRepository {
    +save(Machine entity) Machine
    +findById(Long id) Optional~Machine~
    +findByIdForUpdate(Long id) Optional~Machine~
    +findByTenantId(Long tenantId) List~Machine~
}
<<interface>> MonitoringLockRepository
class MachineSlotRepository {
    +findById(Long id) Optional~MachineSlot~
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +findByIdForUpdate(Long id) Optional~MachineSlot~
    +findStockAlertCandidates() List
}
<<interface>> MachineSlotRepository
class SensorReadingRepository {
    +save(SensorReading entity) SensorReading
    +findByTenantIdAndMachineIdOrderByRecordedAtDesc(Long tenantId, Long machineId, Pageable pageable) Page~SensorReading~
    +findLatestVolume(Long machineId, Long slotId, Pageable pageable) List~SensorReading~
}
<<interface>> SensorReadingRepository
class DeviceEventRepository {
    +save(DeviceEvent entity) DeviceEvent
    +findByTenantIdAndMachineIdOrderByOccurredAtDesc(Long tenantId, Long machineId, Pageable pageable) Page~DeviceEvent~
    +findReconciliationEvidence(Long, String, String, Pageable) Page~DeviceEvent~
}
<<interface>> DeviceEventRepository
class AlertRepository {
    +countByTenantIdAndStatusIn(Long tenantId, Collection~AlertStatus~ statuses) long
    +findByTenantIdAndMachineIdOrderByCreatedAtDesc(Long tenantId, Long machineId, Pageable pageable) Page~Alert~
    +findMaintenanceAlert(Long id, Long tenantId) Optional~MaintenanceAlertView~
    +findActiveAlertsForUpdate(Long, Long, AlertType, Collection~AlertStatus~) List~Alert~
}
<<interface>> AlertRepository
MonitoringService ..> MonitoringLockRepository
MonitoringService ..> MachineSlotRepository
MonitoringService ..> SensorReadingRepository
MonitoringService ..> DeviceEventRepository
MonitoringService ..> AlertRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MonitoringLockRepository` | `lockRepository` |
| - | `MachineSlotRepository` | `machineSlotRepository` |
| - | `SensorReadingRepository` | `sensorReadingRepository` |
| - | `DeviceEventRepository` | `deviceEventRepository` |
| - | `AlertRepository` | `alertRepository` |
| - | `AlertService` | `alertService` |
| - | `MonitoringMapper` | `mapper` |
| - | `int` | `inventoryMismatchToleranceMl` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `processHeartbeat(Heartbeat hb)` | `void` |
| `processTelemetry(Telemetry telemetry)` | `void` |
| `processDeviceFault(DeviceFault fault)` | `void` |
| `processDeviceAck(DeviceAck ack)` | `void` |
| `processDeviceResult(DeviceResult result)` | `void` |
| `getOverview(Long tenantId)` | `MonitoringOverviewResponse` |
| `getMachineMonitoring(Long machineId, Long tenantId)` | `MachineMonitoringResponse` |
| `getSensorReadings(Long machineId, Long tenantId, Pageable pageable)` | `Page<SensorReadingResponse>` |
| `getDeviceEvents(Long machineId, Long tenantId, Pageable pageable)` | `Page<DeviceEventResponse>` |


<a id="class-stockalertservice"></a>
#### StockAlertService

**Mã nguồn:** [`StockAlertService`](../backend/src/main/java/com/scentstation/service/StockAlertService.java).

```mermaid
classDiagram
direction TB
class StockAlertService {
    -MonitoringLockRepository monitoringLockRepository
    -InventoryLockRepository inventoryLockRepository
    -AlertService alertService
    +reconcileSlot(...) void
}
class MonitoringLockRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +findOnlineMachineIdsTimedOut(LocalDateTime cutoff) List~Long~
    +findByTenantId(Long tenantId) List~Machine~
    +findByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MonitoringLockRepository
class InventoryLockRepository {
    +lockById(Long slotId) Optional~MachineSlot~
    +findDetailedById(Long slotId) Optional~MachineSlot~
    +findInventory(Long tenantId, Long machineId) List~MachineSlot~
    +countUnreconciledCommands(Long slotId) long
}
<<interface>> InventoryLockRepository
class AlertService {
    -AlertRepository alertRepository
    -MonitoringMapper mapper
    -MonitoringLockRepository lockRepository
    -AuditLogService auditLogService
    +resolveBySlotAndType(Machine machine, MachineSlot slot, AlertType type) void
    +createIfAbsent(Machine machine, MachineSlot slot, AlertType type, String message) Alert
    +createIfAbsent(Machine, MachineSlot, AlertType, String, DeviceEvent, String) Alert
    +resolveByType(Machine machine, AlertType type) void
}
StockAlertService ..> MonitoringLockRepository
StockAlertService ..> InventoryLockRepository
StockAlertService ..> AlertService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MonitoringLockRepository` | `monitoringLockRepository` |
| - | `InventoryLockRepository` | `inventoryLockRepository` |
| - | `AlertService` | `alertService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `reconcileSlot(Long machineId, Long slotId)` | `void` |


### 3.9 Đối soát

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Quản lý có quyền |
| Input | Order/command ID, bằng chứng và lý do |
| Output | Quyết định đối soát và audit |
| Luồng | Mở sự cố; tra dữ liệu; kiểm tra bằng chứng; xử lý theo trạng thái |
| Ngoại lệ | Thiếu bằng chứng: giữ REVIEW/UNCERTAIN; không khẳng định thất bại vì timeout |
| Quy tắc | Không xịt lại để xử lý sự cố cũ. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    ReconciliationController --> ReconciliationQueryService
    ReconciliationController --> OrderReconciliationService
    ReconciliationController --> DispenseReconciliationService
```

<a id="class-reconciliationcontroller"></a>
#### ReconciliationController

**Mã nguồn:** [`ReconciliationController`](../backend/src/main/java/com/scentstation/controller/ReconciliationController.java).

```mermaid
classDiagram
direction TB
class ReconciliationController {
    -ReconciliationQueryService queries
    -OrderReconciliationService orders
    -DispenseReconciliationService dispense
    -AuditLogService audit
    +order(Long id) ApiResponse
    +reconcileOrder(...) ApiResponse
    +command(Long id) ApiResponse
    +reconcileCommand(...) ApiResponse
}
class ReconciliationQueryService {
    -OrderService orders
    -DispenseService dispense
    -DispenseCommandRepository commands
    -DispenseExecutionRepository executions
    -PaymentRepository payments
    +order(Long id) OrderContext
    +command(Long id) CommandContext
}
class OrderReconciliationService {
    -OrderRepository orders
    -MachineRepository machines
    -MachineSlotRepository slots
    -DispenseCommandRepository commands
    -DispenseExecutionRepository executions
    +reconcile(Long orderId, OrderReconciliationRequest request) Result
}
class DispenseReconciliationService {
    -DispenseCommandRepository commands
    -DispenseExecutionRepository executions
    -MachineRepository machines
    -MachineSlotRepository slots
    -OrderRepository orders
    +reconcile(Long id, DispenseReconciliationRequest request) Result
}
class AuditLogService {
    -AuditLogRepository auditLogRepository
    -CurrentUserService currentUserService
    -ObjectMapper objectMapper
    +getReconciliationHistory(String type, Long entityId, Integer page, Integer size) Page~AuditLogResponse~
    +hasRefillLock(Long tenantId, Long slotId) boolean
    +recordUserCreated(User createdUser) AuditLog
    +recordUserStatusChanged(User targetUser, String oldStatus, String newStatus) AuditLog
}
ReconciliationController ..> ReconciliationQueryService
ReconciliationController ..> OrderReconciliationService
ReconciliationController ..> DispenseReconciliationService
ReconciliationController ..> AuditLogService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `ReconciliationQueryService` | `queries` |
| - | `OrderReconciliationService` | `orders` |
| - | `DispenseReconciliationService` | `dispense` |
| - | `AuditLogService` | `audit` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `order(Long id)` | `ApiResponse<ReconciliationQueryService.OrderContext>` |
| `reconcileOrder(Long id, OrderReconciliationRequest request)` | `ApiResponse<OrderReconciliationService.Result>` |
| `command(Long id)` | `ApiResponse<ReconciliationQueryService.CommandContext>` |
| `reconcileCommand(Long id, DispenseReconciliationRequest request)` | `ApiResponse<DispenseReconciliationService.Result>` |
| `history(String type, Long entityId, Integer page, Integer size)` | `ApiResponse<Page<AuditLogResponse>>` |
| `invalidBody(HttpMessageNotReadableException ex)` | `ResponseEntity<ApiResponse<Void>>` |


#### DispenseReconciliationService

Xem [đặc tả DispenseReconciliationService](#class-dispensereconciliationservice) ở module đã mô tả trước đó.


#### OrderIncidentClassifier

Xem [đặc tả OrderIncidentClassifier](#class-orderincidentclassifier) ở module đã mô tả trước đó.


#### OrderReconciliationService

Xem [đặc tả OrderReconciliationService](#class-orderreconciliationservice) ở module đã mô tả trước đó.


<a id="class-reconciliationqueryservice"></a>
#### ReconciliationQueryService

**Mã nguồn:** [`ReconciliationQueryService`](../backend/src/main/java/com/scentstation/service/ReconciliationQueryService.java).

```mermaid
classDiagram
direction TB
class ReconciliationQueryService {
    -OrderService orders
    -DispenseService dispense
    -DispenseCommandRepository commands
    -DispenseExecutionRepository executions
    -PaymentRepository payments
    +order(Long id) OrderContext
    +command(Long id) CommandContext
}
class OrderService {
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    -MachineSlotRepository machineSlotRepository
    -OrderMapper orderMapper
    -KioskTokenService kioskTokenService
    +getOrder(Long orderId) OrderResponse
    +findOrderById(Long orderId) Optional~OrderSnapshot~
    +getOrderById(Long orderId) OrderSnapshot
    +existsById(Long orderId) boolean
}
class DispenseService {
    -ApplicationEventPublisher eventPublisher
    -DispenseCommandRepository commandRepository
    -DispenseExecutionRepository executionRepository
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    +getCommand(Long id) DispenseCommand
    +setApplicationEventPublisher(ApplicationEventPublisher publisher) void
    +createCommand(DispenseRequest request) CommandView
    +findCommands(Long machineId, DispenseCommandStatus status) List~DispenseCommand~
}
class DispenseCommandRepository {
    +findByOrder_Id(Long orderId) Optional~DispenseCommand~
    +findById(Long id) Optional~DispenseCommand~
    +findFirstAckTime(Long machineId, String message) LocalDateTime
    +findByCommandToken(String commandToken) Optional~DispenseCommand~
}
<<interface>> DispenseCommandRepository
class DispenseExecutionRepository {
    +findByCommand_Id(Long commandId) Optional~DispenseExecution~
}
<<interface>> DispenseExecutionRepository
class PaymentRepository {
    +findByOrder_IdOrderByCreatedAtDesc(Long orderId) List~Payment~
    +findById(Long id) Optional~Payment~
    +findByPaymentRef(String paymentRef) Optional~Payment~
    +findByPaymentRefForUpdate(String paymentRef) Optional~Payment~
}
<<interface>> PaymentRepository
ReconciliationQueryService ..> OrderService
ReconciliationQueryService ..> DispenseService
ReconciliationQueryService ..> DispenseCommandRepository
ReconciliationQueryService ..> DispenseExecutionRepository
ReconciliationQueryService ..> PaymentRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `OrderService` | `orders` |
| - | `DispenseService` | `dispense` |
| - | `DispenseCommandRepository` | `commands` |
| - | `DispenseExecutionRepository` | `executions` |
| - | `PaymentRepository` | `payments` |
| - | `DeviceEventRepository` | `events` |
| - | `CurrentUserService` | `users` |
| - | `ObjectMapper` | `json` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `order(Long id)` | `OrderContext` |
| `command(Long id)` | `CommandContext` |

**Record nội bộ:** `record OrderContext(OrderResponse order, CommandContext dispense, List<PaymentEvidence> payments, OrderIncidentClassifier.Incident incident)`

**Record nội bộ:** `record CommandContext(DispenseCommandResponse command, DispenseExecutionResponse execution, List<DeviceEvidence> deviceEvidence, boolean moreDeviceEvidence)`

**Record nội bộ:** `record DeviceEvidence(Long id, String outcome, BigDecimal actualVolumeMl, LocalDateTime occurredAt)`

**Record nội bộ:** `record PaymentEvidence(Long id, String status, BigDecimal amount, String currency, String provider, LocalDateTime paidAt)`


### 3.10 Xác minh kỹ thuật

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Brand/Ops yêu cầu; Tech được giao; quản lý quyết định |
| Input | Command ID, phiếu, outcome, lượng thực tế, mô tả bằng chứng |
| Output | Biên bản và quyết định |
| Luồng | Yêu cầu; phân công; tra UUID; gửi biên bản; duyệt hoặc từ chối |
| Ngoại lệ | Không có local record: ghi UNKNOWN nếu chưa đủ bằng chứng; không dùng Last Result cũ |
| Quy tắc | Tech không tự hoàn tiền; quyết định phải có audit. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    TechnicalVerificationController --> TechnicalVerificationService
    TechnicalVerificationController --> TechnicalVerificationApprovalService
    TechnicalVerificationController --> TechnicalVerificationQueryService
    VerificationRequestController --> VerificationRequestService
```

<a id="class-technicalverificationcontroller"></a>
#### TechnicalVerificationController

**Mã nguồn:** [`TechnicalVerificationController`](../backend/src/main/java/com/scentstation/controller/TechnicalVerificationController.java).

```mermaid
classDiagram
direction TB
class TechnicalVerificationController {
    -TechnicalVerificationService submissions
    -TechnicalVerificationApprovalService approvals
    -TechnicalVerificationQueryService queries
    +list(...) ApiResponse
    +submit(...) ApiResponse
    +decide(...) ApiResponse
    +invalidBody(HttpMessageNotReadableException ex) ResponseEntity
}
class TechnicalVerificationService {
    -DispenseCommandRepository commands
    -MachineRepository machines
    -MachineSlotRepository slots
    -OrderRepository orders
    -MaintenanceLogRepository logs
    +submit(Long commandId, TechnicalVerificationRequest request) AuditLog
}
class TechnicalVerificationApprovalService {
    -DispenseCommandRepository commands
    -MachineRepository machines
    -MachineSlotRepository slots
    -OrderRepository orders
    -AuditLogRepository records
    +decide(Long, Long, TechnicalVerificationDecisionRequest) Result
}
class TechnicalVerificationQueryService {
    -DispenseService dispense
    -AuditLogRepository records
    -MaintenanceLogRepository logs
    -MaintenanceTicketRepository tickets
    -CurrentUserService users
    +list(Long commandId, int page, int size) Page~ReportView~
    +submitted(AuditLog report) SubmittedView
}
TechnicalVerificationController ..> TechnicalVerificationService
TechnicalVerificationController ..> TechnicalVerificationApprovalService
TechnicalVerificationController ..> TechnicalVerificationQueryService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `TechnicalVerificationService` | `submissions` |
| - | `TechnicalVerificationApprovalService` | `approvals` |
| - | `TechnicalVerificationQueryService` | `queries` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `list(Long id, int page, int size)` | `ApiResponse<Page<TechnicalVerificationQueryService.ReportView>>` |
| `submit(Long id, TechnicalVerificationRequest request)` | `ApiResponse<TechnicalVerificationQueryService.SubmittedView>` |
| `decide(Long id, Long verificationId, TechnicalVerificationDecisionRequest request)` | `ApiResponse<TechnicalVerificationApprovalService.Result>` |
| `invalidBody(HttpMessageNotReadableException ex)` | `ResponseEntity<ApiResponse<Void>>` |


<a id="class-verificationrequestcontroller"></a>
#### VerificationRequestController

**Mã nguồn:** [`VerificationRequestController`](../backend/src/main/java/com/scentstation/controller/VerificationRequestController.java).

```mermaid
classDiagram
direction TB
class VerificationRequestController {
    -VerificationRequestService service
    +request(Long id) ApiResponse
}
class VerificationRequestService {
    -CurrentUserService current
    -DispenseCommandRepository commands
    -MachineRepository machines
    -MaintenanceTicketService maintenance
    +request(Long id) MaintenanceTicketResponse
}
VerificationRequestController ..> VerificationRequestService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `VerificationRequestService` | `service` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `request(Long id)` | `ApiResponse<MaintenanceTicketResponse>` |


<a id="class-technicalverificationapprovalservice"></a>
#### TechnicalVerificationApprovalService

**Mã nguồn:** [`TechnicalVerificationApprovalService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationApprovalService.java).

```mermaid
classDiagram
direction TB
class TechnicalVerificationApprovalService {
    -DispenseCommandRepository commands
    -MachineRepository machines
    -MachineSlotRepository slots
    -OrderRepository orders
    -AuditLogRepository records
    +decide(...) Result
}
class DispenseCommandRepository {
    +findReconciliationCandidate(Long id) Optional~DispatchCandidate~
    +findByIdForUpdate(Long id) Optional~DispenseCommand~
    +isSlotRecoveryRecorded(Long commandId, Long tenantId) boolean
    +findById(Long id) Optional~DispenseCommand~
}
<<interface>> DispenseCommandRepository
class MachineRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class MachineSlotRepository {
    +findByIdForUpdate(Long id) Optional~MachineSlot~
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +findById(Long id) Optional~MachineSlot~
    +findStockAlertCandidates() List
}
<<interface>> MachineSlotRepository
class OrderRepository {
    +saveAndFlush(Order entity) Order
    +findByIdForUpdate(Long id) Optional~Order~
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +search(Long tenantId, Long machineId, String status) List~Order~
}
<<interface>> OrderRepository
class AuditLogRepository {
    +findById(Long id) Optional~AuditLog~
    +existsByTenantIdAndEntityTypeAndEntityIdAndActionIn(Long, String, Long, Collection~String~) boolean
    +countTechnicalReportsForLog(Long tenantId, Long commandId, Long logId) long
    +findByTenantIdAndEntityTypeAndEntityIdAndActionInOrderByIdDesc(Long, String, Long, Collection~String~) List~AuditLog~
}
<<interface>> AuditLogRepository
TechnicalVerificationApprovalService ..> DispenseCommandRepository
TechnicalVerificationApprovalService ..> MachineRepository
TechnicalVerificationApprovalService ..> MachineSlotRepository
TechnicalVerificationApprovalService ..> OrderRepository
TechnicalVerificationApprovalService ..> AuditLogRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseCommandRepository` | `commands` |
| - | `MachineRepository` | `machines` |
| - | `MachineSlotRepository` | `slots` |
| - | `OrderRepository` | `orders` |
| - | `AuditLogRepository` | `records` |
| - | `MaintenanceLogRepository` | `logs` |
| - | `MaintenanceTicketRepository` | `tickets` |
| - | `DeviceEventRepository` | `events` |
| - | `DispenseReconciliationService` | `dispense` |
| - | `AuditLogService` | `audit` |
| - | `CurrentUserService` | `users` |
| - | `PaymentRepository` | `payments` |
| - | `DispenseExecutionRepository` | `executions` |
| - | `ObjectMapper` | `json` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `decide(Long commandId, Long reportId, TechnicalVerificationDecisionRequest request)` | `Result` |

**Record nội bộ:** `record Result(Long reportId, Long decisionAuditId, String decision, String commandStatus, Long executionId, boolean inventoryChanged)`


<a id="class-technicalverificationqueryservice"></a>
#### TechnicalVerificationQueryService

**Mã nguồn:** [`TechnicalVerificationQueryService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationQueryService.java).

```mermaid
classDiagram
direction TB
class TechnicalVerificationQueryService {
    -DispenseService dispense
    -AuditLogRepository records
    -MaintenanceLogRepository logs
    -MaintenanceTicketRepository tickets
    -CurrentUserService users
    +list(...) Page
    +submitted(AuditLog report) SubmittedView
}
class DispenseService {
    -ApplicationEventPublisher eventPublisher
    -DispenseCommandRepository commandRepository
    -DispenseExecutionRepository executionRepository
    -OrderRepository orderRepository
    -MachineRepository machineRepository
    +getCommand(Long id) DispenseCommand
    +setApplicationEventPublisher(ApplicationEventPublisher publisher) void
    +createCommand(DispenseRequest request) CommandView
    +findCommands(Long machineId, DispenseCommandStatus status) List~DispenseCommand~
}
class AuditLogRepository {
    +search(Long, Long, String, String, Long, LocalDateTime, LocalDateTime, Pageable) Page~AuditLog~
    +findByTenantIdAndEntityTypeAndEntityIdAndActionInOrderByIdDesc(Long, String, Long, Collection~String~) List~AuditLog~
    +existsByTenantIdAndEntityTypeAndEntityIdAndActionIn(Long, String, Long, Collection~String~) boolean
    +countTechnicalReportsForLog(Long tenantId, Long commandId, Long logId) long
}
<<interface>> AuditLogRepository
class MaintenanceLogRepository {
    +findById(Long id) Optional~MaintenanceLog~
    +findScopedHistory(Long ticketId, Long tenantId, Long actor, Pageable pageable) Page~MaintenanceLog~
    +findFirstByTicketIdAndActionOrderByCreatedAtDescIdDesc(Long ticketId, String action) Optional~MaintenanceLog~
}
<<interface>> MaintenanceLogRepository
class MaintenanceTicketRepository {
    +findByIdAndTenantIdAndAssignedToUserId(Long id, Long tenantId, Long assignedToUserId) Optional~MaintenanceTicket~
    +findFirstByTenantIdAndMachineIdAndTitleAndStatusNotOrderByIdDesc(Long, Long, String, MaintenanceTicketStatus) Optional~MaintenanceTicket~
    +findByIdAndTenantId(Long id, Long tenantId) Optional~MaintenanceTicket~
    +lockForManager(Long id, Long tenantId) Optional~MaintenanceTicket~
}
<<interface>> MaintenanceTicketRepository
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
TechnicalVerificationQueryService ..> DispenseService
TechnicalVerificationQueryService ..> AuditLogRepository
TechnicalVerificationQueryService ..> MaintenanceLogRepository
TechnicalVerificationQueryService ..> MaintenanceTicketRepository
TechnicalVerificationQueryService ..> CurrentUserService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseService` | `dispense` |
| - | `AuditLogRepository` | `records` |
| - | `MaintenanceLogRepository` | `logs` |
| - | `MaintenanceTicketRepository` | `tickets` |
| - | `CurrentUserService` | `users` |
| - | `UserRepository` | `userRepository` |
| - | `ObjectMapper` | `json` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `list(Long commandId, int page, int size)` | `Page<ReportView>` |
| `submitted(AuditLog report)` | `SubmittedView` |

**Record nội bộ:** `record SubmittedView(Long reportId, Long commandId, String status, LocalDateTime createdAt)`

**Record nội bộ:** `record ReportView(Long reportId, Long commandId, Long technicianId, Long maintenanceLogId, Long maintenanceTicketId, String evidenceDescription, String outcome, BigDecimal actualVolumeMl, String status, LocalDateTime createdAt, Long reviewerId, LocalDateTime decidedAt, String rejectionReason, String technicianName, String reviewerName, String maintenanceTicketTitle)`


<a id="class-technicalverificationservice"></a>
#### TechnicalVerificationService

**Mã nguồn:** [`TechnicalVerificationService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationService.java).

```mermaid
classDiagram
direction TB
class TechnicalVerificationService {
    -DispenseCommandRepository commands
    -MachineRepository machines
    -MachineSlotRepository slots
    -OrderRepository orders
    -MaintenanceLogRepository logs
    +submit(...) AuditLog
}
class DispenseCommandRepository {
    +findReconciliationCandidate(Long id) Optional~DispatchCandidate~
    +findByIdForUpdate(Long id) Optional~DispenseCommand~
    +findById(Long id) Optional~DispenseCommand~
    +findFirstAckTime(Long machineId, String message) LocalDateTime
}
<<interface>> DispenseCommandRepository
class MachineRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class MachineSlotRepository {
    +findByIdForUpdate(Long id) Optional~MachineSlot~
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +findById(Long id) Optional~MachineSlot~
    +findStockAlertCandidates() List
}
<<interface>> MachineSlotRepository
class OrderRepository {
    +findByIdForUpdate(Long id) Optional~Order~
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +search(Long tenantId, Long machineId, String status) List~Order~
    +findByIdAndTenantId(Long id, Long tenantId) Optional~Order~
}
<<interface>> OrderRepository
class MaintenanceLogRepository {
    +findById(Long id) Optional~MaintenanceLog~
    +findScopedHistory(Long ticketId, Long tenantId, Long actor, Pageable pageable) Page~MaintenanceLog~
    +findFirstByTicketIdAndActionOrderByCreatedAtDescIdDesc(Long ticketId, String action) Optional~MaintenanceLog~
}
<<interface>> MaintenanceLogRepository
TechnicalVerificationService ..> DispenseCommandRepository
TechnicalVerificationService ..> MachineRepository
TechnicalVerificationService ..> MachineSlotRepository
TechnicalVerificationService ..> OrderRepository
TechnicalVerificationService ..> MaintenanceLogRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseCommandRepository` | `commands` |
| - | `MachineRepository` | `machines` |
| - | `MachineSlotRepository` | `slots` |
| - | `OrderRepository` | `orders` |
| - | `MaintenanceLogRepository` | `logs` |
| - | `MaintenanceTicketRepository` | `tickets` |
| - | `AuditLogService` | `audit` |
| - | `CurrentUserService` | `users` |
| - | `ObjectMapper` | `json` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `submit(Long commandId, TechnicalVerificationRequest request)` | `AuditLog` |


<a id="class-verificationrequestservice"></a>
#### VerificationRequestService

**Mã nguồn:** [`VerificationRequestService`](../backend/src/main/java/com/scentstation/service/VerificationRequestService.java).

```mermaid
classDiagram
direction TB
class VerificationRequestService {
    -CurrentUserService current
    -DispenseCommandRepository commands
    -MachineRepository machines
    -MaintenanceTicketService maintenance
    +request(Long id) MaintenanceTicketResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class DispenseCommandRepository {
    +findReconciliationCandidate(Long id) Optional~DispatchCandidate~
    +findByIdForUpdate(Long id) Optional~DispenseCommand~
    +findById(Long id) Optional~DispenseCommand~
    +findFirstAckTime(Long machineId, String message) LocalDateTime
}
<<interface>> DispenseCommandRepository
class MachineRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class MaintenanceTicketService {
    -MaintenanceTicketRepository tickets
    -MaintenanceLogRepository logs
    -MachineRepository machines
    -AlertRepository alerts
    -UserRepository users
    +create(CreateMaintenanceTicketRequest req) MaintenanceTicketResponse
    +list(...) Page~MaintenanceTicketResponse~
    +list(...) Page~MaintenanceTicketResponse~
    +technicianOptions() List
}
VerificationRequestService ..> CurrentUserService
VerificationRequestService ..> DispenseCommandRepository
VerificationRequestService ..> MachineRepository
VerificationRequestService ..> MaintenanceTicketService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `CurrentUserService` | `current` |
| - | `DispenseCommandRepository` | `commands` |
| - | `MachineRepository` | `machines` |
| - | `MaintenanceTicketService` | `maintenance` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `request(Long id)` | `MaintenanceTicketResponse` |


### 3.11 Hoàn tiền hỗ trợ

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Ops/Platform với UNKNOWN theo guard |
| Input | Biên bản, payment, quyết định, bằng chứng phục hồi |
| Output | Đơn/payment REFUNDED nếu hợp lệ |
| Luồng | Kiểm tra trạng thái và điều kiện; ghi hoàn mock; giữ kết quả vật lý chưa xác định |
| Ngoại lệ | Không đủ điều kiện: không thay đổi tài chính |
| Quy tắc | Không gọi gateway thật; không tự đổi UNCERTAIN thành FAILED. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    PaymentController --> PaymentService
```

#### PaymentController

Xem [đặc tả PaymentController](#class-paymentcontroller) ở module đã mô tả trước đó.


#### OrderReconciliationService

Xem [đặc tả OrderReconciliationService](#class-orderreconciliationservice) ở module đã mô tả trước đó.


#### PaymentService

Xem [đặc tả PaymentService](#class-paymentservice) ở module đã mô tả trước đó.


#### TechnicalVerificationApprovalService

Xem [đặc tả TechnicalVerificationApprovalService](#class-technicalverificationapprovalservice) ở module đã mô tả trước đó.


### 3.12 Phục hồi khe

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Quản lý có quyền |
| Input | Command, máy, telemetry, ledger |
| Output | Bản ghi phục hồi và giải phóng khóa khi hợp lệ |
| Luồng | Đưa máy bảo trì; kiểm tra an toàn; đối chiếu dung tích; ghi phục hồi |
| Ngoại lệ | Máy offline, thiếu bằng chứng an toàn hoặc tồn lệch: giữ khóa |
| Quy tắc | Không phát lại lệnh cũ; phục hồi không tự hoàn tiền. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    SlotRecoveryController --> SlotRecoveryService
```

<a id="class-slotrecoverycontroller"></a>
#### SlotRecoveryController

**Mã nguồn:** [`SlotRecoveryController`](../backend/src/main/java/com/scentstation/controller/SlotRecoveryController.java).

```mermaid
classDiagram
direction TB
class SlotRecoveryController {
    -SlotRecoveryService service
    +inspect(Long id) ApiResponse
    +recover(...) ApiResponse
}
class SlotRecoveryService {
    -DispenseCommandRepository commands
    -DispenseExecutionRepository executions
    -MachineRepository machines
    -MachineSlotRepository slots
    -OrderRepository orders
    +inspect(Long id) State
    +recover(Long id, Request r) State
}
SlotRecoveryController ..> SlotRecoveryService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `SlotRecoveryService` | `service` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `inspect(Long id)` | `ApiResponse<SlotRecoveryService.State>` |
| `recover(Long id, SlotRecoveryService.Request request)` | `ApiResponse<SlotRecoveryService.State>` |


<a id="class-slotrecoveryservice"></a>
#### SlotRecoveryService

**Mã nguồn:** [`SlotRecoveryService`](../backend/src/main/java/com/scentstation/service/SlotRecoveryService.java).

```mermaid
classDiagram
direction TB
class SlotRecoveryService {
    -DispenseCommandRepository commands
    -DispenseExecutionRepository executions
    -MachineRepository machines
    -MachineSlotRepository slots
    -OrderRepository orders
    +inspect(Long id) State
    +recover(...) State
}
class DispenseCommandRepository {
    +findById(Long id) Optional~DispenseCommand~
    +findReconciliationCandidate(Long id) Optional~DispatchCandidate~
    +findByIdForUpdate(Long id) Optional~DispenseCommand~
    +existsBySlot_IdAndStatusIn(Long slotId, Collection~DispenseCommandStatus~ statuses) boolean
}
<<interface>> DispenseCommandRepository
class DispenseExecutionRepository {
    +findByCommand_Id(Long commandId) Optional~DispenseExecution~
}
<<interface>> DispenseExecutionRepository
class MachineRepository {
    +findByIdForUpdate(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class MachineSlotRepository {
    +findByIdForUpdate(Long id) Optional~MachineSlot~
    +findAllByMachine_IdOrderBySlotNumber(Long machineId) List~MachineSlot~
    +findById(Long id) Optional~MachineSlot~
    +findStockAlertCandidates() List
}
<<interface>> MachineSlotRepository
class OrderRepository {
    +findByIdForUpdate(Long id) Optional~Order~
    +countActiveOrdersBySlotId(Long slotId, LocalDateTime now) long
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +search(Long tenantId, Long machineId, String status) List~Order~
}
<<interface>> OrderRepository
SlotRecoveryService ..> DispenseCommandRepository
SlotRecoveryService ..> DispenseExecutionRepository
SlotRecoveryService ..> MachineRepository
SlotRecoveryService ..> MachineSlotRepository
SlotRecoveryService ..> OrderRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DispenseCommandRepository` | `commands` |
| - | `DispenseExecutionRepository` | `executions` |
| - | `MachineRepository` | `machines` |
| - | `MachineSlotRepository` | `slots` |
| - | `OrderRepository` | `orders` |
| - | `InventoryLockRepository` | `inventory` |
| - | `SensorReadingRepository` | `sensors` |
| - | `DeviceEventRepository` | `events` |
| - | `AuditLogService` | `audit` |
| - | `AuditLogRepository` | `logs` |
| - | `CurrentUserService` | `users` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `inspect(Long id)` | `State` |
| `recover(Long id, Request r)` | `State` |

**Record nội bộ:** `record Request(Long readingId, BigDecimal expectedVolumeMl, Boolean deviceChecked, Boolean oldCommandCannotExecute, String note)`

**Record nội bộ:** `record State(Long commandId, Long slotId, String commandStatus, String operationalStatus, BigDecimal backendVolumeMl, Long readingId, BigDecimal measuredVolumeMl, boolean fresh, boolean recovered, boolean slotLocked, Long auditId, String blockedReason)`


### 3.13 Nạp nước hoa có xác minh

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Inventory Staff, Brand, Ops, Platform theo API |
| Input | Slot ID, lượng bổ sung, sản phẩm và dung tích dự kiến, xác nhận thực tế |
| Output | Phiếu refill, tồn kho và trạng thái khe |
| Luồng | Khóa khe còn nước; nạp thực tế; lấy telemetry mới; xác nhận; ghi sổ và mở bán |
| Ngoại lệ | Telemetry cũ/lệch, vượt sức chứa, đơn đang chạy hoặc request timeout: không tự nạp lại |
| Quy tắc | DISABLED + audit marker; khe EMPTY đã chặn bán; hủy khóa chỉ khi chưa nạp và có bằng chứng phù hợp. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    InventoryController --> InventoryService
    RefillController --> RefillService
    VerifiedRefillController --> VerifiedRefillService
```

<a id="class-inventorycontroller"></a>
#### InventoryController

**Mã nguồn:** [`InventoryController`](../backend/src/main/java/com/scentstation/controller/InventoryController.java).

```mermaid
classDiagram
direction TB
class InventoryController {
    -InventoryService inventoryService
    +getInventory(Long machineId) ResponseEntity
    +getSlotInventory(Long slotId) ResponseEntity
    +getTransactions(...) ResponseEntity
}
class InventoryService {
    -InventoryLockRepository inventoryLockRepository
    -InventoryTransactionRepository transactionRepository
    -InventoryMapper inventoryMapper
    -CurrentUserService currentUserService
    -ApplicationEventPublisher eventPublisher
    +getInventory(Long machineId) List~InventoryResponse~
    +getSlotInventory(Long slotId) InventoryResponse
    +getTransactions(Long slotId, Integer limit) List~InventoryTransactionResponse~
    +recordSuccessfulDispense(Long executionId) Optional~InventoryChanged~
}
InventoryController ..> InventoryService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `InventoryService` | `inventoryService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getInventory(Long machineId)` | `ResponseEntity<List<InventoryResponse>>` |
| `getSlotInventory(Long slotId)` | `ResponseEntity<InventoryResponse>` |
| `getTransactions(Long slotId, Integer limit)` | `ResponseEntity<List<InventoryTransactionResponse>>` |


<a id="class-refillcontroller"></a>
#### RefillController

**Mã nguồn:** [`RefillController`](../backend/src/main/java/com/scentstation/controller/RefillController.java).

```mermaid
classDiagram
direction TB
class RefillController {
    -RefillService refillService
    +createRefill(CreateRefillRequest request) ResponseEntity
    +getRefills(...) ResponseEntity
    +getRefill(Long id) ResponseEntity
}
class RefillService {
    -InventoryLockRepository inventoryLockRepository
    -RefillRepository refillRepository
    -InventoryService inventoryService
    -InventoryMapper inventoryMapper
    -CurrentUserService currentUserService
    +createLegacyRefill(CreateRefillRequest request) RefillResponse
    +getRefillsBySlot(Long slotId, Integer limit) List~RefillResponse~
    +getRefill(Long id) RefillResponse
    +createRefill(CreateRefillRequest request) RefillResponse
}
RefillController ..> RefillService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `RefillService` | `refillService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `createRefill(CreateRefillRequest request)` | `ResponseEntity<RefillResponse>` |
| `getRefills(Long slotId, Integer limit)` | `ResponseEntity<List<RefillResponse>>` |
| `getRefill(Long id)` | `ResponseEntity<RefillResponse>` |


<a id="class-verifiedrefillcontroller"></a>
#### VerifiedRefillController

**Mã nguồn:** [`VerifiedRefillController`](../backend/src/main/java/com/scentstation/controller/VerifiedRefillController.java).

```mermaid
classDiagram
direction TB
class VerifiedRefillController {
    -VerifiedRefillService service
    +evidence(Long slotId) Evidence
    +history(...) List
    +lock(Long slotId) ResponseEntity
    +cancel(Long slotId) ResponseEntity
}
class VerifiedRefillService {
    -InventoryLockRepository slots
    -SensorReadingRepository sensors
    -OrderRepository orders
    -CurrentUserService users
    -UserRepository userRepository
    +getEvidence(Long slotId) Evidence
    +history(Long slotId, Integer limit) List~HistoryEntry~
    +lockForRefill(Long slotId) void
    +cancelRefill(Long slotId) void
}
VerifiedRefillController ..> VerifiedRefillService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `VerifiedRefillService` | `service` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `evidence(Long slotId)` | `VerifiedRefillService.Evidence` |
| `history(Long slotId, Integer limit)` | `List<VerifiedRefillService.HistoryEntry>` |
| `lock(Long slotId)` | `ResponseEntity<Void>` |
| `cancel(Long slotId)` | `ResponseEntity<Void>` |
| `record(VerifiedRefillRequest request)` | `ResponseEntity<RefillResponse>` |


<a id="class-inventoryservice"></a>
#### InventoryService

**Mã nguồn:** [`InventoryService`](../backend/src/main/java/com/scentstation/service/InventoryService.java).

```mermaid
classDiagram
direction TB
class InventoryService {
    -InventoryLockRepository inventoryLockRepository
    -InventoryTransactionRepository transactionRepository
    -InventoryMapper inventoryMapper
    -CurrentUserService currentUserService
    -ApplicationEventPublisher eventPublisher
    +getInventory(Long machineId) List
    +getSlotInventory(Long slotId) InventoryResponse
    +getTransactions(...) List
    +recordSuccessfulDispense(Long executionId) Optional
}
class InventoryLockRepository {
    +findInventory(Long tenantId, Long machineId) List~MachineSlot~
    +findExecutionView(Long executionId) Optional~DispenseExecutionView~
    +lockById(Long slotId) Optional~MachineSlot~
    +lockTransactionIdsByExecution(Long executionId) List~Number~
}
<<interface>> InventoryLockRepository
class InventoryTransactionRepository {
    +saveAndFlush(InventoryTransaction entity) InventoryTransaction
    +findBySlot_IdOrderByCreatedAtDescIdDesc(Long slotId, Pageable pageable) List~InventoryTransaction~
}
<<interface>> InventoryTransactionRepository
class InventoryMapper {
    +toInventoryResponse(MachineSlot slot) InventoryResponse
    +toTransactionResponse(InventoryTransaction tx) InventoryTransactionResponse
    +toRefillResponse(Refill refill) RefillResponse
    +toCreatedRefillResponse(Refill refill) RefillResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class ApplicationEventPublisher {
    +publishEvent(Object event) void
}
<<interface>> ApplicationEventPublisher
InventoryService ..> InventoryLockRepository
InventoryService ..> InventoryTransactionRepository
InventoryService ..> InventoryMapper
InventoryService ..> CurrentUserService
InventoryService ..> ApplicationEventPublisher
class InventoryPort
<<interface>> InventoryPort
InventoryPort <|.. InventoryService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `InventoryLockRepository` | `inventoryLockRepository` |
| - | `InventoryTransactionRepository` | `transactionRepository` |
| - | `InventoryMapper` | `inventoryMapper` |
| - | `CurrentUserService` | `currentUserService` |
| - | `ApplicationEventPublisher` | `eventPublisher` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getInventory(Long machineId)` | `List<InventoryResponse>` |
| `getSlotInventory(Long slotId)` | `InventoryResponse` |
| `getTransactions(Long slotId, Integer limit)` | `List<InventoryTransactionResponse>` |
| `recordSuccessfulDispense(Long executionId)` | `Optional<InventoryChanged>` |
| `hasUnreconciledCommands(Long slotId)` | `boolean` |
| `applyChange(MachineSlot slot, BigDecimal volumeChangeMl, ChangeType type, Long performedByUserId, Long orderId, Long executionId, Long refillId, String notes)` | `InventoryChanged` |


<a id="class-refillservice"></a>
#### RefillService

**Mã nguồn:** [`RefillService`](../backend/src/main/java/com/scentstation/service/RefillService.java).

```mermaid
classDiagram
direction TB
class RefillService {
    -InventoryLockRepository inventoryLockRepository
    -RefillRepository refillRepository
    -InventoryService inventoryService
    -InventoryMapper inventoryMapper
    -CurrentUserService currentUserService
    +createLegacyRefill(CreateRefillRequest request) RefillResponse
    +createRefill(CreateRefillRequest request) RefillResponse
    +getRefill(Long id) RefillResponse
    +getRefillsBySlot(...) List
}
class InventoryLockRepository {
    +lockById(Long slotId) Optional~MachineSlot~
    +findDetailedById(Long slotId) Optional~MachineSlot~
    +findInventory(Long tenantId, Long machineId) List~MachineSlot~
    +countUnreconciledCommands(Long slotId) long
}
<<interface>> InventoryLockRepository
class RefillRepository {
    +saveAndFlush(Refill entity) Refill
    +findById(Long id) Optional~Refill~
    +findBySlot_IdOrderByRefilledAtDescIdDesc(Long slotId, Pageable pageable) List~Refill~
}
<<interface>> RefillRepository
class InventoryService {
    -InventoryLockRepository inventoryLockRepository
    -InventoryTransactionRepository transactionRepository
    -InventoryMapper inventoryMapper
    -CurrentUserService currentUserService
    -ApplicationEventPublisher eventPublisher
    +hasUnreconciledCommands(Long slotId) boolean
    +applyChange(MachineSlot, BigDecimal, ChangeType, Long, Long, Long, Long, String) InventoryChanged
    +getInventory(Long machineId) List~InventoryResponse~
    +getSlotInventory(Long slotId) InventoryResponse
}
class InventoryMapper {
    +toCreatedRefillResponse(Refill refill) RefillResponse
    +toRefillResponse(Refill refill) RefillResponse
    +toInventoryResponse(MachineSlot slot) InventoryResponse
    +toTransactionResponse(InventoryTransaction tx) InventoryTransactionResponse
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
RefillService ..> InventoryLockRepository
RefillService ..> RefillRepository
RefillService ..> InventoryService
RefillService ..> InventoryMapper
RefillService ..> CurrentUserService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `InventoryLockRepository` | `inventoryLockRepository` |
| - | `RefillRepository` | `refillRepository` |
| - | `InventoryService` | `inventoryService` |
| - | `InventoryMapper` | `inventoryMapper` |
| - | `CurrentUserService` | `currentUserService` |
| - | `OrderRepository` | `orderRepository` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `createLegacyRefill(CreateRefillRequest request)` | `RefillResponse` |
| `createRefill(CreateRefillRequest request)` | `RefillResponse` |
| `getRefill(Long id)` | `RefillResponse` |
| `getRefillsBySlot(Long slotId, Integer limit)` | `List<RefillResponse>` |


<a id="class-verifiedrefillservice"></a>
#### VerifiedRefillService

**Mã nguồn:** [`VerifiedRefillService`](../backend/src/main/java/com/scentstation/service/VerifiedRefillService.java).

```mermaid
classDiagram
direction TB
class VerifiedRefillService {
    -InventoryLockRepository slots
    -SensorReadingRepository sensors
    -OrderRepository orders
    -CurrentUserService users
    -UserRepository userRepository
    +lockForRefill(Long slotId) void
    +cancelRefill(Long slotId) void
    +getEvidence(Long slotId) Evidence
    +history(...) List
}
class InventoryLockRepository {
    +lockById(Long slotId) Optional~MachineSlot~
    +findDetailedById(Long slotId) Optional~MachineSlot~
    +countUnreconciledCommands(Long slotId) long
    +findInventory(Long tenantId, Long machineId) List~MachineSlot~
}
<<interface>> InventoryLockRepository
class SensorReadingRepository {
    +findLatestVolume(Long machineId, Long slotId, Pageable pageable) List~SensorReading~
    +findByTenantIdAndMachineIdOrderByRecordedAtDesc(Long tenantId, Long machineId, Pageable pageable) Page~SensorReading~
}
<<interface>> SensorReadingRepository
class OrderRepository {
    +countActiveOrdersBySlotId(Long slotId, LocalDateTime now) long
    +findReconciliationCandidate(Long id) Optional~ReconciliationCandidate~
    +findByIdForUpdate(Long id) Optional~Order~
    +search(Long tenantId, Long machineId, String status) List~Order~
}
<<interface>> OrderRepository
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class UserRepository {
    +findByIdAndTenant_Id(Long id, Long tenantId) Optional~User~
    +findByUsername(String username) Optional~User~
    +findByEmail(String email) Optional~User~
    +existsByUsername(String username) boolean
}
<<interface>> UserRepository
VerifiedRefillService ..> InventoryLockRepository
VerifiedRefillService ..> SensorReadingRepository
VerifiedRefillService ..> OrderRepository
VerifiedRefillService ..> CurrentUserService
VerifiedRefillService ..> UserRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `InventoryLockRepository` | `slots` |
| - | `SensorReadingRepository` | `sensors` |
| - | `OrderRepository` | `orders` |
| - | `CurrentUserService` | `users` |
| - | `UserRepository` | `userRepository` |
| - | `RefillService` | `refills` |
| - | `AuditLogService` | `audit` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `lockForRefill(Long slotId)` | `void` |
| `cancelRefill(Long slotId)` | `void` |
| `getEvidence(Long slotId)` | `Evidence` |
| `history(Long slotId, Integer limit)` | `List<HistoryEntry>` |
| `record(VerifiedRefillRequest request)` | `RefillResponse` |

**Record nội bộ:** `record Evidence(Long slotId, Long productId, BigDecimal currentVolumeMl, BigDecimal capacityMl, String connectionStatus, Long readingId, BigDecimal measuredVolumeMl, LocalDateTime recordedAt, boolean fresh, String blockedReason, boolean refillLocked)`

**Record nội bộ:** `record HistoryEntry(RefillResponse refill, String performerName)`


### 3.14 Bảo trì

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Ops và Tech được phân công |
| Input | Máy, nội dung phiếu, người được giao, nhật ký |
| Output | Phiếu bảo trì và lịch sử |
| Luồng | Ops tạo/phân công; Tech thực hiện và ghi log; Ops nghiệm thu |
| Ngoại lệ | Sai người hoặc trạng thái không cho phép: từ chối |
| Quy tắc | Không tạo phiếu kỹ thuật chỉ vì lỗi thanh toán. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    MaintenanceTicketController --> MaintenanceTicketService
```

<a id="class-maintenanceticketcontroller"></a>
#### MaintenanceTicketController

**Mã nguồn:** [`MaintenanceTicketController`](../backend/src/main/java/com/scentstation/controller/MaintenanceTicketController.java).

```mermaid
classDiagram
direction TB
class MaintenanceTicketController {
    -MaintenanceTicketService service
    +create(CreateMaintenanceTicketRequest req) ResponseEntity
    +list(...) ApiResponse
    +technicianOptions() ApiResponse
    +detail(Long id) ApiResponse
}
class MaintenanceTicketService {
    -MaintenanceTicketRepository tickets
    -MaintenanceLogRepository logs
    -MachineRepository machines
    -AlertRepository alerts
    -UserRepository users
    +create(CreateMaintenanceTicketRequest req) MaintenanceTicketResponse
    +list(...) Page~MaintenanceTicketResponse~
    +list(...) Page~MaintenanceTicketResponse~
    +technicianOptions() List
}
MaintenanceTicketController ..> MaintenanceTicketService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MaintenanceTicketService` | `service` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `create(CreateMaintenanceTicketRequest req)` | `ResponseEntity<ApiResponse<MaintenanceTicketResponse>>` |
| `list(Long tenantId, Long machineId, MaintenanceTicketStatus status, Long technicianId, MaintenancePriority priority, LocalDateTime from, LocalDateTime to, Pageable pageable)` | `ApiResponse<Page<MaintenanceTicketResponse>>` |
| `technicianOptions()` | `ApiResponse<List<MaintenanceTicketResponse.UserSummary>>` |
| `detail(Long id)` | `ApiResponse<MaintenanceTicketResponse>` |
| `assign(Long id, AssignMaintenanceRequest req)` | `ApiResponse<MaintenanceTicketResponse>` |
| `start(Long id)` | `ApiResponse<MaintenanceTicketResponse>` |
| `addLog(Long id, MaintenanceLogRequest req)` | `ResponseEntity<ApiResponse<MaintenanceLogResponse>>` |
| `resolve(Long id, ResolveMaintenanceRequest req)` | `ApiResponse<MaintenanceTicketResponse>` |
| `close(Long id, CloseMaintenanceRequest req)` | `ApiResponse<MaintenanceTicketResponse>` |
| `cancel(Long id, CancelMaintenanceRequest req)` | `ApiResponse<MaintenanceTicketResponse>` |
| `history(Long id, Pageable pageable)` | `ApiResponse<Page<MaintenanceLogResponse>>` |
| `invalidBody(HttpMessageNotReadableException ex)` | `ResponseEntity<ApiResponse<Void>>` |


<a id="class-maintenanceticketservice"></a>
#### MaintenanceTicketService

**Mã nguồn:** [`MaintenanceTicketService`](../backend/src/main/java/com/scentstation/service/MaintenanceTicketService.java).

```mermaid
classDiagram
direction TB
class MaintenanceTicketService {
    -MaintenanceTicketRepository tickets
    -MaintenanceLogRepository logs
    -MachineRepository machines
    -AlertRepository alerts
    -UserRepository users
    +create(CreateMaintenanceTicketRequest req) MaintenanceTicketResponse
    +list(...) Page
    +list(...) Page
    +technicianOptions() List
}
class MaintenanceTicketRepository {
    +findById(Long id) Optional~MaintenanceTicket~
    +save(MaintenanceTicket entity) MaintenanceTicket
    +findAll() List~MaintenanceTicket~
    +findByIdAndTenantIdAndAssignedToUserId(Long id, Long tenantId, Long assignedToUserId) Optional~MaintenanceTicket~
}
<<interface>> MaintenanceTicketRepository
class MaintenanceLogRepository {
    +save(MaintenanceLog entity) MaintenanceLog
    +findScopedHistory(Long ticketId, Long tenantId, Long actor, Pageable pageable) Page~MaintenanceLog~
    +findFirstByTicketIdAndActionOrderByCreatedAtDescIdDesc(Long ticketId, String action) Optional~MaintenanceLog~
}
<<interface>> MaintenanceLogRepository
class MachineRepository {
    +findById(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class AlertRepository {
    +findById(Long id) Optional~Alert~
    +findMaintenanceAlert(Long id, Long tenantId) Optional~MaintenanceAlertView~
    +findActiveAlertsForUpdate(Long, Long, AlertType, Collection~AlertStatus~) List~Alert~
    +findByIdAndTenantIdForUpdate(Long id, Long tenantId) Optional~Alert~
}
<<interface>> AlertRepository
class UserRepository {
    +findActiveTechniciansByTenantId(Long tenantId) List~User~
    +findByIdAndTenant_Id(Long id, Long tenantId) Optional~User~
    +findByUsername(String username) Optional~User~
    +findByEmail(String email) Optional~User~
}
<<interface>> UserRepository
MaintenanceTicketService ..> MaintenanceTicketRepository
MaintenanceTicketService ..> MaintenanceLogRepository
MaintenanceTicketService ..> MachineRepository
MaintenanceTicketService ..> AlertRepository
MaintenanceTicketService ..> UserRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `MaintenanceTicketRepository` | `tickets` |
| - | `MaintenanceLogRepository` | `logs` |
| - | `MachineRepository` | `machines` |
| - | `AlertRepository` | `alerts` |
| - | `UserRepository` | `users` |
| - | `CurrentUserService` | `current` |
| - | `AuditLogService` | `auditLogService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `create(CreateMaintenanceTicketRequest req)` | `MaintenanceTicketResponse` |
| `list(Long machineId, MaintenanceTicketStatus status, Long technicianId, MaintenancePriority priority, LocalDateTime from, LocalDateTime to, Pageable pageable)` | `Page<MaintenanceTicketResponse>` |
| `list(Long tenantId, Long machineId, MaintenanceTicketStatus status, Long technicianId, MaintenancePriority priority, LocalDateTime from, LocalDateTime to, Pageable pageable)` | `Page<MaintenanceTicketResponse>` |
| `technicianOptions()` | `List<MaintenanceTicketResponse.UserSummary>` |
| `detail(Long id)` | `MaintenanceTicketResponse` |
| `assign(Long id, AssignMaintenanceRequest req)` | `MaintenanceTicketResponse` |
| `start(Long id)` | `MaintenanceTicketResponse` |
| `addLog(Long id, MaintenanceLogRequest req)` | `MaintenanceLogResponse` |
| `resolve(Long id, ResolveMaintenanceRequest req)` | `MaintenanceTicketResponse` |
| `close(Long id, CloseMaintenanceRequest req)` | `MaintenanceTicketResponse` |
| `cancel(Long id, CancelMaintenanceRequest req)` | `MaintenanceTicketResponse` |
| `history(Long id, Pageable pageable)` | `Page<MaintenanceLogResponse>` |


### 3.15 Việc cần xử lý

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Brand, Ops, Tech, Inventory |
| Input | Phiên người dùng và trạng thái nghiệp vụ |
| Output | Danh sách công việc theo vai trò |
| Luồng | Tải danh sách; mở liên kết; xử lý; làm mới |
| Ngoại lệ | Việc không còn đủ điều kiện biến mất sau refresh |
| Quy tắc | Không phải lịch sử notification đã đọc; polling mỗi phút. |

<a id="class-workinboxcontroller"></a>
#### WorkInboxController

**Mã nguồn:** [`WorkInboxController`](../backend/src/main/java/com/scentstation/controller/WorkInboxController.java).

```mermaid
classDiagram
direction TB
class WorkInboxController {
    -JdbcTemplate jdbc
    -CurrentUserService users
    +list() ApiResponse
}
class JdbcTemplate {
    +query(String sql, RowMapper~T~ rowMapper, Object... args) List~T~
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
WorkInboxController ..> JdbcTemplate
WorkInboxController ..> CurrentUserService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `JdbcTemplate` | `jdbc` |
| - | `CurrentUserService` | `users` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `list()` | `ApiResponse<List<Item>>` |

**Record nội bộ:** `record Item(String kind, long referenceId, String subject, String machineCode)`


### 3.16 Dashboard và báo cáo

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Quản lý theo phạm vi quyền |
| Input | Khoảng ngày, tenant, máy, địa điểm theo API |
| Output | Số liệu tổng hợp và chi tiết |
| Luồng | Chọn bộ lọc; truy vấn; xem số liệu; đối chiếu giao dịch |
| Ngoại lệ | Phạm vi sai hoặc bộ lọc không hợp lệ: từ chối/hiển thị phù hợp |
| Quy tắc | Phân biệt tiền mock, đơn hoàn tiền và doanh thu thật. |

**Liên kết Controller – Service trong module**

```mermaid
flowchart TD
    DashboardController --> DashboardService
    ReportController --> ReportService
```

<a id="class-dashboardcontroller"></a>
#### DashboardController

**Mã nguồn:** [`DashboardController`](../backend/src/main/java/com/scentstation/controller/DashboardController.java).

```mermaid
classDiagram
direction TB
class DashboardController {
    -DashboardService dashboardService
    +getOverview(...) ResponseEntity
    +getMachines(...) ResponseEntity
    +getOrders(...) ResponseEntity
    +getRevenue(...) ResponseEntity
}
class DashboardService {
    -AnalyticsScopeService scopeService
    -DashboardReportRepository reportRepository
    +getOverview(Long, Long, LocalDate, LocalDate, Long) DashboardOverviewResponse
    +getMachines(Long tenantId, Long machineId, Long locationId) MachineDashboardResponse
    +getOrders(Long, Long, LocalDate, LocalDate, Long) OrderDashboardResponse
    +getRevenue(Long, Long, LocalDate, LocalDate, Long) RevenueDashboardResponse
}
DashboardController ..> DashboardService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `DashboardService` | `dashboardService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getOverview(Long tenantId, Long locationId, Long machineId, LocalDate from, LocalDate to)` | `ResponseEntity<ApiResponse<DashboardOverviewResponse>>` |
| `getMachines(Long tenantId, Long locationId, Long machineId)` | `ResponseEntity<ApiResponse<MachineDashboardResponse>>` |
| `getOrders(Long tenantId, Long locationId, Long machineId, LocalDate from, LocalDate to)` | `ResponseEntity<ApiResponse<OrderDashboardResponse>>` |
| `getRevenue(Long tenantId, Long locationId, Long machineId, LocalDate from, LocalDate to)` | `ResponseEntity<ApiResponse<RevenueDashboardResponse>>` |
| `getDispense(Long tenantId, Long locationId, Long machineId, LocalDate from, LocalDate to)` | `ResponseEntity<ApiResponse<DispenseDashboardResponse>>` |
| `getInventory(Long tenantId, Long locationId, Long machineId)` | `ResponseEntity<ApiResponse<InventoryDashboardResponse>>` |
| `getAlerts(Long tenantId, Long locationId, Long machineId)` | `ResponseEntity<ApiResponse<AlertDashboardResponse>>` |
| `getMaintenance(Long tenantId, Long locationId, Long machineId)` | `ResponseEntity<ApiResponse<MaintenanceDashboardResponse>>` |


<a id="class-reportcontroller"></a>
#### ReportController

**Mã nguồn:** [`ReportController`](../backend/src/main/java/com/scentstation/controller/ReportController.java).

```mermaid
classDiagram
direction TB
class ReportController {
    -ReportService reportService
    +getRevenueReport(...) ResponseEntity
    +getOrderReport(...) ResponseEntity
    +getDispenseReport(...) ResponseEntity
    +getMachinePerformanceReport(...) ResponseEntity
}
class ReportService {
    -AnalyticsScopeService scopeService
    -DashboardReportRepository reportRepository
    +getRevenueReport(LocalDate, LocalDate, ReportGroupBy, Long, Long, Long) RevenueReportResponse
    +getOrderReport(LocalDate, LocalDate, ReportGroupBy, Long, Long, Long) OrderReportResponse
    +getDispenseReport(LocalDate, LocalDate, ReportGroupBy, Long, Long, Long) DispenseReportResponse
    +getMachinePerformanceReport(LocalDate, LocalDate, Long, Long, int, int, String, String, Long) PageResponse~MachinePerformanceItemResponse~
}
ReportController ..> ReportService
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `ReportService` | `reportService` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getRevenueReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long locationId, Long machineId, Long tenantId)` | `ResponseEntity<ApiResponse<RevenueReportResponse>>` |
| `getOrderReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long locationId, Long machineId, Long tenantId)` | `ResponseEntity<ApiResponse<OrderReportResponse>>` |
| `getDispenseReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long locationId, Long machineId, Long tenantId)` | `ResponseEntity<ApiResponse<DispenseReportResponse>>` |
| `getMachinePerformanceReport(LocalDate from, LocalDate to, Long locationId, Long machineId, Long tenantId, int page, int size, String sortBy, String sortDir)` | `ResponseEntity<ApiResponse<PageResponse<MachinePerformanceItemResponse>>>` |
| `getTenantReport(LocalDate from, LocalDate to, Long tenantId, int page, int size)` | `ResponseEntity<ApiResponse<PageResponse<TenantReportItemResponse>>>` |


<a id="class-analyticsscopeservice"></a>
#### AnalyticsScopeService

**Mã nguồn:** [`AnalyticsScopeService`](../backend/src/main/java/com/scentstation/service/AnalyticsScopeService.java).

```mermaid
classDiagram
direction TB
class AnalyticsScopeService {
    -CurrentUserService currentUserService
    -TenantRepository tenantRepository
    -MachineRepository machineRepository
    -Clock clock
    -LocationRepository locationRepository
    +resolveScope(...) ResolvedScope
    +resolveDateRange(...) DateRange
    +validatePagination(...) void
}
class CurrentUserService {
    +getCurrentUser() CurrentUserPrincipal
    +getCurrentUserId() Long
    +getCurrentTenantId() Long
    +hasRole(String role) boolean
}
class TenantRepository {
    +existsById(Long id) boolean
    +findByCode(String code) Optional~Tenant~
    +existsByCode(String code) boolean
    +existsByCodeAndIdNot(String code, Long id) boolean
}
<<interface>> TenantRepository
class MachineRepository {
    +findById(Long id) Optional~Machine~
    +search(Long, String, String, Long) List~Machine~
    +findWithLocationById(Long id) Optional~Machine~
    +findWithLocationByIdAndTenantId(Long id, Long tenantId) Optional~Machine~
}
<<interface>> MachineRepository
class Clock {
    +instant() Instant
    +getZone() ZoneId
}
class LocationRepository {
    +findById(Long id) Optional~Location~
    +search(Long tenantId, String status, String name) List~Location~
    +findByIdAndTenantId(Long id, Long tenantId) Optional~Location~
    +countMachinesByLocationId(Long locationId) long
}
<<interface>> LocationRepository
AnalyticsScopeService ..> CurrentUserService
AnalyticsScopeService ..> TenantRepository
AnalyticsScopeService ..> MachineRepository
AnalyticsScopeService ..> Clock
AnalyticsScopeService ..> LocationRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `CurrentUserService` | `currentUserService` |
| - | `TenantRepository` | `tenantRepository` |
| - | `MachineRepository` | `machineRepository` |
| - | `Clock` | `clock` |
| - | `LocationRepository` | `locationRepository` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `resolveScope(Long requestedTenantId, Long requestedMachineId, Long requestedLocationId)` | `ResolvedScope` |
| `resolveDateRange(LocalDate from, LocalDate to, int defaultDaysBackIfBothNull)` | `DateRange` |
| `validatePagination(int page, int size)` | `void` |

**Record nội bộ:** `record ResolvedScope(Long tenantId, Long machineId, Long currentUserId, boolean platformSuperAdmin, boolean canViewMachines, boolean canViewOrders, boolean canViewFinancial, boolean canViewDispense, boolean canViewInventory, boolean canViewAlerts, boolean canViewMaintenance, boolean maintenanceOwnOnly, Long locationId)`

**Record nội bộ:** `record DateRange(LocalDate from, LocalDate to, LocalDateTime startUtc, LocalDateTime endUtc)`


<a id="class-dashboardservice"></a>
#### DashboardService

**Mã nguồn:** [`DashboardService`](../backend/src/main/java/com/scentstation/service/DashboardService.java).

```mermaid
classDiagram
direction TB
class DashboardService {
    -AnalyticsScopeService scopeService
    -DashboardReportRepository reportRepository
    +getOverview(...) DashboardOverviewResponse
    +getMachines(...) MachineDashboardResponse
    +getOrders(...) OrderDashboardResponse
    +getRevenue(...) RevenueDashboardResponse
}
class AnalyticsScopeService {
    -CurrentUserService currentUserService
    -TenantRepository tenantRepository
    -MachineRepository machineRepository
    -Clock clock
    -LocationRepository locationRepository
    +resolveScope(Long, Long, Long) ResolvedScope
    +resolveDateRange(LocalDate from, LocalDate to, int defaultDaysBackIfBothNull) DateRange
    +validatePagination(int page, int size) void
}
class DashboardReportRepository {
    -EntityManager entityManager
    +fetchMachineStatusCounts(Long tenantId, Long machineId, Long locationId) List
    +fetchOrderStatusCounts(Long, Long, Long, LocalDateTime, LocalDateTime) List
    +fetchPaymentSummary(Long, Long, Long, LocalDateTime, LocalDateTime) List
    +fetchDispenseStatusCounts(Long, Long, Long, LocalDateTime, LocalDateTime) List
}
DashboardService ..> AnalyticsScopeService
DashboardService ..> DashboardReportRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `AnalyticsScopeService` | `scopeService` |
| - | `DashboardReportRepository` | `reportRepository` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getOverview(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId)` | `DashboardOverviewResponse` |
| `getMachines(Long tenantId, Long machineId, Long locationId)` | `MachineDashboardResponse` |
| `getOrders(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId)` | `OrderDashboardResponse` |
| `getRevenue(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId)` | `RevenueDashboardResponse` |
| `getDispense(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId)` | `DispenseDashboardResponse` |
| `getInventory(Long tenantId, Long machineId, Long locationId)` | `InventoryDashboardResponse` |
| `getAlerts(Long tenantId, Long machineId, Long locationId)` | `AlertDashboardResponse` |
| `getMaintenance(Long tenantId, Long machineId, Long locationId)` | `MaintenanceDashboardResponse` |
| `calculateSuccessRate(long success, long failed)` | `BigDecimal` |
| `initOrderStatusMap()` | `Map<String, Long>` |


<a id="class-reportservice"></a>
#### ReportService

**Mã nguồn:** [`ReportService`](../backend/src/main/java/com/scentstation/service/ReportService.java).

```mermaid
classDiagram
direction TB
class ReportService {
    -AnalyticsScopeService scopeService
    -DashboardReportRepository reportRepository
    +getRevenueReport(...) RevenueReportResponse
    +getOrderReport(...) OrderReportResponse
    +getDispenseReport(...) DispenseReportResponse
    +getMachinePerformanceReport(...) PageResponse
}
class AnalyticsScopeService {
    -CurrentUserService currentUserService
    -TenantRepository tenantRepository
    -MachineRepository machineRepository
    -Clock clock
    -LocationRepository locationRepository
    +resolveScope(Long, Long, Long) ResolvedScope
    +resolveDateRange(LocalDate from, LocalDate to, int defaultDaysBackIfBothNull) DateRange
    +validatePagination(int page, int size) void
}
class DashboardReportRepository {
    -EntityManager entityManager
    +fetchRevenueTimeSeries(Long, Long, Long, LocalDateTime, LocalDateTime, ReportGroupBy) List
    +fetchOrderTimeSeries(Long, Long, Long, LocalDateTime, LocalDateTime, ReportGroupBy) List
    +fetchDispenseTimeSeries(Long, Long, Long, LocalDateTime, LocalDateTime, ReportGroupBy) List
    +countMachines(Long tenantId, Long machineId, Long locationId) long
}
ReportService ..> AnalyticsScopeService
ReportService ..> DashboardReportRepository
```

**Thuộc tính và phụ thuộc**

| Phạm vi | Kiểu Java | Tên thuộc tính |
|---|---|---|
| - | `AnalyticsScopeService` | `scopeService` |
| - | `DashboardReportRepository` | `reportRepository` |

**Phương thức public/protected**

| Phương thức | Kiểu trả về |
|---|---|
| `getRevenueReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long machineId, Long tenantId, Long locationId)` | `RevenueReportResponse` |
| `getOrderReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long machineId, Long tenantId, Long locationId)` | `OrderReportResponse` |
| `getDispenseReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long machineId, Long tenantId, Long locationId)` | `DispenseReportResponse` |
| `getMachinePerformanceReport(LocalDate from, LocalDate to, Long machineId, Long tenantId, int page, int size, String sortBy, String sortDir, Long locationId)` | `PageResponse<MachinePerformanceItemResponse>` |
| `getTenantReport(LocalDate from, LocalDate to, Long tenantId, int page, int size)` | `PageResponse<TenantReportItemResponse>` |


## 4. Entity và enum

### 4.1 Quan hệ entity JPA

Sơ đồ thể hiện liên kết object JPA có trong source và một số thuộc tính nhận diện; bảng ở mục 4.2 giữ đầy đủ mapping. Các khóa ngoại lưu dưới dạng ID được mô tả trong [thiết kế database](database-design.md).

```mermaid
classDiagram
direction TB
class Alert {
    -Long id
    -Long tenantId
    -Machine machine
}
class DeviceEvent {
    -Long id
    -Machine machine
    -String eventType
}
class DispenseCommand {
    -Long id
    -String commandToken
    -Order order
}
class DispenseExecution {
    -Long id
    -DispenseCommand command
    -DispenseExecutionStatus executionStatus
}
class InventoryTransaction {
    -Long id
    -MachineSlot slot
    -Long orderId
}
class Machine {
    -Long id
    -Long tenantId
    -Location location
}
class MachineSlot {
    -Long id
    -Machine machine
    -Integer slotNumber
}
class Payment {
    -Long id
    -Order order
    -String paymentRef
}
class Refill {
    -Long id
    -MachineSlot slot
    -Product product
}
class SensorReading {
    -Long id
    -Machine machine
    -MachineSlot slot
}
class User {
    -Long id
    -Tenant tenant
    -String username
}
class Order {
    -Long id
    -Long tenantId
    -Long machineId
}
class Location {
    -Long id
    -Long tenantId
    -String name
}
class Product {
    -Long id
    -Long tenantId
    -String sku
}
class Tenant {
    -Long id
    -String name
    -String code
}
class Role {
    -Long id
    -String code
    -String name
}
Alert --> Machine : machine
Alert --> MachineSlot : slot
Alert --> DeviceEvent : deviceEvent
DeviceEvent --> Machine : machine
DispenseCommand --> Order : order
DispenseCommand --> Machine : machine
DispenseCommand --> MachineSlot : slot
DispenseExecution --> DispenseCommand : command
InventoryTransaction --> MachineSlot : slot
Machine --> Location : location
MachineSlot --> Machine : machine
MachineSlot --> Product : product
Payment --> Order : order
Refill --> MachineSlot : slot
Refill --> Product : product
SensorReading --> Machine : machine
SensorReading --> MachineSlot : slot
User --> Tenant : tenant
User --> Role : roles
```

### 4.2 Đặc tả entity

#### Alert

**Mã nguồn:** [`Alert`](../backend/src/main/java/com/scentstation/entity/Alert.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `tenantId` | `Long` | `@Column(name = "tenant_id", nullable = false)` |
| `machine` | `Machine` | `@ManyToOne(fetch = FetchType.LAZY),@JoinColumn(name = "machine_id")` |
| `slot` | `MachineSlot` | `@ManyToOne(fetch = FetchType.LAZY),@JoinColumn(name = "slot_id")` |
| `deviceEvent` | `DeviceEvent` | `@ManyToOne(fetch = FetchType.LAZY),@JoinColumn(name = "device_event_id")` |
| `assignedToUserId` | `Long` | `@Column(name = "assigned_to_user_id")` |
| `type` | `AlertType` | `@Enumerated(EnumType.STRING),@Column(name = "alert_type", nullable = false, length = 100)` |
| `severity` | `String` | `@Builder.Default,@Column(name = "severity", nullable = false, length = 20)` |
| `title` | `String` | `@Column(name = "title", nullable = false, length = 200)` |
| `message` | `String` | `@Column(name = "message", columnDefinition = "TEXT")` |
| `status` | `AlertStatus` | `@Builder.Default,@Enumerated(EnumType.STRING),@Column(name = "status", nullable = false, length = 20)` |
| `triggeredAt` | `LocalDateTime` | `@Column(name = "triggered_at", nullable = false)` |
| `acknowledgedAt` | `LocalDateTime` | `@Column(name = "acknowledged_at")` |
| `resolvedAt` | `LocalDateTime` | `@Column(name = "resolved_at")` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", nullable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "alerts"),@Getter,@Setter,@NoArgsConstructor,@AllArgsConstructor,@Builder
```

</details>

#### AuditLog

**Mã nguồn:** [`AuditLog`](../backend/src/main/java/com/scentstation/entity/AuditLog.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `tenantId` | `Long` | `@Column(name = "tenant_id")` |
| `userId` | `Long` | `@Column(name = "user_id")` |
| `action` | `String` | `@Column(name = "action", nullable = false, length = 100)` |
| `entityType` | `String` | `@Column(name = "entity_type", nullable = false, length = 100)` |
| `entityId` | `Long` | `@Column(name = "entity_id")` |
| `oldValues` | `String` | `@Column(name = "old_values", columnDefinition = "JSON")` |
| `newValues` | `String` | `@Column(name = "new_values", columnDefinition = "JSON")` |
| `ipAddress` | `String` | `@Column(name = "ip_address", length = 45)` |
| `userAgent` | `String` | `@Column(name = "user_agent", length = 500)` |
| `createdAt` | `LocalDateTime` | `@CreationTimestamp,@Column(name = "created_at", nullable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "audit_logs")
```

</details>

#### DeviceEvent

**Mã nguồn:** [`DeviceEvent`](../backend/src/main/java/com/scentstation/entity/DeviceEvent.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `machine` | `Machine` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "machine_id", nullable = false)` |
| `eventType` | `String` | `@Column(name = "event_type", nullable = false, length = 100)` |
| `severity` | `String` | `@Builder.Default,@Column(name = "severity", nullable = false, length = 20)` |
| `eventCode` | `String` | `@Column(name = "event_code", length = 100)` |
| `message` | `String` | `@Column(name = "message", columnDefinition = "TEXT")` |
| `payload` | `String` | `@Column(name = "payload", columnDefinition = "JSON")` |
| `occurredAt` | `LocalDateTime` | `@Column(name = "occurred_at", nullable = false)` |
| `receivedAt` | `LocalDateTime` | `@Column(name = "received_at", nullable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "device_events"),@Getter,@Setter,@NoArgsConstructor,@AllArgsConstructor,@Builder
```

</details>

#### DispenseCommand

**Mã nguồn:** [`DispenseCommand`](../backend/src/main/java/com/scentstation/entity/DispenseCommand.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `commandToken` | `String` | `@Column(name = "command_token", nullable = false, unique = true, length = 150)` |
| `order` | `Order` | `@ManyToOne(fetch = FetchType.LAZY),@JoinColumn(name = "order_id")` |
| `machine` | `Machine` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "machine_id", nullable = false)` |
| `slot` | `MachineSlot` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "slot_id", nullable = false)` |
| `commandType` | `DispenseCommandType` | `@Enumerated(EnumType.STRING),@Column(name = "command_type", nullable = false, length = 30)` |
| `volumeMl` | `BigDecimal` | `@Column(name = "volume_ml", nullable = false, precision = 8, scale = 2)` |
| `status` | `DispenseCommandStatus` | `@Enumerated(EnumType.STRING),@Column(nullable = false, length = 30)` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false)` |
| `sentAt` | `LocalDateTime` | `@Column(name = "sent_at")` |
| `completedAt` | `LocalDateTime` | `@Column(name = "completed_at")` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "dispense_commands", uniqueConstraints = {@UniqueConstraint(name = "uq_dispense_commands_token", columnNames = "command_token"), @UniqueConstraint(name = "uq_dispense_commands_order", columnNames = "order_id")})
```

</details>

#### DispenseExecution

**Mã nguồn:** [`DispenseExecution`](../backend/src/main/java/com/scentstation/entity/DispenseExecution.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `command` | `DispenseCommand` | `@OneToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "command_id", nullable = false, unique = true)` |
| `executionStatus` | `DispenseExecutionStatus` | `@Enumerated(EnumType.STRING),@Column(name = "execution_status", nullable = false, length = 20)` |
| `errorCode` | `String` | `@Column(name = "error_code", length = 100)` |
| `hardwareTelemetry` | `String` | `@Column(name = "hardware_telemetry", columnDefinition = "json")` |
| `recordedAt` | `LocalDateTime` | `@Column(name = "recorded_at", nullable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "dispense_executions")
```

</details>

#### InventoryTransaction

**Mã nguồn:** [`InventoryTransaction`](../backend/src/main/java/com/scentstation/entity/InventoryTransaction.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `slot` | `MachineSlot` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "slot_id", nullable = false)` |
| `orderId` | `Long` | `@Column(name = "order_id")` |
| `executionId` | `Long` | `@Column(name = "execution_id")` |
| `refillId` | `Long` | `@Column(name = "refill_id")` |
| `performedByUserId` | `Long` | `@Column(name = "performed_by_user_id")` |
| `transactionType` | `String` | `@Column(name = "transaction_type", nullable = false, length = 30)` |
| `volumeChangeMl` | `BigDecimal` | `@Column(name = "volume_change_ml", nullable = false, precision = 8, scale = 2)` |
| `notes` | `String` | `@Column(name = "notes", columnDefinition = "TEXT")` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "inventory_transactions")
```

</details>

#### Location

**Mã nguồn:** [`Location`](../backend/src/main/java/com/scentstation/entity/Location.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `tenantId` | `Long` | `@Column(name = "tenant_id", nullable = false)` |
| `name` | `String` | `@Column(name = "name", nullable = false, length = 150)` |
| `address` | `String` | `@Column(name = "address", length = 255)` |
| `description` | `String` | `@Column(name = "description", columnDefinition = "TEXT")` |
| `status` | `String` | `@Column(name = "status", nullable = false, length = 20)` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", insertable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", insertable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "locations")
```

</details>

#### Machine

**Mã nguồn:** [`Machine`](../backend/src/main/java/com/scentstation/entity/Machine.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `tenantId` | `Long` | `@Column(name = "tenant_id", nullable = false)` |
| `location` | `Location` | `@ManyToOne(fetch = FetchType.LAZY),@JoinColumn(name = "location_id")` |
| `machineCode` | `String` | `@Column(name = "machine_code", nullable = false, unique = true, length = 100)` |
| `serialNumber` | `String` | `@Column(name = "serial_number", nullable = false, unique = true, length = 100)` |
| `deviceIdentity` | `String` | `@Column(name = "device_identity", nullable = false, unique = true, length = 150)` |
| `connectionStatus` | `String` | `@Column(name = "connection_status", nullable = false, length = 20)` |
| `operationalStatus` | `String` | `@Column(name = "operational_status", nullable = false, length = 20)` |
| `firmwareVersion` | `String` | `@Column(name = "firmware_version", length = 100)` |
| `lastPingAt` | `LocalDateTime` | `@Column(name = "last_ping_at")` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, insertable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", nullable = false, insertable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "machines", uniqueConstraints = {@UniqueConstraint(name = "uq_machines_code", columnNames = "machine_code"), @UniqueConstraint(name = "uq_machines_serial", columnNames = "serial_number"), @UniqueConstraint(name = "uq_machines_device_identity", columnNames = "device_identity")})
```

</details>

#### MachineSlot

**Mã nguồn:** [`MachineSlot`](../backend/src/main/java/com/scentstation/entity/MachineSlot.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `machine` | `Machine` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "machine_id", nullable = false)` |
| `slotNumber` | `Integer` | `@Column(name = "slot_number", nullable = false)` |
| `product` | `Product` | `@ManyToOne(fetch = FetchType.LAZY),@JoinColumn(name = "product_id")` |
| `capacityMl` | `BigDecimal` | `@Column(name = "capacity_ml", nullable = false, precision = 8, scale = 2)` |
| `currentVolumeMl` | `BigDecimal` | `@Column(name = "current_volume_ml", nullable = false, precision = 8, scale = 2)` |
| `lowStockThresholdMl` | `BigDecimal` | `@Column(name = "low_stock_threshold_ml", nullable = false, precision = 8, scale = 2)` |
| `status` | `MachineSlotStatus` | `@Enumerated(EnumType.STRING),@Column(name = "status", nullable = false, length = 20)` |
| `createdAt` | `LocalDateTime` | `@CreationTimestamp,@Column(name = "created_at", nullable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@UpdateTimestamp,@Column(name = "updated_at", nullable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@DynamicUpdate,@Table(name = "machine_slots", uniqueConstraints = @UniqueConstraint(name = "uq_machine_slots_number", columnNames = {"machine_id", "slot_number"}))
```

</details>

#### MaintenanceLog

**Mã nguồn:** [`MaintenanceLog`](../backend/src/main/java/com/scentstation/entity/MaintenanceLog.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `ticketId` | `Long` | `@Column(name = "ticket_id", nullable = false)` |
| `performedByUserId` | `Long` | `@Column(name = "performed_by_user_id")` |
| `action` | `String` | `@Column(nullable = false, length = 100)` |
| `description` | `String` | `@Column(columnDefinition = "TEXT")` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "maintenance_logs"),@Getter,@Setter
```

</details>

#### MaintenanceTicket

**Mã nguồn:** [`MaintenanceTicket`](../backend/src/main/java/com/scentstation/entity/MaintenanceTicket.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `tenantId` | `Long` | `@Column(name = "tenant_id", nullable = false)` |
| `machineId` | `Long` | `@Column(name = "machine_id", nullable = false)` |
| `alertId` | `Long` | `@Column(name = "alert_id")` |
| `reportedByUserId` | `Long` | `@Column(name = "reported_by_user_id")` |
| `assignedToUserId` | `Long` | `@Column(name = "assigned_to_user_id")` |
| `title` | `String` | `@Column(nullable = false, length = 200)` |
| `description` | `String` | `@Column(columnDefinition = "TEXT")` |
| `priority` | `MaintenancePriority` | `@Enumerated(EnumType.STRING),@JdbcTypeCode(SqlTypes.VARCHAR),@Column(nullable = false, length = 20)` |
| `status` | `MaintenanceTicketStatus` | `@Enumerated(EnumType.STRING),@JdbcTypeCode(SqlTypes.VARCHAR),@Column(nullable = false, length = 30)` |
| `openedAt` | `LocalDateTime` | `@Column(name = "opened_at", nullable = false)` |
| `startedAt` | `LocalDateTime` | `@Column(name = "started_at")` |
| `resolvedAt` | `LocalDateTime` | `@Column(name = "resolved_at")` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", nullable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "maintenance_tickets"),@Getter,@Setter
```

</details>

#### Order

**Mã nguồn:** [`Order`](../backend/src/main/java/com/scentstation/entity/Order.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `tenantId` | `Long` | `@Column(name = "tenant_id", nullable = false)` |
| `machineId` | `Long` | `@Column(name = "machine_id", nullable = false)` |
| `slotId` | `Long` | `@Column(name = "slot_id", nullable = false)` |
| `productId` | `Long` | `@Column(name = "product_id", nullable = false)` |
| `productNameSnapshot` | `String` | `@Column(name = "product_name_snapshot", nullable = false, length = 200)` |
| `unitPrice` | `BigDecimal` | `@Column(name = "unit_price", nullable = false, precision = 12, scale = 2)` |
| `currency` | `String` | `@Column(name = "currency", nullable = false, length = 3, columnDefinition = "CHAR(3)")` |
| `status` | `String` | `@Column(name = "status", nullable = false, length = 30)` |
| `expiresAt` | `LocalDateTime` | `@Column(name = "expires_at")` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", nullable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "orders")
```

</details>

#### Payment

**Mã nguồn:** [`Payment`](../backend/src/main/java/com/scentstation/entity/Payment.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `order` | `Order` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "order_id", nullable = false)` |
| `paymentRef` | `String` | `@Column(name = "payment_ref", nullable = false, length = 150)` |
| `provider` | `String` | `@Column(nullable = false, length = 100)` |
| `amount` | `BigDecimal` | `@Column(nullable = false, precision = 12, scale = 2)` |
| `currency` | `String` | `@Column(nullable = false, length = 3)` |
| `status` | `PaymentStatus` | `@Enumerated(EnumType.STRING),@Column(nullable = false, length = 20)` |
| `gatewayTransactionId` | `String` | `@Column(name = "gateway_transaction_id", length = 150)` |
| `payload` | `String` | `@Column(name = "payload", columnDefinition = "json")` |
| `paidAt` | `LocalDateTime` | `@Column(name = "paid_at")` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", nullable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "payments", uniqueConstraints = {@UniqueConstraint(name = "uq_payments_payment_ref", columnNames = "payment_ref"), @UniqueConstraint(name = "uq_payments_gateway_transaction", columnNames = "gateway_transaction_id")})
```

</details>

#### Product

**Mã nguồn:** [`Product`](../backend/src/main/java/com/scentstation/entity/Product.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `tenantId` | `Long` | `@Column(name = "tenant_id", nullable = false)` |
| `sku` | `String` | `@Column(nullable = false, length = 100)` |
| `name` | `String` | `@Column(nullable = false, length = 200)` |
| `description` | `String` | `@Column(columnDefinition = "TEXT")` |
| `fragranceNotes` | `String` | `@Column(name = "fragrance_notes", columnDefinition = "TEXT")` |
| `imageUrl` | `String` | `@Column(name = "image_url", length = 500)` |
| `price` | `BigDecimal` | `@Column(nullable = false, precision = 12, scale = 2)` |
| `volumePerSprayMl` | `BigDecimal` | `@Column(name = "volume_per_spray_ml", nullable = false, precision = 8, scale = 2)` |
| `status` | `String` | `@Column(nullable = false, length = 20)` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", insertable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", insertable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "products", uniqueConstraints = @UniqueConstraint(name = "uq_products_tenant_sku", columnNames = {"tenant_id", "sku"}))
```

</details>

#### Refill

**Mã nguồn:** [`Refill`](../backend/src/main/java/com/scentstation/entity/Refill.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `slot` | `MachineSlot` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "slot_id", nullable = false)` |
| `product` | `Product` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "product_id", nullable = false)` |
| `performedByUserId` | `Long` | `@Column(name = "performed_by_user_id")` |
| `volumeAddedMl` | `BigDecimal` | `@Column(name = "volume_added_ml", nullable = false, precision = 8, scale = 2)` |
| `notes` | `String` | `@Column(name = "notes", columnDefinition = "TEXT")` |
| `refilledAt` | `LocalDateTime` | `@Column(name = "refilled_at", nullable = false, updatable = false)` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "refills")
```

</details>

#### Role

**Mã nguồn:** [`Role`](../backend/src/main/java/com/scentstation/entity/Role.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `code` | `String` | `@Column(name = "code", nullable = false, unique = true, length = 50)` |
| `name` | `String` | `@Column(name = "name", nullable = false, length = 100)` |
| `description` | `String` | `@Column(name = "description", length = 255)` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, insertable = false, updatable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "roles")
```

</details>

#### SensorReading

**Mã nguồn:** [`SensorReading`](../backend/src/main/java/com/scentstation/entity/SensorReading.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `machine` | `Machine` | `@ManyToOne(fetch = FetchType.LAZY, optional = false),@JoinColumn(name = "machine_id", nullable = false)` |
| `slot` | `MachineSlot` | `@ManyToOne(fetch = FetchType.LAZY),@JoinColumn(name = "slot_id")` |
| `sensorType` | `String` | `@Column(name = "sensor_type", nullable = false, length = 50)` |
| `sensorValue` | `BigDecimal` | `@Column(name = "sensor_value", nullable = false, precision = 12, scale = 4)` |
| `unit` | `String` | `@Column(name = "unit", length = 30)` |
| `recordedAt` | `LocalDateTime` | `@Column(name = "recorded_at", nullable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "sensor_readings"),@Getter,@Setter,@NoArgsConstructor,@AllArgsConstructor,@Builder
```

</details>

#### Tenant

**Mã nguồn:** [`Tenant`](../backend/src/main/java/com/scentstation/entity/Tenant.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `name` | `String` | `@Column(name = "name", nullable = false, length = 150)` |
| `code` | `String` | `@Column(name = "code", nullable = false, unique = true, length = 50)` |
| `status` | `String` | `@Column(name = "status", nullable = false, length = 20)` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", nullable = false)` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@Table(name = "tenants")
```

</details>

#### User

**Mã nguồn:** [`User`](../backend/src/main/java/com/scentstation/entity/User.java)

| Thuộc tính | Kiểu Java | Mapping JPA (đầy đủ) |
|---|---|---|
| `id` | `Long` | `@Id,@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `tenant` | `Tenant` | `@ManyToOne(fetch = FetchType.LAZY),@JoinColumn(name = "tenant_id")` |
| `username` | `String` | `@Column(name = "username", nullable = false, unique = true, length = 100)` |
| `email` | `String` | `@Column(name = "email", nullable = false, unique = true, length = 255)` |
| `passwordHash` | `String` | `@Column(name = "password_hash", nullable = false, length = 255)` |
| `mustChangePassword` | `boolean` | `@Column(name = "must_change_password", nullable = false)` |
| `tokenVersion` | `long` | `@Column(name = "token_version", nullable = false)` |
| `fullName` | `String` | `@Column(name = "full_name", nullable = false, length = 150)` |
| `status` | `String` | `@Column(name = "status", nullable = false, length = 20)` |
| `createdAt` | `LocalDateTime` | `@Column(name = "created_at", nullable = false, insertable = false, updatable = false)` |
| `updatedAt` | `LocalDateTime` | `@Column(name = "updated_at", nullable = false, insertable = false, updatable = false)` |
| `roles` | `Set<Role>` | `@ManyToMany(fetch = FetchType.LAZY),@JoinTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"), inverseJoinColumns = @JoinColumn(name = "role_id"))` |

<details>
<summary>Annotation cấp lớp</summary>

```java
@Entity,@DynamicUpdate,@Table(name = "users")
```

</details>

### 4.3 Enum nghiệp vụ

| Enum | Giá trị khai báo |
|---|---|
| [`AlertStatus`](../backend/src/main/java/com/scentstation/entity/AlertStatus.java) | `OPEN`, `ACKNOWLEDGED`, `RESOLVED`, `DISMISSED` |
| [`AlertType`](../backend/src/main/java/com/scentstation/entity/AlertType.java) | `LOW_STOCK`, `EMPTY_SLOT`, `MACHINE_OFFLINE`, `DEVICE_ERROR`, `INVENTORY_MISMATCH` |
| [`AuditAction`](../backend/src/main/java/com/scentstation/entity/AuditAction.java) | `CREATE_USER`, `CHANGE_USER_STATUS`, `REFILL_SLOT`, `UPDATE_USER`, `RESET_USER_PASSWORD`, `CHANGE_PASSWORD`, `CREATE_TENANT`, `UPDATE_TENANT`, `CREATE_LOCATION`, `UPDATE_LOCATION`, `DEACTIVATE_LOCATION`, `CREATE_PRODUCT`, `UPDATE_PRODUCT`, `DEACTIVATE_PRODUCT`, `CREATE_MACHINE`, `UPDATE_MACHINE`, `DEACTIVATE_MACHINE`, `CHANGE_MACHINE_STATUS`, `CHANGE_MACHINE_CONNECTION_STATUS`, `CREATE_MACHINE_SLOT`, `UPDATE_MACHINE_SLOT`, `CHANGE_SLOT_STATUS`, `CREATE_MAINTENANCE_TICKET`, `ASSIGN_MAINTENANCE_TICKET`, `START_MAINTENANCE`, `ADD_MAINTENANCE_LOG`, `RESOLVE_MAINTENANCE`, `CLOSE_MAINTENANCE_TICKET`, `CANCEL_MAINTENANCE_TICKET`, `ACKNOWLEDGE_ALERT`, `RESOLVE_ALERT`, `DISMISS_ALERT`, `RECONCILE_DISPENSE`, `RECOVER_UNCERTAIN_SLOT`, `RECONCILE_ORDER`, `SUBMIT_TECHNICAL_VERIFICATION`, `APPROVE_TECHNICAL_VERIFICATION`, `REJECT_TECHNICAL_VERIFICATION` |
| [`DispenseCommandStatus`](../backend/src/main/java/com/scentstation/entity/DispenseCommandStatus.java) | `PENDING`, `SENT`, `ACKNOWLEDGED`, `SUCCESS`, `FAILED`, `UNCERTAIN`, `CANCELLED` |
| [`DispenseCommandType`](../backend/src/main/java/com/scentstation/entity/DispenseCommandType.java) | `CUSTOMER_ORDER`, `DIAGNOSTIC` |
| [`DispenseExecutionStatus`](../backend/src/main/java/com/scentstation/entity/DispenseExecutionStatus.java) | `SUCCESS`, `FAILED`, `UNCERTAIN` |
| [`MachineSlotStatus`](../backend/src/main/java/com/scentstation/entity/MachineSlotStatus.java) | `AVAILABLE`, `LOW_STOCK`, `EMPTY`, `DISABLED`, `ERROR` |
| [`MaintenancePriority`](../backend/src/main/java/com/scentstation/entity/MaintenancePriority.java) | `LOW`, `MEDIUM`, `HIGH`, `CRITICAL` |
| [`MaintenanceTicketStatus`](../backend/src/main/java/com/scentstation/entity/MaintenanceTicketStatus.java) | `OPEN`, `IN_PROGRESS`, `ON_HOLD`, `RESOLVED`, `CLOSED`, `CANCELLED` |
| [`PaymentStatus`](../backend/src/main/java/com/scentstation/entity/PaymentStatus.java) | `PENDING`, `SUCCESS`, `FAILED`, `CANCELLED`, `EXPIRED`, `REFUNDED` |
| [`ReconciliationEvidenceType`](../backend/src/main/java/com/scentstation/entity/ReconciliationEvidenceType.java) | `DEVICE_EVENT`, `DISPENSE_EXECUTION`, `MAINTENANCE_LOG`, `INVENTORY_TRANSACTION`, `PAYMENT`, `TECHNICAL_VERIFICATION` |
| [`ReconciliationReason`](../backend/src/main/java/com/scentstation/entity/ReconciliationReason.java) | `DEVICE_RESULT_VERIFIED`, `INVENTORY_DISCREPANCY`, `PAYMENT_MISMATCH`, `LATE_PAYMENT`, `DISPENSE_FAILURE_VERIFIED`, `TECHNICAL_VERIFICATION_APPROVED`, `MOCK_PAYMENT_REVIEW_CLOSED`, `MOCK_REFUND_VERIFIED_FAILURE`, `MOCK_REFUND_UNKNOWN_OUTCOME` |

## 5. Frontend và IoT

### 5.1 frontend/src/pages

- [`DashboardPage`](../frontend/src/pages/admin/DashboardPage.tsx)
- [`AlertDetail`](../frontend/src/pages/admin/alerts/AlertDetail.tsx)
- [`AlertsPage`](../frontend/src/pages/admin/alerts/AlertsPage.tsx)
- [`alertUtils`](../frontend/src/pages/admin/alerts/alertUtils.ts)
- [`DispenseDetail`](../frontend/src/pages/admin/dispense/DispenseDetail.tsx)
- [`DispenseStatusBadge`](../frontend/src/pages/admin/dispense/DispenseStatusBadge.tsx)
- [`DispensesPage`](../frontend/src/pages/admin/dispense/DispensesPage.tsx)
- [`dispenseLabels`](../frontend/src/pages/admin/dispense/dispenseLabels.ts)
- [`LocationDetail`](../frontend/src/pages/admin/locations/LocationDetail.tsx)
- [`LocationForm`](../frontend/src/pages/admin/locations/LocationForm.tsx)
- [`LocationsPage`](../frontend/src/pages/admin/locations/LocationsPage.tsx)
- [`MachineDetail`](../frontend/src/pages/admin/machines/MachineDetail.tsx)
- [`MachineForm`](../frontend/src/pages/admin/machines/MachineForm.tsx)
- [`MachinesPage`](../frontend/src/pages/admin/machines/MachinesPage.tsx)
- [`MaintenanceActions`](../frontend/src/pages/admin/maintenance/MaintenanceActions.tsx)
- [`MaintenanceDetail`](../frontend/src/pages/admin/maintenance/MaintenanceDetail.tsx)
- [`MaintenancePage`](../frontend/src/pages/admin/maintenance/MaintenancePage.tsx)
- [`MaintenanceWorkflow`](../frontend/src/pages/admin/maintenance/MaintenanceWorkflow.tsx)
- [`TicketVerification`](../frontend/src/pages/admin/maintenance/TicketVerification.tsx)
- [`verificationTicket`](../frontend/src/pages/admin/maintenance/verificationTicket.ts)
- [`MachineMonitoringDetail`](../frontend/src/pages/admin/monitoring/MachineMonitoringDetail.tsx)
- [`MonitoringControls`](../frontend/src/pages/admin/monitoring/MonitoringControls.tsx)
- [`MonitoringPage`](../frontend/src/pages/admin/monitoring/MonitoringPage.tsx)
- [`monitoringUtils`](../frontend/src/pages/admin/monitoring/monitoringUtils.ts)
- [`OrderDetail`](../frontend/src/pages/admin/orders/OrderDetail.tsx)
- [`OrderStatusBadge`](../frontend/src/pages/admin/orders/OrderStatusBadge.tsx)
- [`OrdersPage`](../frontend/src/pages/admin/orders/OrdersPage.tsx)
- [`orderUtils`](../frontend/src/pages/admin/orders/orderUtils.ts)
- [`PaymentDetail`](../frontend/src/pages/admin/payments/PaymentDetail.tsx)
- [`PaymentStatusBadge`](../frontend/src/pages/admin/payments/PaymentStatusBadge.tsx)
- [`PaymentsPage`](../frontend/src/pages/admin/payments/PaymentsPage.tsx)
- [`paymentUtils`](../frontend/src/pages/admin/payments/paymentUtils.ts)
- [`ProductDetail`](../frontend/src/pages/admin/products/ProductDetail.tsx)
- [`ProductForm`](../frontend/src/pages/admin/products/ProductForm.tsx)
- [`ProductsPage`](../frontend/src/pages/admin/products/ProductsPage.tsx)
- [`SettingsPage`](../frontend/src/pages/admin/settings/SettingsPage.tsx)
- [`SlotDetail`](../frontend/src/pages/admin/slots/SlotDetail.tsx)
- [`SlotForm`](../frontend/src/pages/admin/slots/SlotForm.tsx)
- [`SlotStatusBadge`](../frontend/src/pages/admin/slots/SlotStatusBadge.tsx)
- [`SlotsPage`](../frontend/src/pages/admin/slots/SlotsPage.tsx)
- [`TenantForm`](../frontend/src/pages/admin/tenants/TenantForm.tsx)
- [`TenantsPage`](../frontend/src/pages/admin/tenants/TenantsPage.tsx)
- [`UserForm`](../frontend/src/pages/admin/users/UserForm.tsx)
- [`UsersPage`](../frontend/src/pages/admin/users/UsersPage.tsx)
- [`userLabels`](../frontend/src/pages/admin/users/userLabels.ts)
- [`ChangePasswordPage`](../frontend/src/pages/auth/ChangePasswordPage.tsx)
- [`LoginPage`](../frontend/src/pages/auth/LoginPage.tsx)
- [`ProfilePage`](../frontend/src/pages/auth/ProfilePage.tsx)
- [`DispensingPage`](../frontend/src/pages/kiosk/DispensingPage.tsx)
- [`FragranceCatalogPage`](../frontend/src/pages/kiosk/FragranceCatalogPage.tsx)
- [`FragranceDetailPage`](../frontend/src/pages/kiosk/FragranceDetailPage.tsx)
- [`LiveKioskPage`](../frontend/src/pages/kiosk/LiveKioskPage.tsx)
- [`PaymentPage`](../frontend/src/pages/kiosk/PaymentPage.tsx)
- [`ResultPage`](../frontend/src/pages/kiosk/ResultPage.tsx)
- [`WelcomePage`](../frontend/src/pages/kiosk/WelcomePage.tsx)
- [`AnalyticsDashboard`](../frontend/src/pages/shared/AnalyticsDashboard.tsx)
- [`DashboardVisuals`](../frontend/src/pages/shared/DashboardVisuals.tsx)
- [`InventoryWorkspace`](../frontend/src/pages/staff/InventoryWorkspace.tsx)
- [`StaffPage`](../frontend/src/pages/staff/StaffPage.tsx)
- [`DashboardPage`](../frontend/src/pages/tenant-admin/DashboardPage.tsx)
- [`LocationsPage`](../frontend/src/pages/tenant-admin/locations/LocationsPage.tsx)
- [`MachinesPage`](../frontend/src/pages/tenant-admin/machines/MachinesPage.tsx)
- [`OrdersPage`](../frontend/src/pages/tenant-admin/orders/OrdersPage.tsx)
- [`ProductsPage`](../frontend/src/pages/tenant-admin/products/ProductsPage.tsx)
- [`ReportsPage`](../frontend/src/pages/tenant-admin/reports/ReportsPage.tsx)
- [`SettingsPage`](../frontend/src/pages/tenant-admin/settings/SettingsPage.tsx)
- [`SlotsPage`](../frontend/src/pages/tenant-admin/slots/SlotsPage.tsx)
- [`UsersPage`](../frontend/src/pages/tenant-admin/users/UsersPage.tsx)
### 5.2 frontend/src/services

- [`alertService`](../frontend/src/services/alertService.ts)
- [`apiClient`](../frontend/src/services/apiClient.ts)
- [`authService`](../frontend/src/services/authService.ts)
- [`dashboardService`](../frontend/src/services/dashboardService.ts)
- [`dispenseService`](../frontend/src/services/dispenseService.ts)
- [`inventoryService`](../frontend/src/services/inventoryService.ts)
- [`kioskService`](../frontend/src/services/kioskService.ts)
- [`locationService`](../frontend/src/services/locationService.ts)
- [`machineService`](../frontend/src/services/machineService.ts)
- [`machineSlotService`](../frontend/src/services/machineSlotService.ts)
- [`maintenanceService`](../frontend/src/services/maintenanceService.ts)
- [`monitoringService`](../frontend/src/services/monitoringService.ts)
- [`orderService`](../frontend/src/services/orderService.ts)
- [`paymentService`](../frontend/src/services/paymentService.ts)
- [`productService`](../frontend/src/services/productService.ts)
- [`reconciliationService`](../frontend/src/services/reconciliationService.ts)
- [`reportService`](../frontend/src/services/reportService.ts)
- [`technicalVerificationService`](../frontend/src/services/technicalVerificationService.ts)
- [`tenantService`](../frontend/src/services/tenantService.ts)
- [`userService`](../frontend/src/services/userService.ts)
### 5.3 iot/simulator/src/main/java

- [`SimulatorApp`](../iot/simulator/src/main/java/com/scentstation/simulator/SimulatorApp.java)
- [`SimulatorConfig`](../iot/simulator/src/main/java/com/scentstation/simulator/config/SimulatorConfig.java)
- [`CommandStatus`](../iot/simulator/src/main/java/com/scentstation/simulator/model/CommandStatus.java)
- [`DispenseCommand`](../iot/simulator/src/main/java/com/scentstation/simulator/model/DispenseCommand.java)
- [`ProcessedCommand`](../iot/simulator/src/main/java/com/scentstation/simulator/model/ProcessedCommand.java)
- [`PumpState`](../iot/simulator/src/main/java/com/scentstation/simulator/model/PumpState.java)
- [`SimulationScenario`](../iot/simulator/src/main/java/com/scentstation/simulator/model/SimulationScenario.java)
- [`SlotState`](../iot/simulator/src/main/java/com/scentstation/simulator/model/SlotState.java)
- [`MqttClientService`](../iot/simulator/src/main/java/com/scentstation/simulator/mqtt/MqttClientService.java)
- [`MqttMessageHandler`](../iot/simulator/src/main/java/com/scentstation/simulator/mqtt/MqttMessageHandler.java)
- [`SimulatorMqttPublisher`](../iot/simulator/src/main/java/com/scentstation/simulator/mqtt/SimulatorMqttPublisher.java)
- [`ProcessedCommandRepository`](../iot/simulator/src/main/java/com/scentstation/simulator/persistence/ProcessedCommandRepository.java)
- [`SlotStateRepository`](../iot/simulator/src/main/java/com/scentstation/simulator/persistence/SlotStateRepository.java)
- [`SqliteDatabaseManager`](../iot/simulator/src/main/java/com/scentstation/simulator/persistence/SqliteDatabaseManager.java)
- [`DeviceSimulatorService`](../iot/simulator/src/main/java/com/scentstation/simulator/service/DeviceSimulatorService.java)
- [`DispenseCommandService`](../iot/simulator/src/main/java/com/scentstation/simulator/service/DispenseCommandService.java)
- [`HeartbeatService`](../iot/simulator/src/main/java/com/scentstation/simulator/service/HeartbeatService.java)
- [`TelemetryService`](../iot/simulator/src/main/java/com/scentstation/simulator/service/TelemetryService.java)
- [`SimulatorController`](../iot/simulator/src/main/java/com/scentstation/simulator/ui/SimulatorController.java)


## 6. Luồng và trạng thái

Xem [business-workflows](business-workflows.md) để biết các sequence và quy tắc chuyển trạng thái; [database-design](database-design.md) là nguồn đặc tả cột và constraint.

### 6.1 Thành phần trọng tâm

| Thành phần | Trách nhiệm |
|---|---|
| CurrentUserService, SecurityConfig, JwtService | Xác thực và kiểm tra actor |
| KioskCatalogService, OrderService | Catalog và đơn theo máy/khe |
| PaymentService, MockPaymentProvider | Thanh toán mô phỏng, kiểm tra trạng thái |
| DispenseService, MQTT router | Điều phối lệnh, xử lý phản hồi |
| MonitoringService, HeartbeatMonitor | Cập nhật heartbeat/telemetry, offline |
| DispenseReconciliationService, OrderReconciliationService | Đối soát và quyết định tài chính |
| VerificationRequestService, TechnicalVerificationService, TechnicalVerificationApprovalService | Phiếu xác minh, biên bản và quyết định |
| SlotRecoveryService | Gỡ khóa lịch sử theo bằng chứng và điều kiện an toàn |
| VerifiedRefillService, RefillService | Khóa/nạp/ghi tồn kho và lịch sử |
| WorkInboxController | Tổng hợp việc cần xử lý theo trạng thái |

### 6.2 Thiết kế nhất quán dữ liệu
Đơn và lệnh liên kết qua order ID; command token UUID dùng tra cứu thiết bị. Lệnh vật lý và thanh toán có vòng đời độc lập. Biên bản xác minh được ghi qua audit_logs và maintenance_logs, không tạo bảng mới. Khóa refill dùng `DISABLED` cùng audit marker; không đồng nhất với vô hiệu hóa thông thường. Refill xác minh dùng transaction READ_COMMITTED, khóa khe, kiểm tra product/volume kỳ vọng và telemetry mới; sau ghi thành công mới cho phép bán theo trạng thái tính lại.

### 6.3 Luồng trạng thái khái niệm
```mermaid
flowchart TD
 P[Đơn chờ thanh toán] -->|hết hạn| E[EXPIRED]
 P -->|mock thành công| C[Lệnh xịt]
 C -->|RESULT thành công| S[DISPENSED]
 C -->|RESULT thất bại| F[FAILED]
 C -->|thiếu kết quả| R[REVIEW / UNCERTAIN]
 R -->|bằng chứng thành công| S
 R -->|bằng chứng thất bại| F
 F -->|hoàn mock hợp lệ| X[REFUNDED]
 R -->|phục hồi an toàn + duyệt hỗ trợ| X
```
Sơ đồ rút gọn nghiệp vụ, không thay thế enum/validation trong Java. Unknown refund không chuyển command sang FAILED và không tự trừ tồn kho.

### 6.4 Xử lý lỗi
Validation/role/tenant được kiểm tra trước ghi; khi mất kết nối sau POST, tải lại lịch sử và trạng thái trước retry. Không sửa MySQL trực tiếp để kết thúc đơn. Không dùng Last Result của lệnh khác làm bằng chứng. Xác minh đúng UUID, máy, khe, thời gian và lượng thực tế mô phỏng.

## 7. Tra cứu lớp phụ thuộc

Các lớp đã đặc tả tại mục 3 và entity tại mục 4 không lặp lại. Bảng bên dưới giữ chữ ký khai báo trực tiếp của các lớp phụ thuộc còn lại; phần thư viện chỉ liệt kê API tham chiếu.

#### AlertRepository

Nguồn: [`AlertRepository`](../backend/src/main/java/com/scentstation/repository/AlertRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findMaintenanceAlert(Long id, Long tenantId)` | `Optional<MaintenanceAlertView>` |
| + | `findActiveAlertsForUpdate(Long machineId, Long slotId, AlertType type, Collection<AlertStatus> statuses)` | `List<Alert>` |
| + | `findByIdAndTenantIdForUpdate(Long id, Long tenantId)` | `Optional<Alert>` |
| + | `existsByMachineIdAndTypeAndSlotIdAndStatusIn(Long machineId, AlertType type, Long slotId, Collection<AlertStatus> statuses)` | `boolean` |
| + | `findByMachineIdAndTypeAndStatusIn(Long machineId, AlertType type, Collection<AlertStatus> statuses)` | `List<Alert>` |
| + | `findByIdAndTenantId(Long id, Long tenantId)` | `Optional<Alert>` |
| + | `findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable)` | `Page<Alert>` |
| + | `findByTenantIdAndStatusOrderByCreatedAtDesc(Long tenantId, AlertStatus status, Pageable pageable)` | `Page<Alert>` |
| + | `findByTenantIdAndMachineIdOrderByCreatedAtDesc(Long tenantId, Long machineId, Pageable pageable)` | `Page<Alert>` |
| + | `findByTenantIdAndMachineIdAndStatusOrderByCreatedAtDesc(Long tenantId, Long machineId, AlertStatus status, Pageable pageable)` | `Page<Alert>` |
| + | `searchAlerts(Long tenantId, AlertStatus status, Long machineId, Long locationId, AlertType type, String severity, String search, Long searchId, Pageable pageable)` | `Page<Alert>` |
| + | `alertMachineOptions(Long tenantId)` | `List<com.scentstation.dto.response.AlertMachineOption>` |
| + | `countByTenantIdAndStatusIn(Long tenantId, Collection<AlertStatus> statuses)` | `long` |

#### ApplicationEventPublisher

API thư viện — các phương thức tham chiếu tiêu biểu, không phải mã nguồn do nhóm khai báo.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `publishEvent(Object event)` | `void` |

#### AuditLogRepository

Nguồn: [`AuditLogRepository`](../backend/src/main/java/com/scentstation/repository/AuditLogRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `existsByTenantIdAndEntityTypeAndEntityIdAndActionIn(Long tenantId, String entityType, Long entityId, java.util.Collection<String> actions)` | `boolean` |
| + | `countTechnicalReportsForLog(Long tenantId, Long commandId, Long logId)` | `long` |
| + | `findByTenantIdAndEntityTypeAndEntityIdAndActionInOrderByIdDesc(Long tenantId, String entityType, Long entityId, java.util.Collection<String> actions)` | `java.util.List<AuditLog>` |
| + | `search(Long tenantId, Long actorUserId, String action, String entityType, Long entityId, LocalDateTime fromTime, LocalDateTime toTime, Pageable pageable)` | `Page<AuditLog>` |

#### AuditLogService

Nguồn: [`AuditLogService`](../backend/src/main/java/com/scentstation/service/AuditLogService.java).

| Phạm vi | Kiểu Java | Thuộc tính |
|---|---|---|
| - | `AuditLogRepository` | `auditLogRepository` |
| - | `CurrentUserService` | `currentUserService` |
| - | `ObjectMapper` | `objectMapper` |

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `hasRefillLock(Long tenantId, Long slotId)` | `boolean` |
| + | `recordUserCreated(User createdUser)` | `AuditLog` |
| + | `recordUserStatusChanged(User targetUser, String oldStatus, String newStatus)` | `AuditLog` |
| + | `recordSlotRefilled(Long tenantId, Long machineId, Long slotId, Long refillId, BigDecimal previousVolumeMl, BigDecimal newVolumeMl, BigDecimal addedMl)` | `AuditLog` |
| + | `technicalReportExists(Long tenantId, Long commandId, Long logId)` | `boolean` |
| + | `record(AuditAction action, String entityType, Long entityId, Long tenantId, Long actorUserId, Map<String, Object> oldValues, Map<String, Object> newValues)` | `AuditLog` |
| + | `getAuditLogs(AuditLogFilterRequest filter)` | `Page<AuditLogResponse>` |
| + | `getReconciliationHistory(String type, Long entityId, Integer page, Integer size)` | `Page<AuditLogResponse>` |
| + | `getAuditLogById(Long id)` | `AuditLogResponse` |

#### Clock

API thư viện — các phương thức tham chiếu tiêu biểu, không phải mã nguồn do nhóm khai báo.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `instant()` | `Instant` |
| + | `getZone()` | `ZoneId` |

#### CurrentUserService

Nguồn: [`CurrentUserService`](../backend/src/main/java/com/scentstation/common/security/CurrentUserService.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `getCurrentUser()` | `CurrentUserPrincipal` |
| + | `getCurrentUserId()` | `Long` |
| + | `getCurrentTenantId()` | `Long` |
| + | `hasRole(String role)` | `boolean` |
| + | `isPlatformAdmin()` | `boolean` |

#### DashboardReportRepository

Nguồn: [`DashboardReportRepository`](../backend/src/main/java/com/scentstation/repository/DashboardReportRepository.java).

| Phạm vi | Kiểu Java | Thuộc tính |
|---|---|---|
| - | `EntityManager` | `entityManager` |

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `fetchMachineStatusCounts(Long tenantId, Long machineId, Long locationId)` | `List<Object[]>` |
| + | `fetchOrderStatusCounts(Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `fetchOrderTimeSeries(Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc, ReportGroupBy groupBy)` | `List<Object[]>` |
| + | `fetchPaymentSummary(Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `fetchRevenueTimeSeries(Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc, ReportGroupBy groupBy)` | `List<Object[]>` |
| + | `fetchDispenseStatusCounts(Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `fetchDispenseTimeSeries(Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc, ReportGroupBy groupBy)` | `List<Object[]>` |
| + | `fetchInventorySummary(Long tenantId, Long machineId, Long locationId)` | `Object[]` |
| + | `fetchRefillNeededSlots(Long tenantId, Long machineId, Long locationId)` | `List<Object[]>` |
| + | `fetchAlertCounts(Long tenantId, Long machineId, Long locationId)` | `List<Object[]>` |
| + | `fetchMaintenanceCounts(Long tenantId, Long machineId, Long locationId, Long assigneeUserId)` | `List<Object[]>` |
| + | `countActiveMaintenanceAssignedToUser(Long tenantId, Long machineId, Long locationId, Long userId)` | `long` |
| + | `countMachines(Long tenantId, Long machineId, Long locationId)` | `long` |
| + | `fetchMachinePage(Long tenantId, Long machineId, Long locationId, int page, int size, String sortCol, String sortDir)` | `List<Object[]>` |
| + | `fetchOrderCountsByMachine(List<Long> machineIds, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `fetchPaymentTotalsByMachine(List<Long> machineIds, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `fetchDispenseCountsByMachine(List<Long> machineIds, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `fetchPeriodAlertCountsByMachine(List<Long> machineIds, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `fetchOpenAlertCountsByMachine(List<Long> machineIds)` | `List<Object[]>` |
| + | `countTenants(Long tenantId)` | `long` |
| + | `fetchTenantPage(Long tenantId, int page, int size)` | `List<Object[]>` |
| + | `fetchMachineTotalsByTenant(List<Long> tenantIds)` | `List<Object[]>` |
| + | `fetchOrderCountsByTenant(List<Long> tenantIds, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `fetchPaymentTotalsByTenant(List<Long> tenantIds, LocalDateTime startUtc, LocalDateTime endUtc)` | `List<Object[]>` |
| + | `toLong(Object val)` | `long` |
| + | `toBigDecimal(Object val)` | `BigDecimal` |

#### DeviceEventRepository

Nguồn: [`DeviceEventRepository`](../backend/src/main/java/com/scentstation/repository/DeviceEventRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findReconciliationEvidence(Long machineId, String successMessage, String failedMessage, Pageable pageable)` | `Page<DeviceEvent>` |
| + | `findByTenantIdAndMachineIdOrderByOccurredAtDesc(Long tenantId, Long machineId, Pageable pageable)` | `Page<DeviceEvent>` |

#### DispenseCommandRepository

Nguồn: [`DispenseCommandRepository`](../backend/src/main/java/com/scentstation/repository/DispenseCommandRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findById(Long id)` | `Optional<DispenseCommand>` |
| + | `findFirstAckTime(Long machineId, String message)` | `java.time.LocalDateTime` |
| + | `findByCommandToken(String commandToken)` | `Optional<DispenseCommand>` |
| + | `findByOrder_Id(Long orderId)` | `Optional<DispenseCommand>` |
| + | `findByOrderIdForUpdate(Long orderId)` | `Optional<DispenseCommand>` |
| + | `findByIdForUpdate(Long id)` | `Optional<DispenseCommand>` |
| + | `findByTokenForUpdate(String token)` | `Optional<DispenseCommand>` |
| + | `existsBySlot_IdAndStatusIn(Long slotId, Collection<DispenseCommandStatus> statuses)` | `boolean` |
| + | `isSlotRecoveryRecorded(Long commandId, Long tenantId)` | `boolean` |
| + | `findByStatusIn(Collection<DispenseCommandStatus> statuses)` | `List<DispenseCommand>` |
| + | `findByMachine_IdAndStatus(Long machineId, DispenseCommandStatus status)` | `List<DispenseCommand>` |
| + | `findByMachine_Id(Long machineId)` | `List<DispenseCommand>` |
| + | `findByStatus(DispenseCommandStatus status)` | `List<DispenseCommand>` |
| + | `findAllByOrderByCreatedAtDesc()` | `List<DispenseCommand>` |
| + | `findDispatchCandidate(Long id, DispenseCommandStatus status)` | `Optional<DispatchCandidate>` |
| + | `findReconciliationCandidate(Long id)` | `Optional<DispatchCandidate>` |
| + | `findResultCandidate(String token)` | `Optional<DispatchCandidate>` |
| + | `countSuccessfulWithoutInventory(Long slotId)` | `long` |

#### DispenseExecutionRepository

Nguồn: [`DispenseExecutionRepository`](../backend/src/main/java/com/scentstation/repository/DispenseExecutionRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findByCommand_Id(Long commandId)` | `Optional<DispenseExecution>` |

#### InventoryLockRepository

Nguồn: [`InventoryLockRepository`](../backend/src/main/java/com/scentstation/repository/InventoryLockRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `lockById(Long slotId)` | `Optional<MachineSlot>` |
| + | `findDetailedById(Long slotId)` | `Optional<MachineSlot>` |
| + | `findInventory(Long tenantId, Long machineId)` | `List<MachineSlot>` |
| + | `countUnreconciledCommands(Long slotId)` | `long` |
| + | `lockTransactionIdsByExecution(Long executionId)` | `List<Number>` |
| + | `findExecutionView(Long executionId)` | `Optional<DispenseExecutionView>` |

#### InventoryMapper

Nguồn: [`InventoryMapper`](../backend/src/main/java/com/scentstation/mapper/InventoryMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toInventoryResponse(MachineSlot slot)` | `InventoryResponse` |
| + | `toTransactionResponse(InventoryTransaction tx)` | `InventoryTransactionResponse` |
| + | `toRefillResponse(Refill refill)` | `RefillResponse` |
| + | `toCreatedRefillResponse(Refill refill)` | `RefillResponse` |

#### InventoryPort

Nguồn: [`InventoryPort`](../backend/src/main/java/com/scentstation/contract/InventoryPort.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `recordSuccessfulDispense(Long executionId)` | `Optional<InventoryChanged>` |
| + | `hasUnreconciledCommands(Long slotId)` | `boolean` |

#### InventoryTransactionRepository

Nguồn: [`InventoryTransactionRepository`](../backend/src/main/java/com/scentstation/repository/InventoryTransactionRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findBySlot_IdOrderByCreatedAtDescIdDesc(Long slotId, Pageable pageable)` | `List<InventoryTransaction>` |

#### JdbcTemplate

API thư viện — các phương thức tham chiếu tiêu biểu, không phải mã nguồn do nhóm khai báo.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `query(String sql, RowMapper<T> rowMapper, Object... args)` | `List<T>` |

#### KioskTokenService

Nguồn: [`KioskTokenService`](../backend/src/main/java/com/scentstation/security/KioskTokenService.java).

| Phạm vi | Kiểu Java | Thuộc tính |
|---|---|---|
| - | `String` | `secret` |

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `verify(String token, Long orderId)` | `boolean` |
| + | `issue(Long orderId)` | `String` |

#### LocationMapper

Nguồn: [`LocationMapper`](../backend/src/main/java/com/scentstation/mapper/LocationMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toResponse(Location l)` | `LocationResponse` |

#### LocationRepository

Nguồn: [`LocationRepository`](../backend/src/main/java/com/scentstation/repository/LocationRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `search(Long tenantId, String status, String name)` | `List<Location>` |
| + | `findByIdAndTenantId(Long id, Long tenantId)` | `Optional<Location>` |
| + | `countMachinesByLocationId(Long locationId)` | `long` |

#### MachineMapper

Nguồn: [`MachineMapper`](../backend/src/main/java/com/scentstation/mapper/MachineMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toResponse(Machine machine)` | `MachineResponse` |

#### MachineRepository

Nguồn: [`MachineRepository`](../backend/src/main/java/com/scentstation/repository/MachineRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `search(Long tenantId, String connectionStatus, String operationalStatus, Long locationId)` | `List<Machine>` |
| + | `findWithLocationById(Long id)` | `Optional<Machine>` |
| + | `findWithLocationByIdAndTenantId(Long id, Long tenantId)` | `Optional<Machine>` |
| + | `findByIdForUpdate(Long id)` | `Optional<Machine>` |
| + | `existsByMachineCode(String machineCode)` | `boolean` |
| + | `existsByMachineCodeAndIdNot(String machineCode, Long id)` | `boolean` |
| + | `existsBySerialNumber(String serialNumber)` | `boolean` |
| + | `existsBySerialNumberAndIdNot(String serialNumber, Long id)` | `boolean` |
| + | `existsByDeviceIdentity(String deviceIdentity)` | `boolean` |
| + | `existsByDeviceIdentityAndIdNot(String deviceIdentity, Long id)` | `boolean` |

#### MachineSlotMapper

Nguồn: [`MachineSlotMapper`](../backend/src/main/java/com/scentstation/mapper/MachineSlotMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toResponse(MachineSlot slot)` | `MachineSlotResponse` |

#### MachineSlotRepository

Nguồn: [`MachineSlotRepository`](../backend/src/main/java/com/scentstation/repository/MachineSlotRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findAllByMachine_IdOrderBySlotNumber(Long machineId)` | `List<MachineSlot>` |
| + | `findById(Long id)` | `Optional<MachineSlot>` |
| + | `findByIdForUpdate(Long id)` | `Optional<MachineSlot>` |
| + | `findStockAlertCandidates()` | `List<Object[]>` |
| + | `existsByMachine_IdAndSlotNumber(Long machineId, Integer slotNumber)` | `boolean` |
| + | `existsByMachine_IdAndSlotNumberAndIdNot(Long machineId, Integer slotNumber, Long id)` | `boolean` |

#### MaintenanceLogRepository

Nguồn: [`MaintenanceLogRepository`](../backend/src/main/java/com/scentstation/repository/MaintenanceLogRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findScopedHistory(Long ticketId, Long tenantId, Long actor, Pageable pageable)` | `Page<MaintenanceLog>` |
| + | `findFirstByTicketIdAndActionOrderByCreatedAtDescIdDesc(Long ticketId, String action)` | `Optional<MaintenanceLog>` |

#### MaintenanceTicketRepository

Nguồn: [`MaintenanceTicketRepository`](../backend/src/main/java/com/scentstation/repository/MaintenanceTicketRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findFirstByTenantIdAndMachineIdAndTitleAndStatusNotOrderByIdDesc(Long tenantId, Long machineId, String title, com.scentstation.entity.MaintenanceTicketStatus status)` | `Optional<MaintenanceTicket>` |
| + | `findByIdAndTenantId(Long id, Long tenantId)` | `Optional<MaintenanceTicket>` |
| + | `findByIdAndTenantIdAndAssignedToUserId(Long id, Long tenantId, Long assignedToUserId)` | `Optional<MaintenanceTicket>` |
| + | `lockForManager(Long id, Long tenantId)` | `Optional<MaintenanceTicket>` |
| + | `lockForTechnician(Long id, Long tenantId, Long actor)` | `Optional<MaintenanceTicket>` |

#### MockPaymentProvider

Nguồn: [`MockPaymentProvider`](../backend/src/main/java/com/scentstation/payment/MockPaymentProvider.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `name()` | `String` |
| + | `verify(MockPaymentCallbackRequest request)` | `PaymentNotice` |

#### MonitoringLockRepository

Nguồn: [`MonitoringLockRepository`](../backend/src/main/java/com/scentstation/repository/MonitoringLockRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findByIdForUpdate(Long id)` | `Optional<Machine>` |
| + | `findOnlineMachineIdsTimedOut(LocalDateTime cutoff)` | `List<Long>` |
| + | `findByTenantId(Long tenantId)` | `List<Machine>` |
| + | `findByIdAndTenantId(Long id, Long tenantId)` | `Optional<Machine>` |

#### MonitoringMapper

Nguồn: [`MonitoringMapper`](../backend/src/main/java/com/scentstation/mapper/MonitoringMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toAlertResponse(Alert alert)` | `AlertResponse` |
| + | `toSensorReadingResponse(SensorReading reading)` | `SensorReadingResponse` |
| + | `toDeviceEventResponse(DeviceEvent event)` | `DeviceEventResponse` |

#### ObjectProvider

API thư viện — các phương thức tham chiếu tiêu biểu, không phải mã nguồn do nhóm khai báo.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `getIfAvailable()` | `T` |

#### OrderMapper

Nguồn: [`OrderMapper`](../backend/src/main/java/com/scentstation/mapper/OrderMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toResponse(Order order)` | `OrderResponse` |
| + | `toKioskResponse(Order order, String accessToken)` | `CreateOrderResponse` |
| + | `toSnapshot(Order order)` | `OrderSnapshot` |

#### OrderRepository

Nguồn: [`OrderRepository`](../backend/src/main/java/com/scentstation/repository/OrderRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findReconciliationCandidate(Long id)` | `Optional<ReconciliationCandidate>` |
| + | `findByIdForUpdate(Long id)` | `Optional<Order>` |
| + | `search(Long tenantId, Long machineId, String status)` | `List<Order>` |
| + | `findByIdAndTenantId(Long id, Long tenantId)` | `Optional<Order>` |
| + | `findByStatusAndExpiresAtBefore(String status, LocalDateTime now)` | `List<Order>` |
| + | `countActiveOrdersBySlotId(Long slotId, LocalDateTime now)` | `long` |
| + | `findStalledOrdersWithoutCommand(LocalDateTime cutoff, Pageable pageable)` | `List<Order>` |
| + | `searchEnrichedOrders(Long tenantId, Long machineId, String status, Long orderId)` | `List<OrderResponse>` |

#### PasswordEncoder

API thư viện — các phương thức tham chiếu tiêu biểu, không phải mã nguồn do nhóm khai báo.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `encode(CharSequence rawPassword)` | `String` |
| + | `matches(CharSequence rawPassword, String encodedPassword)` | `boolean` |

#### PaymentMapper

Nguồn: [`PaymentMapper`](../backend/src/main/java/com/scentstation/mapper/PaymentMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toResponse(Payment payment)` | `PaymentResponse` |
| + | `toView(Payment payment)` | `PaymentView` |

#### PaymentRepository

Nguồn: [`PaymentRepository`](../backend/src/main/java/com/scentstation/repository/PaymentRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findById(Long id)` | `Optional<Payment>` |
| + | `findByPaymentRef(String paymentRef)` | `Optional<Payment>` |
| + | `findByPaymentRefForUpdate(String paymentRef)` | `Optional<Payment>` |
| + | `findByGatewayTransactionId(String gatewayTransactionId)` | `Optional<Payment>` |
| + | `findFirstByOrder_IdAndStatusOrderByCreatedAtDesc(Long orderId, PaymentStatus status)` | `Optional<Payment>` |
| + | `findByOrder_IdOrderByCreatedAtDesc(Long orderId)` | `List<Payment>` |
| + | `findAllByOrder_TenantIdOrderByCreatedAtDesc(Long tenantId)` | `List<Payment>` |
| + | `findAllByOrderByCreatedAtDesc()` | `List<Payment>` |

#### ProductMapper

Nguồn: [`ProductMapper`](../backend/src/main/java/com/scentstation/mapper/ProductMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toResponse(Product p)` | `ProductResponse` |

#### ProductRepository

Nguồn: [`ProductRepository`](../backend/src/main/java/com/scentstation/repository/ProductRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `search(Long tenantId, String status, String name)` | `List<Product>` |
| + | `findByIdAndTenantId(Long id, Long tenantId)` | `Optional<Product>` |
| + | `existsByTenantIdAndSku(Long tenantId, String sku)` | `boolean` |
| + | `countMachineSlotsByProductId(Long productId)` | `long` |
| + | `hasOrderHistory(Long productId)` | `boolean` |

#### RefillRepository

Nguồn: [`RefillRepository`](../backend/src/main/java/com/scentstation/repository/RefillRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findById(Long id)` | `Optional<Refill>` |
| + | `findBySlot_IdOrderByRefilledAtDescIdDesc(Long slotId, Pageable pageable)` | `List<Refill>` |

#### RoleRepository

Nguồn: [`RoleRepository`](../backend/src/main/java/com/scentstation/repository/RoleRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findByCode(String code)` | `Optional<Role>` |
| + | `existsByCode(String code)` | `boolean` |

#### SecretKey

API thư viện — các phương thức tham chiếu tiêu biểu, không phải mã nguồn do nhóm khai báo.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `getAlgorithm()` | `String` |
| + | `getFormat()` | `String` |
| + | `getEncoded()` | `byte[]` |

#### SensorReadingRepository

Nguồn: [`SensorReadingRepository`](../backend/src/main/java/com/scentstation/repository/SensorReadingRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findLatestVolume(Long machineId, Long slotId, Pageable pageable)` | `List<SensorReading>` |
| + | `findByTenantIdAndMachineIdOrderByRecordedAtDesc(Long tenantId, Long machineId, Pageable pageable)` | `Page<SensorReading>` |

#### StalledOrderRecoveryService

Nguồn: [`StalledOrderRecoveryService`](../backend/src/main/java/com/scentstation/service/StalledOrderRecoveryService.java).

| Phạm vi | Kiểu Java | Thuộc tính |
|---|---|---|
| - | `OrderRepository` | `orders` |
| - | `DispenseCommandRepository` | `commands` |

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `recover(Long id, LocalDateTime cutoff)` | `boolean` |

#### TenantMapper

Nguồn: [`TenantMapper`](../backend/src/main/java/com/scentstation/mapper/TenantMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toResponse(Tenant tenant)` | `TenantResponse` |

#### TenantRepository

Nguồn: [`TenantRepository`](../backend/src/main/java/com/scentstation/repository/TenantRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findByCode(String code)` | `Optional<Tenant>` |
| + | `existsByCode(String code)` | `boolean` |
| + | `existsByCodeAndIdNot(String code, Long id)` | `boolean` |

#### UserMapper

Nguồn: [`UserMapper`](../backend/src/main/java/com/scentstation/mapper/UserMapper.java).

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `toResponse(User user)` | `UserResponse` |

#### UserRepository

Nguồn: [`UserRepository`](../backend/src/main/java/com/scentstation/repository/UserRepository.java).

Interface: không có thuộc tính instance. Các phương thức kế thừa không liệt kê đầy đủ ở đây.

| Phạm vi | Phương thức | Kiểu trả về |
|---|---|---|
| + | `findByUsername(String username)` | `Optional<User>` |
| + | `findByEmail(String email)` | `Optional<User>` |
| + | `existsByUsername(String username)` | `boolean` |
| + | `existsByEmail(String email)` | `boolean` |
| + | `existsByEmailAndIdNot(String email, Long id)` | `boolean` |
| + | `findAll()` | `List<User>` |
| + | `findById(Long id)` | `Optional<User>` |
| + | `findAllByTenant_Id(Long tenantId)` | `List<User>` |
| + | `findByIdAndTenant_Id(Long id, Long tenantId)` | `Optional<User>` |
| + | `findActiveTechniciansByTenantId(Long tenantId)` | `List<User>` |
| + | `findByIdForUpdate(Long id)` | `Optional<User>` |

