# TÀI LIỆU THIẾT KẾ CHI TIẾT — SCENTSTATION

| Thuộc tính | Giá trị |
|---|---|
| Phiên bản | 2.0 — 12/12/2026 |
| Cơ sở | ScentStation-Final-Source.zip; baseline 85d0d67 theo lịch sử nhóm |
| Trạng thái | Bản bàn giao chờ review |

## 1. Phạm vi và quy ước

Tài liệu mô tả thiết kế hiện hành, không đặc tả phần cứng thật hay gateway thật chưa nghiệm thu. Đọc cùng [SRS](software-requirement-specifications.md), [API](api-documentation.md), [database](database-design.md). Các chữ ký được trích tự động từ khai báo Java; không phải Javadoc đầy đủ.

## 2. Cấu trúc package


### `common`

- [`ApiResponse`](../backend/src/main/java/com/scentstation/common/response/ApiResponse.java)
- [`CurrentUserPrincipal`](../backend/src/main/java/com/scentstation/common/security/CurrentUserPrincipal.java)
- [`CurrentUserService`](../backend/src/main/java/com/scentstation/common/security/CurrentUserService.java)


### `config`

- [`MqttClientConfiguration`](../backend/src/main/java/com/scentstation/config/MqttClientConfiguration.java)
- [`MqttConfig`](../backend/src/main/java/com/scentstation/config/MqttConfig.java)
- [`PasswordEncoderConfig`](../backend/src/main/java/com/scentstation/config/PasswordEncoderConfig.java)
- [`SecurityConfig`](../backend/src/main/java/com/scentstation/config/SecurityConfig.java)
- [`TimeConfig`](../backend/src/main/java/com/scentstation/config/TimeConfig.java)


### `contract`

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


### `controller`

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


### `dto`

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


### `entity`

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


### `exception`

- [`GlobalExceptionHandler`](../backend/src/main/java/com/scentstation/exception/GlobalExceptionHandler.java)
- [`ResourceConflictException`](../backend/src/main/java/com/scentstation/exception/ResourceConflictException.java)
- [`ResourceNotFoundException`](../backend/src/main/java/com/scentstation/exception/ResourceNotFoundException.java)


### `filter`

- [`JwtAuthenticationFilter`](../backend/src/main/java/com/scentstation/filter/JwtAuthenticationFilter.java)


### `mapper`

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


### `mqtt`

- [`DisabledMqttGateway`](../backend/src/main/java/com/scentstation/mqtt/DisabledMqttGateway.java)
- [`DispenseMqttPublisher`](../backend/src/main/java/com/scentstation/mqtt/DispenseMqttPublisher.java)
- [`MqttEventSubscriber`](../backend/src/main/java/com/scentstation/mqtt/MqttEventSubscriber.java)
- [`MqttGateway`](../backend/src/main/java/com/scentstation/mqtt/MqttGateway.java)
- [`MqttMessageRouter`](../backend/src/main/java/com/scentstation/mqtt/MqttMessageRouter.java)
- [`MqttProperties`](../backend/src/main/java/com/scentstation/mqtt/MqttProperties.java)
- [`MqttSubscriber`](../backend/src/main/java/com/scentstation/mqtt/MqttSubscriber.java)


### `payment`

- [`MockPaymentProvider`](../backend/src/main/java/com/scentstation/payment/MockPaymentProvider.java)
- [`PaymentProvider`](../backend/src/main/java/com/scentstation/payment/PaymentProvider.java)


### `repository`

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


### `scheduler`

- [`HeartbeatMonitor`](../backend/src/main/java/com/scentstation/scheduler/HeartbeatMonitor.java)
- [`InventoryAlertEventHandler`](../backend/src/main/java/com/scentstation/scheduler/InventoryAlertEventHandler.java)
- [`MonitoringEventHandler`](../backend/src/main/java/com/scentstation/scheduler/MonitoringEventHandler.java)
- [`StockAlertJob`](../backend/src/main/java/com/scentstation/scheduler/StockAlertJob.java)


### `security`

- [`KioskTokenService`](../backend/src/main/java/com/scentstation/security/KioskTokenService.java)


### `service`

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

#### AuthController

Nguồn: [`AuthController`](../backend/src/main/java/com/scentstation/controller/AuthController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `AuthService` | `authService` |
| `ProfileService` | `profileService` |
| `PasswordService` | `passwordService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request)`
- `ResponseEntity<ApiResponse<ProfileResponse>> getMyProfile()`
- `ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request)`

#### AuthorizationTestController

Nguồn: [`AuthorizationTestController`](../backend/src/main/java/com/scentstation/controller/AuthorizationTestController.java).

**Giao diện phương thức khai báo:**

- `String brandAdminOnly()`
- `String technicianOnly()`
- `String platformAdminOnly()`

#### UserController

Nguồn: [`UserController`](../backend/src/main/java/com/scentstation/controller/UserController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `UserService` | `userService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<List<UserResponse>> getAllUsers()`
- `ResponseEntity<UserResponse> getUserById(@PathVariable Long id)`
- `ResponseEntity<UserResponse> updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request)`
- `ResponseEntity<UserResponse> updateUserStatus(@PathVariable Long id, @RequestParam String status)`
- `ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request)`
- `ResponseEntity<ApiResponse<Void>> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request)`

#### AuthService

Nguồn: [`AuthService`](../backend/src/main/java/com/scentstation/service/AuthService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `UserRepository` | `userRepository` |
| `PasswordEncoder` | `passwordEncoder` |
| `JwtService` | `jwtService` |

**Giao diện phương thức khai báo:**

- `AuthResponse login(LoginRequest request)`

```mermaid
classDiagram
class AuthService
AuthService ..> UserRepository
AuthService ..> PasswordEncoder
AuthService ..> JwtService
```

#### JwtService

Nguồn: [`JwtService`](../backend/src/main/java/com/scentstation/service/JwtService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `SecretKey` | `secretKey` |
| `long` | `expiration` |

**Giao diện phương thức khai báo:**

- `String generateToken(String username, Map<String, Object> claims)`
- `String extractUsername(String token)`
- `Long extractUserId(String token)`
- `Long extractTenantId(String token)`
- `String extractTenantCode(String token)`
- `String extractFullName(String token)`
- `List<String> extractRoles(String token)`
- `<T> T extractClaim(String token, Function<Claims, T> claimsResolver)`
- `boolean isTokenExpired(String token)`
- `boolean isTokenValid(String token, String username)`
- `Long extractTokenVersion(String token)`

```mermaid
classDiagram
class JwtService
JwtService ..> SecretKey
JwtService ..> long
```

#### PasswordService

Nguồn: [`PasswordService`](../backend/src/main/java/com/scentstation/service/PasswordService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `UserRepository` | `userRepository` |
| `PasswordEncoder` | `passwordEncoder` |
| `CurrentUserService` | `currentUserService` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `void changePassword(ChangePasswordRequest request)`
- `void resetPassword(Long userId, ResetPasswordRequest request)`

```mermaid
classDiagram
class PasswordService
PasswordService ..> UserRepository
PasswordService ..> PasswordEncoder
PasswordService ..> CurrentUserService
PasswordService ..> AuditLogService
```

#### ProfileService

Nguồn: [`ProfileService`](../backend/src/main/java/com/scentstation/service/ProfileService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `UserRepository` | `userRepository` |
| `CurrentUserService` | `currentUserService` |

**Giao diện phương thức khai báo:**

- `ProfileResponse getMyProfile()`

```mermaid
classDiagram
class ProfileService
ProfileService ..> UserRepository
ProfileService ..> CurrentUserService
```

#### UserService

Nguồn: [`UserService`](../backend/src/main/java/com/scentstation/service/UserService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `UserRepository` | `userRepository` |
| `UserMapper` | `userMapper` |
| `CurrentUserService` | `currentUserService` |
| `TenantRepository` | `tenantRepository` |
| `RoleRepository` | `roleRepository` |
| `PasswordEncoder` | `passwordEncoder` |
| `PasswordService` | `passwordService` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `void resetPassword(Long userId, ResetPasswordRequest request)`
- `List<UserResponse> getAllUsers()`
- `UserResponse getUserById(Long userId)`
- `UserResponse updateUser(Long userId, UpdateUserRequest request)`
- `UserResponse updateUserStatus(Long userId, String status)`
- `UserResponse createUser(CreateUserRequest request)`

```mermaid
classDiagram
class UserService
UserService ..> UserRepository
UserService ..> UserMapper
UserService ..> CurrentUserService
UserService ..> TenantRepository
UserService ..> RoleRepository
UserService ..> PasswordEncoder
UserService ..> PasswordService
UserService ..> AuditLogService
```


### 3.2 Quản trị thương hiệu

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Platform Super Admin; Brand Admin trong phạm vi được cấp |
| Input | Thông tin thương hiệu, tài khoản, role |
| Output | Bản ghi tenant/user và trạng thái |
| Luồng | Chọn phạm vi; kiểm tra dữ liệu; lưu; tải lại danh sách |
| Ngoại lệ | Trùng mã hoặc tài khoản, tenant ngoài phạm vi: từ chối |
| Quy tắc | Tenant là ranh giới dữ liệu; không cấp quyền platform tùy ý. |

#### TenantController

Nguồn: [`TenantController`](../backend/src/main/java/com/scentstation/controller/TenantController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `TenantService` | `tenantService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<List<TenantResponse>> getAllTenants()`
- `ResponseEntity<TenantResponse> getTenantById(@PathVariable Long id)`
- `ResponseEntity<TenantResponse> updateTenant(@PathVariable Long id, @Valid @RequestBody UpdateTenantRequest request)`
- `ResponseEntity<TenantResponse> createTenant(@Valid @RequestBody CreateTenantRequest request)`

#### UserController

Nguồn: [`UserController`](../backend/src/main/java/com/scentstation/controller/UserController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `UserService` | `userService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<List<UserResponse>> getAllUsers()`
- `ResponseEntity<UserResponse> getUserById(@PathVariable Long id)`
- `ResponseEntity<UserResponse> updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request)`
- `ResponseEntity<UserResponse> updateUserStatus(@PathVariable Long id, @RequestParam String status)`
- `ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request)`
- `ResponseEntity<ApiResponse<Void>> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request)`

#### TenantService

Nguồn: [`TenantService`](../backend/src/main/java/com/scentstation/service/TenantService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `TenantRepository` | `tenantRepository` |
| `TenantMapper` | `tenantMapper` |
| `CurrentUserService` | `currentUserService` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `List<TenantResponse> getAllTenants()`
- `TenantResponse getTenantById(Long id)`
- `TenantResponse updateTenant(Long id, UpdateTenantRequest request)`
- `void validateTenantCode(String code)`
- `TenantResponse createTenant(CreateTenantRequest request)`

```mermaid
classDiagram
class TenantService
TenantService ..> TenantRepository
TenantService ..> TenantMapper
TenantService ..> CurrentUserService
TenantService ..> AuditLogService
```

#### UserService

Nguồn: [`UserService`](../backend/src/main/java/com/scentstation/service/UserService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `UserRepository` | `userRepository` |
| `UserMapper` | `userMapper` |
| `CurrentUserService` | `currentUserService` |
| `TenantRepository` | `tenantRepository` |
| `RoleRepository` | `roleRepository` |
| `PasswordEncoder` | `passwordEncoder` |
| `PasswordService` | `passwordService` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `void resetPassword(Long userId, ResetPasswordRequest request)`
- `List<UserResponse> getAllUsers()`
- `UserResponse getUserById(Long userId)`
- `UserResponse updateUser(Long userId, UpdateUserRequest request)`
- `UserResponse updateUserStatus(Long userId, String status)`
- `UserResponse createUser(CreateUserRequest request)`

```mermaid
classDiagram
class UserService
UserService ..> UserRepository
UserService ..> UserMapper
UserService ..> CurrentUserService
UserService ..> TenantRepository
UserService ..> RoleRepository
UserService ..> PasswordEncoder
UserService ..> PasswordService
UserService ..> AuditLogService
```


### 3.3 Danh mục và thiết bị

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Quản trị có quyền; Ops theo phạm vi API |
| Input | Địa điểm, SKU, giá, lượng mỗi lượt, máy, khe và sản phẩm |
| Output | Danh mục đã lưu; trạng thái máy/khe |
| Luồng | Kiểm tra liên kết tenant; xác thực giá và dung tích; lưu cấu hình; kiểm tra danh sách |
| Ngoại lệ | Sản phẩm/địa điểm đang dùng hoặc dữ liệu không hợp lệ: từ chối thao tác không an toàn |
| Quy tắc | Số khe hiển thị khác khóa chính slot ID; không dùng trạng thái vận hành thay heartbeat. |

#### LocationController

Nguồn: [`LocationController`](../backend/src/main/java/com/scentstation/controller/LocationController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `LocationService` | `service` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<List<LocationResponse>> getAll(@RequestParam(required = false) @Pattern(regexp = "ACTIVE|INACTIVE", message = "status must be ACTIVE or INACTIVE") String status, @RequestParam(required = false) String name, @RequestParam(required = false) Long tenantId)`
- `ResponseEntity<LocationResponse> getById(@PathVariable Long id)`
- `ResponseEntity<LocationResponse> create(@Valid @RequestBody CreateLocationRequest request)`
- `ResponseEntity<LocationResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateLocationRequest request)`
- `ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id)`

#### MachineController

Nguồn: [`MachineController`](../backend/src/main/java/com/scentstation/controller/MachineController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MachineService` | `machineService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<List<MachineResponse>> getAllMachines(@RequestParam(required = false) String connectionStatus, @RequestParam(required = false) String operationalStatus, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long tenantId)`
- `ResponseEntity<MachineResponse> getMachineById(@PathVariable Long id)`
- `ResponseEntity<MachineResponse> createMachine(@Valid @RequestBody CreateMachineRequest request)`
- `ResponseEntity<MachineResponse> updateMachine(@PathVariable Long id, @Valid @RequestBody UpdateMachineRequest request)`
- `ResponseEntity<ApiResponse<Void>> deleteMachine(@PathVariable Long id)`
- `ResponseEntity<MachineResponse> updateOperationalStatus(@PathVariable Long id, @RequestParam String status)`
- `ResponseEntity<MachineResponse> updateConnectionStatus(@PathVariable Long id, @RequestParam String status)`

#### MachineSlotController

Nguồn: [`MachineSlotController`](../backend/src/main/java/com/scentstation/controller/MachineSlotController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MachineSlotService` | `machineSlotService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<MachineSlotListResponse> getSlotsByMachine(@PathVariable Long machineId)`
- `ResponseEntity<MachineSlotResponse> getSlot(@PathVariable Long id)`
- `ResponseEntity<MachineSlotResponse> createSlot(@PathVariable Long machineId, @Valid @RequestBody CreateMachineSlotRequest request)`
- `ResponseEntity<MachineSlotResponse> updateSlot(@PathVariable Long id, @Valid @RequestBody UpdateMachineSlotRequest request)`
- `ResponseEntity<MachineSlotResponse> updateSlotStatus(@PathVariable Long id, @Valid @RequestBody UpdateMachineSlotStatusRequest request)`
- `ResponseEntity<MachineSlotResponse> disableSlot(@PathVariable Long id)`

#### ProductController

Nguồn: [`ProductController`](../backend/src/main/java/com/scentstation/controller/ProductController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `ProductService` | `service` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<List<ProductResponse>> getAll(@RequestParam(required = false) @Pattern(regexp = "ACTIVE|INACTIVE", message = "status must be ACTIVE or INACTIVE") String status, @RequestParam(required = false) String name, @RequestParam(required = false) Long tenantId)`
- `ResponseEntity<ProductResponse> getById(@PathVariable Long id)`
- `ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request)`
- `ResponseEntity<ProductResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest request)`
- `ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id)`

#### LocationService

Nguồn: [`LocationService`](../backend/src/main/java/com/scentstation/service/LocationService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `LocationRepository` | `locations` |
| `TenantRepository` | `tenants` |
| `LocationMapper` | `mapper` |
| `CurrentUserService` | `currentUsers` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `List<LocationResponse> getAll(String status, String name, Long requestedTenantId)`
- `LocationResponse getById(Long id)`
- `LocationResponse create(CreateLocationRequest request)`
- `LocationResponse update(Long id, UpdateLocationRequest request)`
- `void delete(Long id)`

```mermaid
classDiagram
class LocationService
LocationService ..> LocationRepository
LocationService ..> TenantRepository
LocationService ..> LocationMapper
LocationService ..> CurrentUserService
LocationService ..> AuditLogService
```

#### MachineService

Nguồn: [`MachineService`](../backend/src/main/java/com/scentstation/service/MachineService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MachineRepository` | `machineRepository` |
| `LocationRepository` | `locationRepository` |
| `TenantRepository` | `tenantRepository` |
| `MachineMapper` | `machineMapper` |
| `CurrentUserService` | `currentUserService` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `List<MachineResponse> getAll(String connectionStatus, String operationalStatus, Long locationId, Long requestedTenantId)`
- `MachineResponse getById(Long id)`
- `MachineResponse create(CreateMachineRequest request)`
- `MachineResponse update(Long id, UpdateMachineRequest request)`
- `void delete(Long id)`
- `MachineResponse updateOperationalStatus(Long id, String status)`
- `MachineResponse updateConnectionStatus(Long id, String status)`

```mermaid
classDiagram
class MachineService
MachineService ..> MachineRepository
MachineService ..> LocationRepository
MachineService ..> TenantRepository
MachineService ..> MachineMapper
MachineService ..> CurrentUserService
MachineService ..> AuditLogService
```

#### MachineSlotService

Nguồn: [`MachineSlotService`](../backend/src/main/java/com/scentstation/service/MachineSlotService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MachineRepository` | `machineRepository` |
| `ProductRepository` | `productRepository` |
| `MachineSlotRepository` | `machineSlotRepository` |
| `InventoryTransactionRepository` | `inventoryTransactionRepository` |
| `MachineSlotMapper` | `machineSlotMapper` |
| `CurrentUserService` | `currentUserService` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `MachineSlotListResponse getSlotsByMachine(Long machineId)`
- `MachineSlotResponse getSlot(Long id)`
- `MachineSlotResponse createSlot(Long machineId, CreateMachineSlotRequest request)`
- `MachineSlotResponse updateSlot(Long id, UpdateMachineSlotRequest request)`
- `MachineSlotResponse updateSlotStatus(Long id, String requestedStatus)`
- `MachineSlotResponse disableSlot(Long id)`

```mermaid
classDiagram
class MachineSlotService
MachineSlotService ..> MachineRepository
MachineSlotService ..> ProductRepository
MachineSlotService ..> MachineSlotRepository
MachineSlotService ..> InventoryTransactionRepository
MachineSlotService ..> MachineSlotMapper
MachineSlotService ..> CurrentUserService
MachineSlotService ..> AuditLogService
```

#### ProductService

Nguồn: [`ProductService`](../backend/src/main/java/com/scentstation/service/ProductService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `ProductRepository` | `products` |
| `TenantRepository` | `tenants` |
| `ProductMapper` | `mapper` |
| `CurrentUserService` | `currentUsers` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `List<ProductResponse> getAll(String status, String name, Long requestedTenantId)`
- `ProductResponse getById(Long id)`
- `ProductResponse create(CreateProductRequest request)`
- `ProductResponse update(Long id, UpdateProductRequest request)`
- `void delete(Long id)`

```mermaid
classDiagram
class ProductService
ProductService ..> ProductRepository
ProductService ..> TenantRepository
ProductService ..> ProductMapper
ProductService ..> CurrentUserService
ProductService ..> AuditLogService
```


### 3.4 Kiosk catalog

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Khách kiosk |
| Input | Machine ID, khe lựa chọn |
| Output | Danh sách giá, lượng xịt, khả dụng |
| Luồng | Tải catalog; chọn sản phẩm; kiểm tra trạng thái; hiển thị giá từ server |
| Ngoại lệ | Máy offline hoặc khe hết/khóa: chặn mua |
| Quy tắc | Không tin giá từ client; không dùng mock catalog thay backend. |

#### KioskController

Nguồn: [`KioskController`](../backend/src/main/java/com/scentstation/controller/KioskController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `KioskCatalogService` | `kioskCatalogService` |
| `OrderService` | `orderService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<ApiResponse<List<KioskProductResponse>>> getAvailableProducts(@PathVariable Long machineId)`
- `ApiResponse<List<KioskProductResponse>> getCatalog(@PathVariable Long machineId)`
- `ResponseEntity<ApiResponse<CreateOrderResponse>> createOrder(@Valid @RequestBody CreateOrderRequest request)`
- `ResponseEntity<ApiResponse<CreateOrderResponse>> getKioskOrder(@PathVariable Long orderId, @RequestHeader( value = "X-Order-Token", required = false ) String orderToken)`

#### KioskCatalogService

Nguồn: [`KioskCatalogService`](../backend/src/main/java/com/scentstation/service/KioskCatalogService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MachineRepository` | `machineRepository` |
| `MachineSlotRepository` | `machineSlotRepository` |
| `InventoryPort` | `inventoryPort` |
| `OrderRepository` | `orderRepository` |

**Giao diện phương thức khai báo:**

- `List<KioskProductResponse> getAvailableProducts(Long machineId)`
- `List<KioskProductResponse> getCatalog(Long machineId)`

```mermaid
classDiagram
class KioskCatalogService
KioskCatalogService ..> MachineRepository
KioskCatalogService ..> MachineSlotRepository
KioskCatalogService ..> InventoryPort
KioskCatalogService ..> OrderRepository
```


### 3.5 Tạo đơn và hết hạn

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Khách kiosk; quản lý xem đơn |
| Input | Machine ID, slot ID, token đơn khi truy vấn |
| Output | Đơn hàng và thời hạn thanh toán |
| Luồng | Kiểm tra khe; tạo đơn; trả token; poll đến trạng thái kết thúc |
| Ngoại lệ | Đơn cạnh tranh, thiếu tồn kho, hết hạn: từ chối hoặc hiển thị trạng thái thích hợp |
| Quy tắc | Không phát lệnh xịt cho đơn chưa được xác nhận thanh toán. |

#### OrderController

Nguồn: [`OrderController`](../backend/src/main/java/com/scentstation/controller/OrderController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderService` | `orderService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<ApiResponse<List<OrderResponse>>> getOrders(@RequestParam(required = false) Long machineId, @RequestParam(required = false) String status)`
- `ResponseEntity<ApiResponse<OrderResponse>> getOrder(@PathVariable Long id)`

#### OrderEventHandler

Nguồn: [`OrderEventHandler`](../backend/src/main/java/com/scentstation/service/OrderEventHandler.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderService` | `orderService` |

**Giao diện phương thức khai báo:**

- `void onPaymentNotice(PaymentNotice notice)`
- `void onDispenseResult(DispenseResultEvent event)`

```mermaid
classDiagram
class OrderEventHandler
OrderEventHandler ..> OrderService
```

#### OrderExpiryJob

Nguồn: [`OrderExpiryJob`](../backend/src/main/java/com/scentstation/service/OrderExpiryJob.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderService` | `orderService` |

**Giao diện phương thức khai báo:**

- `void expireOrders()`

```mermaid
classDiagram
class OrderExpiryJob
OrderExpiryJob ..> OrderService
```

#### OrderIncidentClassifier

Nguồn: [`OrderIncidentClassifier`](../backend/src/main/java/com/scentstation/service/OrderIncidentClassifier.java).

**Giao diện phương thức khai báo:**

- `record Incident(Code code, Team team, boolean canSynchronize, Long executionId)`
- `Incident classify(OrderResponse order, CommandContext context, List<PaymentEvidence> ledger)`

#### OrderReconciliationService

Nguồn: [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderRepository` | `orders` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `DispenseCommandRepository` | `commands` |
| `DispenseExecutionRepository` | `executions` |
| `PaymentRepository` | `payments` |
| `DispenseReconciliationService` | `dispense` |
| `AuditLogService` | `audit` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `Result reconcile(Long orderId, OrderReconciliationRequest request)`
- `record Result(Long orderId, String status, boolean orderChanged, boolean inventoryChanged, String disposition)`

```mermaid
classDiagram
class OrderReconciliationService
OrderReconciliationService ..> OrderRepository
OrderReconciliationService ..> MachineRepository
OrderReconciliationService ..> MachineSlotRepository
OrderReconciliationService ..> DispenseCommandRepository
OrderReconciliationService ..> DispenseExecutionRepository
OrderReconciliationService ..> PaymentRepository
OrderReconciliationService ..> DispenseReconciliationService
OrderReconciliationService ..> AuditLogService
OrderReconciliationService ..> CurrentUserService
```

#### OrderRecoveryJob

Nguồn: [`OrderRecoveryJob`](../backend/src/main/java/com/scentstation/service/OrderRecoveryJob.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderRepository` | `orderRepository` |
| `StalledOrderRecoveryService` | `recovery` |

**Giao diện phương thức khai báo:**

- `void detectStalledOrders()`

```mermaid
classDiagram
class OrderRecoveryJob
OrderRecoveryJob ..> OrderRepository
OrderRecoveryJob ..> StalledOrderRecoveryService
```

#### OrderService

Nguồn: [`OrderService`](../backend/src/main/java/com/scentstation/service/OrderService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderRepository` | `orderRepository` |
| `MachineRepository` | `machineRepository` |
| `MachineSlotRepository` | `machineSlotRepository` |
| `OrderMapper` | `orderMapper` |
| `KioskTokenService` | `kioskTokenService` |
| `CurrentUserService` | `currentUserService` |
| `DispensePort` | `dispensePort` |
| `InventoryPort` | `inventoryPort` |
| `long` | `orderExpiryMinutes` |

**Giao diện phương thức khai báo:**

- `Optional<OrderSnapshot> findOrderById(Long orderId)`
- `OrderSnapshot getOrderById(Long orderId)`
- `boolean existsById(Long orderId)`
- `CreateOrderResponse createOrder(CreateOrderRequest request)`
- `CreateOrderResponse getKioskOrder(Long orderId, String orderToken)`
- `List<OrderResponse> getOrders(Long machineId, String status)`
- `OrderResponse getOrder(Long orderId)`
- `Optional<DispenseDispatchPlan> processPaymentResult(PaymentResultEvent event)`
- `void dispatchToIoT(DispenseDispatchPlan plan)`
- `void markDispenseDispatchFailed(Long orderId)`
- `void processDispenseResult(DispenseResultEvent event)`
- `int expirePendingOrders(LocalDateTime now)`
- `record DispenseDispatchPlan(OrderSnapshot orderSnapshot, BigDecimal volumeMl)`

```mermaid
classDiagram
class OrderService
OrderService ..> OrderRepository
OrderService ..> MachineRepository
OrderService ..> MachineSlotRepository
OrderService ..> OrderMapper
OrderService ..> KioskTokenService
OrderService ..> CurrentUserService
OrderService ..> DispensePort
OrderService ..> InventoryPort
OrderService ..> long
```


### 3.6 Thanh toán mô phỏng

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Khách kiosk; quản lý theo RBAC |
| Input | Đơn, token, dữ liệu thanh toán demo |
| Output | Payment và trạng thái đơn |
| Luồng | Xác thực phiên và cấu hình demo; xử lý giao dịch; cập nhật trạng thái; theo dõi lệnh |
| Ngoại lệ | Sai token, callback trùng, hết hạn hoặc sai số tiền: xử lý theo guard |
| Quy tắc | Không chuyển tiền thật; không tính giao dịch mock là doanh thu thật. |

#### MockPaymentController

Nguồn: [`MockPaymentController`](../backend/src/main/java/com/scentstation/controller/MockPaymentController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `PaymentService` | `paymentService` |
| `MockPaymentProvider` | `provider` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<PaymentResponse> callback(@RequestBody MockPaymentCallbackRequest request)`

#### PaymentController

Nguồn: [`PaymentController`](../backend/src/main/java/com/scentstation/controller/PaymentController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `PaymentService` | `paymentService` |
| `KioskTokenService` | `kioskTokenService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<PaymentResponse> createKioskPayment(@PathVariable Long orderId, @RequestHeader( value = "X-Order-Token", required = false ) String orderToken)`
- `java.util.Map<String, Boolean> kioskDemoCapability(@PathVariable Long machineId)`
- `ResponseEntity<PaymentResponse> simulateKioskPayment(@PathVariable Long orderId, @RequestHeader(value = "X-Order-Token", required = false) String orderToken)`
- `ResponseEntity<List<PaymentResponse>> getKioskPayments(@PathVariable Long orderId, @RequestHeader( value = "X-Order-Token", required = false ) String orderToken, @RequestParam(required = false) PaymentStatus status)`
- `ResponseEntity<List<PaymentResponse>> getPayments(@RequestParam(required = false) Long orderId, @RequestParam(required = false) PaymentStatus status)`
- `ResponseEntity<PaymentResponse> getPayment(@PathVariable Long id)`

#### PaymentService

Nguồn: [`PaymentService`](../backend/src/main/java/com/scentstation/service/PaymentService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `PaymentRepository` | `paymentRepository` |
| `OrderRepository` | `orderRepository` |
| `PaymentMapper` | `paymentMapper` |
| `CurrentUserService` | `currentUserService` |
| `ApplicationEventPublisher` | `eventPublisher` |

**Giao diện phương thức khai báo:**

- `PaymentView createPayment(Long orderId)`
- `PaymentView simulateKioskPayment(Long orderId, Long demoMachineId)`
- `PaymentView processManagementCallback(PaymentNotice notice)`
- `PaymentView processCallback(PaymentNotice notice)`
- `List<Payment> findPayments(Long orderId, PaymentStatus status)`
- `List<Payment> findPaymentsForKiosk(Long orderId,PaymentStatus status)`
- `Payment getPayment(Long id)`

```mermaid
classDiagram
class PaymentService
PaymentService ..> PaymentRepository
PaymentService ..> OrderRepository
PaymentService ..> PaymentMapper
PaymentService ..> CurrentUserService
PaymentService ..> ApplicationEventPublisher
```


### 3.8 Điều khiển xịt

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Backend và IoT |
| Input | Command UUID, máy, khe, lượng yêu cầu; ACK/RESULT |
| Output | Trạng thái lệnh, execution, biến động tồn |
| Luồng | Ghi command; dispatch MQTT; nhận ACK/RESULT; xử lý kết quả; cập nhật đơn |
| Ngoại lệ | Timeout/mất kết nối: giữ UNCERTAIN khi chưa rõ; không tự phát lệnh mới |
| Quy tắc | Kiểm tra định danh, chống xử lý trùng, không trừ kho hai lần. |

#### DispenseController

Nguồn: [`DispenseController`](../backend/src/main/java/com/scentstation/controller/DispenseController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseService` | `dispenseService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<List<DispenseCommandResponse>> list(@RequestParam(required = false) Long machineId, @RequestParam(required = false) DispenseCommandStatus status)`
- `ResponseEntity<DispenseCommandResponse> get(@PathVariable Long id)`
- `ResponseEntity<DispenseExecutionResponse> getExecution(@PathVariable Long id)`

#### DispenseDispatchWorker

Nguồn: [`DispenseDispatchWorker`](../backend/src/main/java/com/scentstation/service/DispenseDispatchWorker.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commandRepository` |
| `DispenseService` | `dispenseService` |
| `ObjectProvider<DispensePublisher>` | `publisherProvider` |

**Giao diện phương thức khai báo:**

- `void dispatchPendingCommands()`
- `void dispatch(DispenseCommand command, DispensePublisher publisher)`

```mermaid
classDiagram
class DispenseDispatchWorker
DispenseDispatchWorker ..> DispenseCommandRepository
DispenseDispatchWorker ..> DispenseService
```

#### DispenseEventHandler

Nguồn: [`DispenseEventHandler`](../backend/src/main/java/com/scentstation/service/DispenseEventHandler.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseService` | `dispenseService` |

**Giao diện phương thức khai báo:**

- `void onDeviceAck(DeviceAck ack)`
- `void onDeviceResult(DeviceResult result)`
- `DispenseExecution handleResult(DispenseNotice notice)`

```mermaid
classDiagram
class DispenseEventHandler
DispenseEventHandler ..> DispenseService
```

#### DispenseReconciliationService

Nguồn: [`DispenseReconciliationService`](../backend/src/main/java/com/scentstation/service/DispenseReconciliationService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commands` |
| `DispenseExecutionRepository` | `executions` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `OrderRepository` | `orders` |
| `DeviceEventRepository` | `events` |
| `InventoryPort` | `inventory` |
| `AuditLogService` | `audit` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `Result reconcile(Long id, DispenseReconciliationRequest request)`
- `record Result(Long commandId, Long executionId, String status, boolean inventoryChanged, boolean slotHasUnreconciledCommands)`

```mermaid
classDiagram
class DispenseReconciliationService
DispenseReconciliationService ..> DispenseCommandRepository
DispenseReconciliationService ..> DispenseExecutionRepository
DispenseReconciliationService ..> MachineRepository
DispenseReconciliationService ..> MachineSlotRepository
DispenseReconciliationService ..> OrderRepository
DispenseReconciliationService ..> DeviceEventRepository
DispenseReconciliationService ..> InventoryPort
DispenseReconciliationService ..> AuditLogService
DispenseReconciliationService ..> CurrentUserService
```

#### DispenseService

Nguồn: [`DispenseService`](../backend/src/main/java/com/scentstation/service/DispenseService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commandRepository` |
| `DispenseExecutionRepository` | `executionRepository` |
| `OrderRepository` | `orderRepository` |
| `MachineRepository` | `machineRepository` |
| `MachineSlotRepository` | `slotRepository` |
| `CurrentUserService` | `currentUserService` |
| `InventoryPort` | `inventoryPort` |

**Giao diện phương thức khai báo:**

- `void setApplicationEventPublisher(ApplicationEventPublisher publisher)`
- `CommandView createCommand(DispenseRequest request)`
- `List<DispenseCommand> findCommands(Long machineId, DispenseCommandStatus status)`
- `DispenseCommand getCommand(Long id)`
- `LocalDateTime getAcknowledgedAt(Long id)`
- `DispenseExecution getExecution(Long commandId)`
- `DispenseCommand claimForDispatch(Long id)`
- `void acknowledge(String token, Long machineId)`
- `DispenseExecution recordNotice(DispenseNotice notice)`
- `void markUncertain(DispenseCommand command)`
- `void cancelExpiredPending(Long id,LocalDateTime cutoff)`
- `void markTimedOut(Long id,LocalDateTime cutoff)`

```mermaid
classDiagram
class DispenseService
DispenseService ..> DispenseCommandRepository
DispenseService ..> DispenseExecutionRepository
DispenseService ..> OrderRepository
DispenseService ..> MachineRepository
DispenseService ..> MachineSlotRepository
DispenseService ..> CurrentUserService
DispenseService ..> InventoryPort
```

#### DispenseTimeoutJob

Nguồn: [`DispenseTimeoutJob`](../backend/src/main/java/com/scentstation/service/DispenseTimeoutJob.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commandRepository` |
| `DispenseService` | `dispenseService` |
| `Duration` | `timeout` |

**Giao diện phương thức khai báo:**

- `void markTimedOutCommands()`
- `void cancelExpiredPendingCommands()`

```mermaid
classDiagram
class DispenseTimeoutJob
DispenseTimeoutJob ..> DispenseCommandRepository
DispenseTimeoutJob ..> DispenseService
DispenseTimeoutJob ..> Duration
```

#### OrderEventHandler

Nguồn: [`OrderEventHandler`](../backend/src/main/java/com/scentstation/service/OrderEventHandler.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderService` | `orderService` |

**Giao diện phương thức khai báo:**

- `void onPaymentNotice(PaymentNotice notice)`
- `void onDispenseResult(DispenseResultEvent event)`

```mermaid
classDiagram
class OrderEventHandler
OrderEventHandler ..> OrderService
```


### 3.9 Giám sát và cảnh báo

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Ops, Brand, Tech, Inventory theo quyền |
| Input | Heartbeat, telemetry, bộ lọc cảnh báo |
| Output | Kết nối, cảnh báo và dữ liệu cảm biến |
| Luồng | Nhận MQTT; lưu dữ liệu; đánh giá offline/tồn kho; hiển thị việc cần xử lý |
| Ngoại lệ | Telemetry cũ hoặc sai identity: không dùng làm bằng chứng mới |
| Quy tắc | Tồn kho ghi sổ và cảm biến là hai nguồn cần đối chiếu. |

#### AlertController

Nguồn: [`AlertController`](../backend/src/main/java/com/scentstation/controller/AlertController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `AlertService` | `alertService` |
| `CurrentUserService` | `currentUserService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<Page<AlertResponse>> listAlerts(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) AlertStatus status, @RequestParam(required = false) Long machineId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) AlertType type, @RequestParam(required = false) String severity, @RequestParam(required = false) String search, Pageable pageable)`
- `List<AlertMachineOption> machineOptions(@RequestParam(required = false) Long tenantId)`
- `ResponseEntity<AlertResponse> acknowledge(@PathVariable Long id)`
- `ResponseEntity<AlertResponse> resolve(@PathVariable Long id, Authentication authentication)`
- `ResponseEntity<AlertResponse> dismiss(@PathVariable Long id, Authentication authentication)`

#### MonitoringController

Nguồn: [`MonitoringController`](../backend/src/main/java/com/scentstation/controller/MonitoringController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MonitoringService` | `monitoringService` |
| `CurrentUserService` | `currentUserService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<MonitoringOverviewResponse> getOverview(@RequestParam(required = false) Long tenantId)`
- `ResponseEntity<MachineMonitoringResponse> getMachineMonitoring(@PathVariable Long machineId, @RequestParam(required = false) Long tenantId)`
- `ResponseEntity<Page<SensorReadingResponse>> getSensorReadings(@PathVariable Long machineId, @RequestParam(required = false) Long tenantId, Pageable pageable)`
- `ResponseEntity<Page<DeviceEventResponse>> getDeviceEvents(@PathVariable Long machineId, @RequestParam(required = false) Long tenantId, Pageable pageable)`

#### AlertAccessPolicy

Nguồn: [`AlertAccessPolicy`](../backend/src/main/java/com/scentstation/service/AlertAccessPolicy.java).

**Giao diện phương thức khai báo:**

- `boolean canResolve(Set<String> roles, AlertType type)`
- `boolean canDismiss(Set<String> roles)`

#### AlertService

Nguồn: [`AlertService`](../backend/src/main/java/com/scentstation/service/AlertService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `AlertRepository` | `alertRepository` |
| `MonitoringMapper` | `mapper` |
| `MonitoringLockRepository` | `lockRepository` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `Alert createIfAbsent(Machine machine, MachineSlot slot, AlertType type, String message)`
- `Alert createIfAbsent(Machine machine, MachineSlot slot, AlertType type, String message, DeviceEvent deviceEvent, String severity)`
- `void resolveByType(Machine machine, AlertType type)`
- `void resolveBySlotAndType(Machine machine, MachineSlot slot, AlertType type)`
- `Page<AlertResponse> getAlerts(Long tenantId, AlertStatus status, Long machineId, Pageable pageable)`
- `Page<AlertResponse> searchAlerts(Long tenantId, AlertStatus status, Long machineId, Long locationId, AlertType type, String severity, String search, Pageable pageable)`
- `List<com.scentstation.dto.response.AlertMachineOption> machineOptions(Long tenantId)`
- `AlertResponse acknowledge(Long alertId, Long tenantId, Long userId)`
- `AlertResponse resolve(Long alertId, Long tenantId, Long userId, Set<String> roles)`
- `AlertResponse dismiss(Long alertId, Long tenantId, Long userId, Set<String> roles)`

```mermaid
classDiagram
class AlertService
AlertService ..> AlertRepository
AlertService ..> MonitoringMapper
AlertService ..> MonitoringLockRepository
AlertService ..> AuditLogService
```

#### MonitoringService

Nguồn: [`MonitoringService`](../backend/src/main/java/com/scentstation/service/MonitoringService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MonitoringLockRepository` | `lockRepository` |
| `MachineSlotRepository` | `machineSlotRepository` |
| `SensorReadingRepository` | `sensorReadingRepository` |
| `DeviceEventRepository` | `deviceEventRepository` |
| `AlertRepository` | `alertRepository` |
| `AlertService` | `alertService` |
| `MonitoringMapper` | `mapper` |

**Giao diện phương thức khai báo:**

- `void processHeartbeat(Heartbeat hb)`
- `void processTelemetry(Telemetry telemetry)`
- `void processDeviceFault(DeviceFault fault)`
- `void processDeviceAck(DeviceAck ack)`
- `void processDeviceResult(DeviceResult result)`
- `MonitoringOverviewResponse getOverview(Long tenantId)`
- `MachineMonitoringResponse getMachineMonitoring(Long machineId, Long tenantId)`
- `Page<SensorReadingResponse> getSensorReadings(Long machineId, Long tenantId, Pageable pageable)`
- `Page<DeviceEventResponse> getDeviceEvents(Long machineId, Long tenantId, Pageable pageable)`

```mermaid
classDiagram
class MonitoringService
MonitoringService ..> MonitoringLockRepository
MonitoringService ..> MachineSlotRepository
MonitoringService ..> SensorReadingRepository
MonitoringService ..> DeviceEventRepository
MonitoringService ..> AlertRepository
MonitoringService ..> AlertService
MonitoringService ..> MonitoringMapper
```

#### StockAlertService

Nguồn: [`StockAlertService`](../backend/src/main/java/com/scentstation/service/StockAlertService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MonitoringLockRepository` | `monitoringLockRepository` |
| `InventoryLockRepository` | `inventoryLockRepository` |
| `AlertService` | `alertService` |

**Giao diện phương thức khai báo:**

- `void reconcileSlot(Long machineId, Long slotId)`

```mermaid
classDiagram
class StockAlertService
StockAlertService ..> MonitoringLockRepository
StockAlertService ..> InventoryLockRepository
StockAlertService ..> AlertService
```


### 3.10 Đối soát

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Quản lý có quyền |
| Input | Order/command ID, bằng chứng và lý do |
| Output | Quyết định đối soát và audit |
| Luồng | Mở sự cố; tra dữ liệu; kiểm tra bằng chứng; xử lý theo trạng thái |
| Ngoại lệ | Thiếu bằng chứng: giữ REVIEW/UNCERTAIN; không khẳng định thất bại vì timeout |
| Quy tắc | Không xịt lại để xử lý sự cố cũ. |

#### ReconciliationController

Nguồn: [`ReconciliationController`](../backend/src/main/java/com/scentstation/controller/ReconciliationController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `ReconciliationQueryService` | `queries` |
| `OrderReconciliationService` | `orders` |
| `DispenseReconciliationService` | `dispense` |
| `AuditLogService` | `audit` |

**Giao diện phương thức khai báo:**

- `ApiResponse<ReconciliationQueryService.OrderContext> order(@PathVariable Long id)`
- `ApiResponse<OrderReconciliationService.Result> reconcileOrder(@PathVariable Long id, @Valid @RequestBody OrderReconciliationRequest request)`
- `ApiResponse<ReconciliationQueryService.CommandContext> command(@PathVariable Long id)`
- `ApiResponse<DispenseReconciliationService.Result> reconcileCommand(@PathVariable Long id, @Valid @RequestBody DispenseReconciliationRequest request)`
- `ApiResponse<Page<AuditLogResponse>> history(@RequestParam String type, @RequestParam(required = false) Long entityId, @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size)`
- `ResponseEntity<ApiResponse<Void>> invalidBody(HttpMessageNotReadableException ex)`

#### DispenseReconciliationService

Nguồn: [`DispenseReconciliationService`](../backend/src/main/java/com/scentstation/service/DispenseReconciliationService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commands` |
| `DispenseExecutionRepository` | `executions` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `OrderRepository` | `orders` |
| `DeviceEventRepository` | `events` |
| `InventoryPort` | `inventory` |
| `AuditLogService` | `audit` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `Result reconcile(Long id, DispenseReconciliationRequest request)`
- `record Result(Long commandId, Long executionId, String status, boolean inventoryChanged, boolean slotHasUnreconciledCommands)`

```mermaid
classDiagram
class DispenseReconciliationService
DispenseReconciliationService ..> DispenseCommandRepository
DispenseReconciliationService ..> DispenseExecutionRepository
DispenseReconciliationService ..> MachineRepository
DispenseReconciliationService ..> MachineSlotRepository
DispenseReconciliationService ..> OrderRepository
DispenseReconciliationService ..> DeviceEventRepository
DispenseReconciliationService ..> InventoryPort
DispenseReconciliationService ..> AuditLogService
DispenseReconciliationService ..> CurrentUserService
```

#### OrderIncidentClassifier

Nguồn: [`OrderIncidentClassifier`](../backend/src/main/java/com/scentstation/service/OrderIncidentClassifier.java).

**Giao diện phương thức khai báo:**

- `record Incident(Code code, Team team, boolean canSynchronize, Long executionId)`
- `Incident classify(OrderResponse order, CommandContext context, List<PaymentEvidence> ledger)`

#### OrderReconciliationService

Nguồn: [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderRepository` | `orders` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `DispenseCommandRepository` | `commands` |
| `DispenseExecutionRepository` | `executions` |
| `PaymentRepository` | `payments` |
| `DispenseReconciliationService` | `dispense` |
| `AuditLogService` | `audit` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `Result reconcile(Long orderId, OrderReconciliationRequest request)`
- `record Result(Long orderId, String status, boolean orderChanged, boolean inventoryChanged, String disposition)`

```mermaid
classDiagram
class OrderReconciliationService
OrderReconciliationService ..> OrderRepository
OrderReconciliationService ..> MachineRepository
OrderReconciliationService ..> MachineSlotRepository
OrderReconciliationService ..> DispenseCommandRepository
OrderReconciliationService ..> DispenseExecutionRepository
OrderReconciliationService ..> PaymentRepository
OrderReconciliationService ..> DispenseReconciliationService
OrderReconciliationService ..> AuditLogService
OrderReconciliationService ..> CurrentUserService
```

#### ReconciliationQueryService

Nguồn: [`ReconciliationQueryService`](../backend/src/main/java/com/scentstation/service/ReconciliationQueryService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderService` | `orders` |
| `DispenseService` | `dispense` |
| `DispenseCommandRepository` | `commands` |
| `DispenseExecutionRepository` | `executions` |
| `PaymentRepository` | `payments` |
| `DeviceEventRepository` | `events` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `OrderContext order(Long id)`
- `CommandContext command(Long id)`
- `record OrderContext(OrderResponse order, CommandContext dispense, List<PaymentEvidence> payments, OrderIncidentClassifier.Incident incident)`
- `record CommandContext(DispenseCommandResponse command, DispenseExecutionResponse execution, List<DeviceEvidence> deviceEvidence, boolean moreDeviceEvidence)`
- `record DeviceEvidence(Long id, String outcome, BigDecimal actualVolumeMl, LocalDateTime occurredAt)`
- `record PaymentEvidence(Long id, String status, BigDecimal amount, String currency, String provider, LocalDateTime paidAt)`

```mermaid
classDiagram
class ReconciliationQueryService
ReconciliationQueryService ..> OrderService
ReconciliationQueryService ..> DispenseService
ReconciliationQueryService ..> DispenseCommandRepository
ReconciliationQueryService ..> DispenseExecutionRepository
ReconciliationQueryService ..> PaymentRepository
ReconciliationQueryService ..> DeviceEventRepository
ReconciliationQueryService ..> CurrentUserService
```


### 3.11 Xác minh kỹ thuật

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Brand/Ops yêu cầu; Tech được giao; quản lý quyết định |
| Input | Command ID, phiếu, outcome, lượng thực tế, mô tả bằng chứng |
| Output | Biên bản và quyết định |
| Luồng | Yêu cầu; phân công; tra UUID; gửi biên bản; duyệt hoặc từ chối |
| Ngoại lệ | Không có local record: ghi UNKNOWN nếu chưa đủ bằng chứng; không dùng Last Result cũ |
| Quy tắc | Tech không tự hoàn tiền; quyết định phải có audit. |

#### TechnicalVerificationController

Nguồn: [`TechnicalVerificationController`](../backend/src/main/java/com/scentstation/controller/TechnicalVerificationController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `TechnicalVerificationService` | `submissions` |
| `TechnicalVerificationApprovalService` | `approvals` |
| `TechnicalVerificationQueryService` | `queries` |

**Giao diện phương thức khai báo:**

- `ApiResponse<Page<TechnicalVerificationQueryService.ReportView>> list(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size)`
- `ApiResponse<TechnicalVerificationQueryService.SubmittedView> submit(@PathVariable Long id, @Valid @RequestBody TechnicalVerificationRequest request)`
- `ApiResponse<TechnicalVerificationApprovalService.Result> decide(@PathVariable Long id, @PathVariable Long verificationId, @Valid @RequestBody TechnicalVerificationDecisionRequest request)`
- `ResponseEntity<ApiResponse<Void>> invalidBody(HttpMessageNotReadableException ex)`

#### VerificationRequestController

Nguồn: [`VerificationRequestController`](../backend/src/main/java/com/scentstation/controller/VerificationRequestController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `VerificationRequestService` | `service` |

**Giao diện phương thức khai báo:**

- `ApiResponse<MaintenanceTicketResponse> request(@PathVariable Long id)`

#### TechnicalVerificationApprovalService

Nguồn: [`TechnicalVerificationApprovalService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationApprovalService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commands` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `OrderRepository` | `orders` |
| `AuditLogRepository` | `records` |
| `MaintenanceLogRepository` | `logs` |
| `MaintenanceTicketRepository` | `tickets` |
| `DeviceEventRepository` | `events` |
| `DispenseReconciliationService` | `dispense` |
| `AuditLogService` | `audit` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `Result decide(Long commandId, Long reportId, TechnicalVerificationDecisionRequest request)`
- `record Result(Long reportId, Long decisionAuditId, String decision, String commandStatus, Long executionId, boolean inventoryChanged)`

```mermaid
classDiagram
class TechnicalVerificationApprovalService
TechnicalVerificationApprovalService ..> DispenseCommandRepository
TechnicalVerificationApprovalService ..> MachineRepository
TechnicalVerificationApprovalService ..> MachineSlotRepository
TechnicalVerificationApprovalService ..> OrderRepository
TechnicalVerificationApprovalService ..> AuditLogRepository
TechnicalVerificationApprovalService ..> MaintenanceLogRepository
TechnicalVerificationApprovalService ..> MaintenanceTicketRepository
TechnicalVerificationApprovalService ..> DeviceEventRepository
TechnicalVerificationApprovalService ..> DispenseReconciliationService
TechnicalVerificationApprovalService ..> AuditLogService
TechnicalVerificationApprovalService ..> CurrentUserService
```

#### TechnicalVerificationQueryService

Nguồn: [`TechnicalVerificationQueryService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationQueryService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseService` | `dispense` |
| `AuditLogRepository` | `records` |
| `MaintenanceLogRepository` | `logs` |
| `MaintenanceTicketRepository` | `tickets` |
| `CurrentUserService` | `users` |
| `UserRepository` | `userRepository` |

**Giao diện phương thức khai báo:**

- `Page<ReportView> list(Long commandId, int page, int size)`
- `SubmittedView submitted(AuditLog report)`
- `record SubmittedView(Long reportId, Long commandId, String status, LocalDateTime createdAt)`
- `record ReportView(Long reportId, Long commandId, Long technicianId, Long maintenanceLogId, Long maintenanceTicketId, String evidenceDescription, String outcome, BigDecimal actualVolumeMl, String status, LocalDateTime createdAt, Long reviewerId, LocalDateTime decidedAt, String rejectionReason, String technicianName, String reviewerName, String maintenanceTicketTitle)`

```mermaid
classDiagram
class TechnicalVerificationQueryService
TechnicalVerificationQueryService ..> DispenseService
TechnicalVerificationQueryService ..> AuditLogRepository
TechnicalVerificationQueryService ..> MaintenanceLogRepository
TechnicalVerificationQueryService ..> MaintenanceTicketRepository
TechnicalVerificationQueryService ..> CurrentUserService
TechnicalVerificationQueryService ..> UserRepository
```

#### TechnicalVerificationService

Nguồn: [`TechnicalVerificationService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commands` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `OrderRepository` | `orders` |
| `MaintenanceLogRepository` | `logs` |
| `MaintenanceTicketRepository` | `tickets` |
| `AuditLogService` | `audit` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `AuditLog submit(Long commandId, TechnicalVerificationRequest request)`

```mermaid
classDiagram
class TechnicalVerificationService
TechnicalVerificationService ..> DispenseCommandRepository
TechnicalVerificationService ..> MachineRepository
TechnicalVerificationService ..> MachineSlotRepository
TechnicalVerificationService ..> OrderRepository
TechnicalVerificationService ..> MaintenanceLogRepository
TechnicalVerificationService ..> MaintenanceTicketRepository
TechnicalVerificationService ..> AuditLogService
TechnicalVerificationService ..> CurrentUserService
```

#### VerificationRequestService

Nguồn: [`VerificationRequestService`](../backend/src/main/java/com/scentstation/service/VerificationRequestService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `CurrentUserService` | `current` |
| `DispenseCommandRepository` | `commands` |
| `MachineRepository` | `machines` |
| `MaintenanceTicketService` | `maintenance` |

**Giao diện phương thức khai báo:**

- `MaintenanceTicketResponse request(Long id)`

```mermaid
classDiagram
class VerificationRequestService
VerificationRequestService ..> CurrentUserService
VerificationRequestService ..> DispenseCommandRepository
VerificationRequestService ..> MachineRepository
VerificationRequestService ..> MaintenanceTicketService
```


### 3.12 Hoàn tiền hỗ trợ

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Ops/Platform với UNKNOWN theo guard |
| Input | Biên bản, payment, quyết định, bằng chứng phục hồi |
| Output | Đơn/payment REFUNDED nếu hợp lệ |
| Luồng | Kiểm tra trạng thái và điều kiện; ghi hoàn mock; giữ kết quả vật lý chưa xác định |
| Ngoại lệ | Không đủ điều kiện: không thay đổi tài chính |
| Quy tắc | Không gọi gateway thật; không tự đổi UNCERTAIN thành FAILED. |

#### PaymentController

Nguồn: [`PaymentController`](../backend/src/main/java/com/scentstation/controller/PaymentController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `PaymentService` | `paymentService` |
| `KioskTokenService` | `kioskTokenService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<PaymentResponse> createKioskPayment(@PathVariable Long orderId, @RequestHeader( value = "X-Order-Token", required = false ) String orderToken)`
- `java.util.Map<String, Boolean> kioskDemoCapability(@PathVariable Long machineId)`
- `ResponseEntity<PaymentResponse> simulateKioskPayment(@PathVariable Long orderId, @RequestHeader(value = "X-Order-Token", required = false) String orderToken)`
- `ResponseEntity<List<PaymentResponse>> getKioskPayments(@PathVariable Long orderId, @RequestHeader( value = "X-Order-Token", required = false ) String orderToken, @RequestParam(required = false) PaymentStatus status)`
- `ResponseEntity<List<PaymentResponse>> getPayments(@RequestParam(required = false) Long orderId, @RequestParam(required = false) PaymentStatus status)`
- `ResponseEntity<PaymentResponse> getPayment(@PathVariable Long id)`

#### OrderReconciliationService

Nguồn: [`OrderReconciliationService`](../backend/src/main/java/com/scentstation/service/OrderReconciliationService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `OrderRepository` | `orders` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `DispenseCommandRepository` | `commands` |
| `DispenseExecutionRepository` | `executions` |
| `PaymentRepository` | `payments` |
| `DispenseReconciliationService` | `dispense` |
| `AuditLogService` | `audit` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `Result reconcile(Long orderId, OrderReconciliationRequest request)`
- `record Result(Long orderId, String status, boolean orderChanged, boolean inventoryChanged, String disposition)`

```mermaid
classDiagram
class OrderReconciliationService
OrderReconciliationService ..> OrderRepository
OrderReconciliationService ..> MachineRepository
OrderReconciliationService ..> MachineSlotRepository
OrderReconciliationService ..> DispenseCommandRepository
OrderReconciliationService ..> DispenseExecutionRepository
OrderReconciliationService ..> PaymentRepository
OrderReconciliationService ..> DispenseReconciliationService
OrderReconciliationService ..> AuditLogService
OrderReconciliationService ..> CurrentUserService
```

#### PaymentService

Nguồn: [`PaymentService`](../backend/src/main/java/com/scentstation/service/PaymentService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `PaymentRepository` | `paymentRepository` |
| `OrderRepository` | `orderRepository` |
| `PaymentMapper` | `paymentMapper` |
| `CurrentUserService` | `currentUserService` |
| `ApplicationEventPublisher` | `eventPublisher` |

**Giao diện phương thức khai báo:**

- `PaymentView createPayment(Long orderId)`
- `PaymentView simulateKioskPayment(Long orderId, Long demoMachineId)`
- `PaymentView processManagementCallback(PaymentNotice notice)`
- `PaymentView processCallback(PaymentNotice notice)`
- `List<Payment> findPayments(Long orderId, PaymentStatus status)`
- `List<Payment> findPaymentsForKiosk(Long orderId,PaymentStatus status)`
- `Payment getPayment(Long id)`

```mermaid
classDiagram
class PaymentService
PaymentService ..> PaymentRepository
PaymentService ..> OrderRepository
PaymentService ..> PaymentMapper
PaymentService ..> CurrentUserService
PaymentService ..> ApplicationEventPublisher
```

#### TechnicalVerificationApprovalService

Nguồn: [`TechnicalVerificationApprovalService`](../backend/src/main/java/com/scentstation/service/TechnicalVerificationApprovalService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commands` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `OrderRepository` | `orders` |
| `AuditLogRepository` | `records` |
| `MaintenanceLogRepository` | `logs` |
| `MaintenanceTicketRepository` | `tickets` |
| `DeviceEventRepository` | `events` |
| `DispenseReconciliationService` | `dispense` |
| `AuditLogService` | `audit` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `Result decide(Long commandId, Long reportId, TechnicalVerificationDecisionRequest request)`
- `record Result(Long reportId, Long decisionAuditId, String decision, String commandStatus, Long executionId, boolean inventoryChanged)`

```mermaid
classDiagram
class TechnicalVerificationApprovalService
TechnicalVerificationApprovalService ..> DispenseCommandRepository
TechnicalVerificationApprovalService ..> MachineRepository
TechnicalVerificationApprovalService ..> MachineSlotRepository
TechnicalVerificationApprovalService ..> OrderRepository
TechnicalVerificationApprovalService ..> AuditLogRepository
TechnicalVerificationApprovalService ..> MaintenanceLogRepository
TechnicalVerificationApprovalService ..> MaintenanceTicketRepository
TechnicalVerificationApprovalService ..> DeviceEventRepository
TechnicalVerificationApprovalService ..> DispenseReconciliationService
TechnicalVerificationApprovalService ..> AuditLogService
TechnicalVerificationApprovalService ..> CurrentUserService
```


### 3.13 Phục hồi khe

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Quản lý có quyền |
| Input | Command, máy, telemetry, ledger |
| Output | Bản ghi phục hồi và giải phóng khóa khi hợp lệ |
| Luồng | Đưa máy bảo trì; kiểm tra an toàn; đối chiếu dung tích; ghi phục hồi |
| Ngoại lệ | Máy offline, thiếu bằng chứng an toàn hoặc tồn lệch: giữ khóa |
| Quy tắc | Không phát lại lệnh cũ; phục hồi không tự hoàn tiền. |

#### SlotRecoveryController

Nguồn: [`SlotRecoveryController`](../backend/src/main/java/com/scentstation/controller/SlotRecoveryController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `SlotRecoveryService` | `service` |

#### SlotRecoveryService

Nguồn: [`SlotRecoveryService`](../backend/src/main/java/com/scentstation/service/SlotRecoveryService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DispenseCommandRepository` | `commands` |
| `DispenseExecutionRepository` | `executions` |
| `MachineRepository` | `machines` |
| `MachineSlotRepository` | `slots` |
| `OrderRepository` | `orders` |
| `InventoryLockRepository` | `inventory` |
| `SensorReadingRepository` | `sensors` |
| `DeviceEventRepository` | `events` |
| `AuditLogService` | `audit` |
| `AuditLogRepository` | `logs` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `record Request(Long readingId, BigDecimal expectedVolumeMl, Boolean deviceChecked, Boolean oldCommandCannotExecute, String note)`
- `record State(Long commandId, Long slotId, String commandStatus, String operationalStatus, BigDecimal backendVolumeMl, Long readingId, BigDecimal measuredVolumeMl, boolean fresh, boolean recovered, boolean slotLocked, Long auditId, String blockedReason)`
- `State inspect(Long id)`
- `State recover(Long id, Request r)`

```mermaid
classDiagram
class SlotRecoveryService
SlotRecoveryService ..> DispenseCommandRepository
SlotRecoveryService ..> DispenseExecutionRepository
SlotRecoveryService ..> MachineRepository
SlotRecoveryService ..> MachineSlotRepository
SlotRecoveryService ..> OrderRepository
SlotRecoveryService ..> InventoryLockRepository
SlotRecoveryService ..> SensorReadingRepository
SlotRecoveryService ..> DeviceEventRepository
SlotRecoveryService ..> AuditLogService
SlotRecoveryService ..> AuditLogRepository
SlotRecoveryService ..> CurrentUserService
```


### 3.14 Nạp nước hoa có xác minh

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Inventory Staff, Brand, Ops, Platform theo API |
| Input | Slot ID, lượng bổ sung, sản phẩm và dung tích dự kiến, xác nhận thực tế |
| Output | Phiếu refill, tồn kho và trạng thái khe |
| Luồng | Khóa khe còn nước; nạp thực tế; lấy telemetry mới; xác nhận; ghi sổ và mở bán |
| Ngoại lệ | Telemetry cũ/lệch, vượt sức chứa, đơn đang chạy hoặc request timeout: không tự nạp lại |
| Quy tắc | DISABLED + audit marker; khe EMPTY đã chặn bán; hủy khóa chỉ khi chưa nạp và có bằng chứng phù hợp. |

#### InventoryController

Nguồn: [`InventoryController`](../backend/src/main/java/com/scentstation/controller/InventoryController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `InventoryService` | `inventoryService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<List<InventoryResponse>> getInventory(@RequestParam(required = false) Long machineId)`
- `ResponseEntity<InventoryResponse> getSlotInventory(@PathVariable Long slotId)`
- `ResponseEntity<List<InventoryTransactionResponse>> getTransactions(@PathVariable Long slotId, @RequestParam(required = false) Integer limit)`

#### RefillController

Nguồn: [`RefillController`](../backend/src/main/java/com/scentstation/controller/RefillController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `RefillService` | `refillService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<RefillResponse> createRefill(@Valid @RequestBody CreateRefillRequest request)`
- `ResponseEntity<List<RefillResponse>> getRefills(@RequestParam("slotId") Long slotId, @RequestParam(required = false) Integer limit)`
- `ResponseEntity<RefillResponse> getRefill(@PathVariable Long id)`

#### VerifiedRefillController

Nguồn: [`VerifiedRefillController`](../backend/src/main/java/com/scentstation/controller/VerifiedRefillController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `VerifiedRefillService` | `service` |

**Giao diện phương thức khai báo:**

- `VerifiedRefillService.Evidence evidence(@PathVariable Long slotId)`
- `List<VerifiedRefillService.HistoryEntry> history(@PathVariable Long slotId, @RequestParam(required=false) Integer limit)`
- `ResponseEntity<Void> lock(@PathVariable Long slotId)`
- `ResponseEntity<Void> cancel(@PathVariable Long slotId)`
- `ResponseEntity<RefillResponse> record(@Valid @RequestBody VerifiedRefillRequest request)`

#### InventoryService

Nguồn: [`InventoryService`](../backend/src/main/java/com/scentstation/service/InventoryService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `InventoryLockRepository` | `inventoryLockRepository` |
| `InventoryTransactionRepository` | `transactionRepository` |
| `InventoryMapper` | `inventoryMapper` |
| `CurrentUserService` | `currentUserService` |
| `ApplicationEventPublisher` | `eventPublisher` |

**Giao diện phương thức khai báo:**

- `List<InventoryResponse> getInventory(Long machineId)`
- `InventoryResponse getSlotInventory(Long slotId)`
- `List<InventoryTransactionResponse> getTransactions(Long slotId, Integer limit)`
- `Optional<InventoryChanged> recordSuccessfulDispense(Long executionId)`
- `boolean hasUnreconciledCommands(Long slotId)`
- `InventoryChanged applyChange(MachineSlot slot, BigDecimal volumeChangeMl, ChangeType type, Long performedByUserId, Long orderId, Long executionId, Long refillId, String notes)`

```mermaid
classDiagram
class InventoryService
InventoryService ..> InventoryLockRepository
InventoryService ..> InventoryTransactionRepository
InventoryService ..> InventoryMapper
InventoryService ..> CurrentUserService
InventoryService ..> ApplicationEventPublisher
```

#### RefillService

Nguồn: [`RefillService`](../backend/src/main/java/com/scentstation/service/RefillService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `InventoryLockRepository` | `inventoryLockRepository` |
| `RefillRepository` | `refillRepository` |
| `InventoryService` | `inventoryService` |
| `InventoryMapper` | `inventoryMapper` |
| `CurrentUserService` | `currentUserService` |
| `OrderRepository` | `orderRepository` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `RefillResponse createLegacyRefill(CreateRefillRequest request)`
- `RefillResponse createRefill(CreateRefillRequest request)`
- `RefillResponse getRefill(Long id)`
- `List<RefillResponse> getRefillsBySlot(Long slotId, Integer limit)`

```mermaid
classDiagram
class RefillService
RefillService ..> InventoryLockRepository
RefillService ..> RefillRepository
RefillService ..> InventoryService
RefillService ..> InventoryMapper
RefillService ..> CurrentUserService
RefillService ..> OrderRepository
RefillService ..> AuditLogService
```

#### VerifiedRefillService

Nguồn: [`VerifiedRefillService`](../backend/src/main/java/com/scentstation/service/VerifiedRefillService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `InventoryLockRepository` | `slots` |
| `SensorReadingRepository` | `sensors` |
| `OrderRepository` | `orders` |
| `CurrentUserService` | `users` |
| `UserRepository` | `userRepository` |
| `RefillService` | `refills` |
| `AuditLogService` | `audit` |

**Giao diện phương thức khai báo:**

- `record Evidence(Long slotId, Long productId, BigDecimal currentVolumeMl, BigDecimal capacityMl, String connectionStatus, Long readingId, BigDecimal measuredVolumeMl, LocalDateTime recordedAt, boolean fresh, String blockedReason, boolean refillLocked)`
- `record HistoryEntry(RefillResponse refill, String performerName)`
- `void lockForRefill(Long slotId)`
- `void cancelRefill(Long slotId)`
- `Evidence getEvidence(Long slotId)`
- `List<HistoryEntry> history(Long slotId, Integer limit)`
- `RefillResponse record(VerifiedRefillRequest request)`

```mermaid
classDiagram
class VerifiedRefillService
VerifiedRefillService ..> InventoryLockRepository
VerifiedRefillService ..> SensorReadingRepository
VerifiedRefillService ..> OrderRepository
VerifiedRefillService ..> CurrentUserService
VerifiedRefillService ..> UserRepository
VerifiedRefillService ..> RefillService
VerifiedRefillService ..> AuditLogService
```


### 3.15 Bảo trì

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Ops và Tech được phân công |
| Input | Máy, nội dung phiếu, người được giao, nhật ký |
| Output | Phiếu bảo trì và lịch sử |
| Luồng | Ops tạo/phân công; Tech thực hiện và ghi log; Ops nghiệm thu |
| Ngoại lệ | Sai người hoặc trạng thái không cho phép: từ chối |
| Quy tắc | Không tạo phiếu kỹ thuật chỉ vì lỗi thanh toán. |

#### MaintenanceTicketController

Nguồn: [`MaintenanceTicketController`](../backend/src/main/java/com/scentstation/controller/MaintenanceTicketController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MaintenanceTicketService` | `service` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<ApiResponse<MaintenanceTicketResponse>> create(@Valid @RequestBody CreateMaintenanceTicketRequest req)`
- `ApiResponse<Page<MaintenanceTicketResponse>> list(@RequestParam(required=false) Long tenantId, @RequestParam(required=false) Long machineId, @RequestParam(required=false) MaintenanceTicketStatus status, @RequestParam(required=false) Long technicianId, @RequestParam(required=false) MaintenancePriority priority, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime to, Pageable pageable)`
- `ApiResponse<List<MaintenanceTicketResponse.UserSummary>> technicianOptions()`
- `ApiResponse<MaintenanceTicketResponse> detail(@PathVariable Long id)`
- `ApiResponse<MaintenanceTicketResponse> assign(@PathVariable Long id,@Valid @RequestBody AssignMaintenanceRequest req)`
- `ApiResponse<MaintenanceTicketResponse> start(@PathVariable Long id)`
- `ResponseEntity<ApiResponse<MaintenanceLogResponse>> addLog(@PathVariable Long id,@Valid @RequestBody MaintenanceLogRequest req)`
- `ApiResponse<MaintenanceTicketResponse> resolve(@PathVariable Long id,@Valid @RequestBody ResolveMaintenanceRequest req)`
- `ApiResponse<MaintenanceTicketResponse> close(@PathVariable Long id,@Valid @RequestBody(required=false) CloseMaintenanceRequest req)`
- `ApiResponse<MaintenanceTicketResponse> cancel(@PathVariable Long id,@Valid @RequestBody CancelMaintenanceRequest req)`
- `ApiResponse<Page<MaintenanceLogResponse>> history(@PathVariable Long id,Pageable pageable)`
- `ResponseEntity<ApiResponse<Void>> invalidBody(HttpMessageNotReadableException ex)`

#### MaintenanceTicketService

Nguồn: [`MaintenanceTicketService`](../backend/src/main/java/com/scentstation/service/MaintenanceTicketService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `MaintenanceTicketRepository` | `tickets` |
| `MaintenanceLogRepository` | `logs` |
| `MachineRepository` | `machines` |
| `AlertRepository` | `alerts` |
| `UserRepository` | `users` |
| `CurrentUserService` | `current` |
| `AuditLogService` | `auditLogService` |

**Giao diện phương thức khai báo:**

- `MaintenanceTicketResponse create(CreateMaintenanceTicketRequest req)`
- `Page<MaintenanceTicketResponse> list(Long machineId, MaintenanceTicketStatus status, Long technicianId, MaintenancePriority priority, LocalDateTime from, LocalDateTime to, Pageable pageable)`
- `Page<MaintenanceTicketResponse> list(Long tenantId, Long machineId, MaintenanceTicketStatus status, Long technicianId, MaintenancePriority priority, LocalDateTime from, LocalDateTime to, Pageable pageable)`
- `List<MaintenanceTicketResponse.UserSummary> technicianOptions()`
- `MaintenanceTicketResponse detail(Long id)`
- `MaintenanceTicketResponse assign(Long id, AssignMaintenanceRequest req)`
- `MaintenanceTicketResponse start(Long id)`
- `MaintenanceLogResponse addLog(Long id, MaintenanceLogRequest req)`
- `MaintenanceTicketResponse resolve(Long id, ResolveMaintenanceRequest req)`
- `MaintenanceTicketResponse close(Long id, CloseMaintenanceRequest req)`
- `MaintenanceTicketResponse cancel(Long id, CancelMaintenanceRequest req)`
- `Page<MaintenanceLogResponse> history(Long id, Pageable pageable)`

```mermaid
classDiagram
class MaintenanceTicketService
MaintenanceTicketService ..> MaintenanceTicketRepository
MaintenanceTicketService ..> MaintenanceLogRepository
MaintenanceTicketService ..> MachineRepository
MaintenanceTicketService ..> AlertRepository
MaintenanceTicketService ..> UserRepository
MaintenanceTicketService ..> CurrentUserService
MaintenanceTicketService ..> AuditLogService
```


### 3.16 Việc cần xử lý

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Brand, Ops, Tech, Inventory |
| Input | Phiên người dùng và trạng thái nghiệp vụ |
| Output | Danh sách công việc theo vai trò |
| Luồng | Tải danh sách; mở liên kết; xử lý; làm mới |
| Ngoại lệ | Việc không còn đủ điều kiện biến mất sau refresh |
| Quy tắc | Không phải lịch sử notification đã đọc; polling mỗi phút. |

#### WorkInboxController

Nguồn: [`WorkInboxController`](../backend/src/main/java/com/scentstation/controller/WorkInboxController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `JdbcTemplate` | `jdbc` |
| `CurrentUserService` | `users` |

**Giao diện phương thức khai báo:**

- `record Item(String kind, long referenceId, String subject, String machineCode)`
- `ApiResponse<List<Item>> list()`


### 3.17 Dashboard và báo cáo

| Thuộc tính | Đặc tả |
|---|---|
| Actor | Quản lý theo phạm vi quyền |
| Input | Khoảng ngày, tenant, máy, địa điểm theo API |
| Output | Số liệu tổng hợp và chi tiết |
| Luồng | Chọn bộ lọc; truy vấn; xem số liệu; đối chiếu giao dịch |
| Ngoại lệ | Phạm vi sai hoặc bộ lọc không hợp lệ: từ chối/hiển thị phù hợp |
| Quy tắc | Phân biệt tiền mock, đơn hoàn tiền và doanh thu thật. |

#### DashboardController

Nguồn: [`DashboardController`](../backend/src/main/java/com/scentstation/controller/DashboardController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `DashboardService` | `dashboardService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<ApiResponse<DashboardOverviewResponse>> getOverview(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to)`
- `ResponseEntity<ApiResponse<MachineDashboardResponse>> getMachines(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId)`
- `ResponseEntity<ApiResponse<OrderDashboardResponse>> getOrders(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to)`
- `ResponseEntity<ApiResponse<RevenueDashboardResponse>> getRevenue(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to)`
- `ResponseEntity<ApiResponse<DispenseDashboardResponse>> getDispense(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to)`
- `ResponseEntity<ApiResponse<InventoryDashboardResponse>> getInventory(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId)`
- `ResponseEntity<ApiResponse<AlertDashboardResponse>> getAlerts(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId)`
- `ResponseEntity<ApiResponse<MaintenanceDashboardResponse>> getMaintenance(@RequestParam(required = false) Long tenantId, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId)`

#### ReportController

Nguồn: [`ReportController`](../backend/src/main/java/com/scentstation/controller/ReportController.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `ReportService` | `reportService` |

**Giao diện phương thức khai báo:**

- `ResponseEntity<ApiResponse<RevenueReportResponse>> getRevenueReport(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(defaultValue = "DAY") ReportGroupBy groupBy, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId, @RequestParam(required = false) Long tenantId)`
- `ResponseEntity<ApiResponse<OrderReportResponse>> getOrderReport(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(defaultValue = "DAY") ReportGroupBy groupBy, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId, @RequestParam(required = false) Long tenantId)`
- `ResponseEntity<ApiResponse<DispenseReportResponse>> getDispenseReport(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(defaultValue = "DAY") ReportGroupBy groupBy, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId, @RequestParam(required = false) Long tenantId)`
- `ResponseEntity<ApiResponse<PageResponse<MachinePerformanceItemResponse>>> getMachinePerformanceReport(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(required = false) Long locationId, @RequestParam(required = false) Long machineId, @RequestParam(required = false) Long tenantId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size, @RequestParam(defaultValue = "id") String sortBy, @RequestParam(defaultValue = "ASC") String sortDir)`
- `ResponseEntity<ApiResponse<PageResponse<TenantReportItemResponse>>> getTenantReport(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(required = false) Long tenantId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size)`

#### AnalyticsScopeService

Nguồn: [`AnalyticsScopeService`](../backend/src/main/java/com/scentstation/service/AnalyticsScopeService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `CurrentUserService` | `currentUserService` |
| `TenantRepository` | `tenantRepository` |
| `MachineRepository` | `machineRepository` |
| `Clock` | `clock` |
| `LocationRepository` | `locationRepository` |

**Giao diện phương thức khai báo:**

- `record ResolvedScope(Long tenantId, Long machineId, Long currentUserId, boolean platformSuperAdmin, boolean canViewMachines, boolean canViewOrders, boolean canViewFinancial, boolean canViewDispense, boolean canViewInventory, boolean canViewAlerts, boolean canViewMaintenance, boolean maintenanceOwnOnly, Long locationId)`
- `boolean canViewMachineDashboard()`
- `boolean canViewDispenseDashboard()`
- `record DateRange(LocalDate from, LocalDate to, LocalDateTime startUtc, LocalDateTime endUtc)`
- `ResolvedScope resolveScope(Long requestedTenantId, Long requestedMachineId, Long requestedLocationId)`
- `DateRange resolveDateRange(LocalDate from, LocalDate to, int defaultDaysBackIfBothNull)`
- `void validatePagination(int page, int size)`

```mermaid
classDiagram
class AnalyticsScopeService
AnalyticsScopeService ..> CurrentUserService
AnalyticsScopeService ..> TenantRepository
AnalyticsScopeService ..> MachineRepository
AnalyticsScopeService ..> Clock
AnalyticsScopeService ..> LocationRepository
```

#### DashboardService

Nguồn: [`DashboardService`](../backend/src/main/java/com/scentstation/service/DashboardService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `AnalyticsScopeService` | `scopeService` |
| `DashboardReportRepository` | `reportRepository` |

**Giao diện phương thức khai báo:**

- `DashboardOverviewResponse getOverview(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId)`
- `MachineDashboardResponse getMachines(Long tenantId, Long machineId, Long locationId)`
- `OrderDashboardResponse getOrders(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId)`
- `RevenueDashboardResponse getRevenue(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId)`
- `DispenseDashboardResponse getDispense(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId)`
- `InventoryDashboardResponse getInventory(Long tenantId, Long machineId, Long locationId)`
- `AlertDashboardResponse getAlerts(Long tenantId, Long machineId, Long locationId)`
- `MaintenanceDashboardResponse getMaintenance(Long tenantId, Long machineId, Long locationId)`
- `BigDecimal calculateSuccessRate(long success, long failed)`
- `Map<String, Long> initOrderStatusMap()`

```mermaid
classDiagram
class DashboardService
DashboardService ..> AnalyticsScopeService
DashboardService ..> DashboardReportRepository
```

#### ReportService

Nguồn: [`ReportService`](../backend/src/main/java/com/scentstation/service/ReportService.java).

| Phụ thuộc | Thuộc tính |
|---|---|
| `AnalyticsScopeService` | `scopeService` |
| `DashboardReportRepository` | `reportRepository` |

**Giao diện phương thức khai báo:**

- `RevenueReportResponse getRevenueReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long machineId, Long tenantId, Long locationId)`
- `OrderReportResponse getOrderReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long machineId, Long tenantId, Long locationId)`
- `DispenseReportResponse getDispenseReport(LocalDate from, LocalDate to, ReportGroupBy groupBy, Long machineId, Long tenantId, Long locationId)`
- `PageResponse<MachinePerformanceItemResponse> getMachinePerformanceReport(LocalDate from, LocalDate to, Long machineId, Long tenantId, int page, int size, String sortBy, String sortDir, Long locationId)`
- `PageResponse<TenantReportItemResponse> getTenantReport(LocalDate from, LocalDate to, Long tenantId, int page, int size)`

```mermaid
classDiagram
class ReportService
ReportService ..> AnalyticsScopeService
ReportService ..> DashboardReportRepository
```


## 4. Entity và enum

### Alert

[`Alert`](../backend/src/main/java/com/scentstation/entity/Alert.java)

```java
@Table(name = "alerts")
@Id
private Long id;
@Column(name = "tenant_id", nullable = false)
private Long tenantId;
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "machine_id")
private Machine machine;
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "slot_id")
private MachineSlot slot;
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "device_event_id")
private DeviceEvent deviceEvent;
@Column(name = "assigned_to_user_id")
private Long assignedToUserId;
@Enumerated(EnumType.STRING)
@Column(name = "alert_type", nullable = false, length = 100)
private AlertType type;
@Column(name = "severity", nullable = false, length = 20)
private String severity = "WARNING";
@Column(name = "title", nullable = false, length = 200)
private String title;
@Column(name = "message", columnDefinition = "TEXT")
private String message;
@Enumerated(EnumType.STRING)
@Column(name = "status", nullable = false, length = 20)
private AlertStatus status = AlertStatus.OPEN;
@Column(name = "triggered_at", nullable = false)
private LocalDateTime triggeredAt;
@Column(name = "acknowledged_at")
private LocalDateTime acknowledgedAt;
@Column(name = "resolved_at")
private LocalDateTime resolvedAt;
@Column(name = "created_at", nullable = false, updatable = false)
private LocalDateTime createdAt;
@Column(name = "updated_at", nullable = false)
private LocalDateTime updatedAt;
```

### AuditLog

[`AuditLog`](../backend/src/main/java/com/scentstation/entity/AuditLog.java)

```java
@Table(name = "audit_logs")
@Id
private Long id;
@Column(name = "tenant_id")
private Long tenantId;
@Column(name = "user_id")
private Long userId;
@Column(name = "action", nullable = false, length = 100)
private String action;
@Column(name = "entity_type", nullable = false, length = 100)
private String entityType;
@Column(name = "entity_id")
private Long entityId;
@Column(name = "old_values", columnDefinition = "JSON")
private String oldValues;
@Column(name = "new_values", columnDefinition = "JSON")
private String newValues;
@Column(name = "ip_address", length = 45)
private String ipAddress;
@Column(name = "user_agent", length = 500)
private String userAgent;
@Column(name = "created_at", nullable = false, updatable = false)
private LocalDateTime createdAt;
```

### DeviceEvent

[`DeviceEvent`](../backend/src/main/java/com/scentstation/entity/DeviceEvent.java)

```java
@Table(name = "device_events")
@Id
private Long id;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "machine_id", nullable = false)
private Machine machine;
@Column(name = "event_type", nullable = false, length = 100)
private String eventType;
@Column(name = "severity", nullable = false, length = 20)
private String severity = "INFO";
@Column(name = "event_code", length = 100)
private String eventCode;
@Column(name = "message", columnDefinition = "TEXT")
private String message;
@Column(name = "payload", columnDefinition = "JSON")
private String payload;
@Column(name = "occurred_at", nullable = false)
private LocalDateTime occurredAt;
@Column(name = "received_at", nullable = false, updatable = false)
private LocalDateTime receivedAt;
```

### DispenseCommand

[`DispenseCommand`](../backend/src/main/java/com/scentstation/entity/DispenseCommand.java)

```java
@Table(name = "dispense_commands", uniqueConstraints = {
@Id
private Long id;
@Column(name = "command_token", nullable = false, unique = true, length = 150)
private String commandToken;
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "order_id")
private Order order;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "machine_id", nullable = false)
private Machine machine;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "slot_id", nullable = false)
private MachineSlot slot;
@Enumerated(EnumType.STRING)
@Column(name = "command_type", nullable = false, length = 30)
private DispenseCommandType commandType;
@Column(name = "volume_ml", nullable = false, precision = 8, scale = 2)
private BigDecimal volumeMl;
@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 30)
private DispenseCommandStatus status = DispenseCommandStatus.PENDING;
@Column(name = "created_at", nullable = false)
private LocalDateTime createdAt;
@Column(name = "sent_at")
private LocalDateTime sentAt;
@Column(name = "completed_at")
private LocalDateTime completedAt;
```

### DispenseExecution

[`DispenseExecution`](../backend/src/main/java/com/scentstation/entity/DispenseExecution.java)

```java
@Table(name = "dispense_executions")
@Id
private Long id;
@JoinColumn(name = "command_id", nullable = false, unique = true)
private DispenseCommand command;
@Enumerated(EnumType.STRING)
@Column(name = "execution_status", nullable = false, length = 20)
private DispenseExecutionStatus executionStatus;
@Column(name = "error_code", length = 100)
private String errorCode;
@Column(name = "hardware_telemetry", columnDefinition = "json")
private String hardwareTelemetry;
@Column(name = "recorded_at", nullable = false)
private LocalDateTime recordedAt;
```

### InventoryTransaction

[`InventoryTransaction`](../backend/src/main/java/com/scentstation/entity/InventoryTransaction.java)

```java
@Table(name = "inventory_transactions")
@Id
private Long id;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "slot_id", nullable = false)
private MachineSlot slot;
@Column(name = "order_id")
private Long orderId;
@Column(name = "execution_id")
private Long executionId;
@Column(name = "refill_id")
private Long refillId;
@Column(name = "performed_by_user_id")
private Long performedByUserId;
@Column(name = "transaction_type", nullable = false, length = 30)
private String transactionType;
@Column(name = "volume_change_ml", nullable = false,
private BigDecimal volumeChangeMl;
@Column(name = "notes", columnDefinition = "TEXT")
private String notes;
@Column(name = "created_at", nullable = false, updatable = false)
private LocalDateTime createdAt;
private void initializeUtcTimestamp() {
```

### Location

[`Location`](../backend/src/main/java/com/scentstation/entity/Location.java)

```java
@Table(name = "locations")
@Id
private Long id;
@Column(name = "tenant_id", nullable = false)
private Long tenantId;
@Column(name = "name", nullable = false, length = 150)
private String name;
@Column(name = "address", length = 255)
private String address;
@Column(name = "description", columnDefinition = "TEXT")
private String description;
@Column(name = "status", nullable = false, length = 20)
private String status = "ACTIVE";
@Column(
private LocalDateTime createdAt;
@Column(
private LocalDateTime updatedAt;
```

### Machine

[`Machine`](../backend/src/main/java/com/scentstation/entity/Machine.java)

```java
@Table(
@Id
private Long id;
@Column(name = "tenant_id", nullable = false)
private Long tenantId;
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "location_id")
private Location location;
@Column(name = "machine_code", nullable = false, unique = true, length = 100)
private String machineCode;
@Column(name = "serial_number", nullable = false, unique = true, length = 100)
private String serialNumber;
@Column(name = "device_identity", nullable = false, unique = true, length = 150)
private String deviceIdentity;
@Column(name = "connection_status", nullable = false, length = 20)
private String connectionStatus = "OFFLINE";
@Column(name = "operational_status", nullable = false, length = 20)
private String operationalStatus = "ACTIVE";
@Column(name = "firmware_version", length = 100)
private String firmwareVersion;
@Column(name = "last_ping_at")
private LocalDateTime lastPingAt;
@Column(name = "created_at", nullable = false, insertable = false, updatable = false)
private LocalDateTime createdAt;
@Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
private LocalDateTime updatedAt;
```

### MachineSlot

[`MachineSlot`](../backend/src/main/java/com/scentstation/entity/MachineSlot.java)

```java
@Table(
@Id
private Long id;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "machine_id", nullable = false)
private Machine machine;
@Column(name = "slot_number", nullable = false)
private Integer slotNumber;
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "product_id")
private Product product;
@Column(name = "capacity_ml", nullable = false, precision = 8, scale = 2)
private BigDecimal capacityMl;
@Column(name = "current_volume_ml", nullable = false, precision = 8, scale = 2)
private BigDecimal currentVolumeMl;
@Column(name = "low_stock_threshold_ml", nullable = false, precision = 8, scale = 2)
private BigDecimal lowStockThresholdMl;
@Enumerated(EnumType.STRING)
@Column(name = "status", nullable = false, length = 20)
private MachineSlotStatus status;
@Column(name = "created_at", nullable = false, updatable = false)
private LocalDateTime createdAt;
@Column(name = "updated_at", nullable = false)
private LocalDateTime updatedAt;
```

### MaintenanceLog

[`MaintenanceLog`](../backend/src/main/java/com/scentstation/entity/MaintenanceLog.java)

```java
@Table(name="maintenance_logs")
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
@Column(name="ticket_id", nullable=false) private Long ticketId;
@Column(name="performed_by_user_id") private Long performedByUserId;
@Column(nullable=false,length=100) private String action;
@Column(columnDefinition="TEXT") private String description;
@Column(name="created_at", nullable=false, updatable=false) private LocalDateTime createdAt;
```

### MaintenanceTicket

[`MaintenanceTicket`](../backend/src/main/java/com/scentstation/entity/MaintenanceTicket.java)

```java
@Table(name = "maintenance_tickets")
@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;
@Column(name="tenant_id", nullable=false) private Long tenantId;
@Column(name="machine_id", nullable=false) private Long machineId;
@Column(name="alert_id") private Long alertId;
@Column(name="reported_by_user_id") private Long reportedByUserId;
@Column(name="assigned_to_user_id") private Long assignedToUserId;
@Column(nullable=false, length=200) private String title;
@Column(columnDefinition="TEXT") private String description;
@Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
@Column(nullable=false, length=20) private MaintenancePriority priority;
@Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
@Column(nullable=false, length=30) private MaintenanceTicketStatus status;
@Column(name="opened_at", nullable=false) private LocalDateTime openedAt;
@Column(name="started_at") private LocalDateTime startedAt;
@Column(name="resolved_at") private LocalDateTime resolvedAt;
@Column(name="created_at", nullable=false, updatable=false) private LocalDateTime createdAt;
@Column(name="updated_at", nullable=false) private LocalDateTime updatedAt;
```

### Order

[`Order`](../backend/src/main/java/com/scentstation/entity/Order.java)

```java
@Table(name = "orders")
@Id
private Long id;
@Column(name = "tenant_id", nullable = false)
private Long tenantId;
@Column(name = "machine_id", nullable = false)
private Long machineId;
@Column(name = "slot_id", nullable = false)
private Long slotId;
@Column(name = "product_id", nullable = false)
private Long productId;
@Column(name = "product_name_snapshot", nullable = false, length = 200)
private String productNameSnapshot;
@Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
private BigDecimal unitPrice;
@Column(name = "currency", nullable = false, length = 3, columnDefinition = "CHAR(3)")
private String currency = DEFAULT_CURRENCY;
@Column(name = "status", nullable = false, length = 30)
private String status = STATUS_PENDING_PAYMENT;
@Column(name = "expires_at")
private LocalDateTime expiresAt;
@Column(name = "created_at", nullable = false, updatable = false)
private LocalDateTime createdAt;
@Column(name = "updated_at", nullable = false)
private LocalDateTime updatedAt;
private void initializeUtcTimestamps() {
private void updateUtcTimestamp() {
```

### Payment

[`Payment`](../backend/src/main/java/com/scentstation/entity/Payment.java)

```java
@Table(name = "payments", uniqueConstraints = {
@Id
private Long id;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "order_id", nullable = false)
private Order order;
@Column(name = "payment_ref", nullable = false, length = 150)
private String paymentRef;
@Column(nullable = false, length = 100)
private String provider;
@Column(nullable = false, precision = 12, scale = 2)
private BigDecimal amount;
@Column(nullable = false, length = 3)
private String currency = "VND";
@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 20)
private PaymentStatus status = PaymentStatus.PENDING;
@Column(name = "gateway_transaction_id", length = 150)
private String gatewayTransactionId;
@Column(name = "payload", columnDefinition = "json")
private String payload;
@Column(name = "paid_at")
private LocalDateTime paidAt;
@Column(name = "created_at", nullable = false, updatable = false)
private LocalDateTime createdAt;
@Column(name = "updated_at", nullable = false)
private LocalDateTime updatedAt;
private void initializeUtcTimestamps() {
private void updateUtcTimestamp() {
```

### Product

[`Product`](../backend/src/main/java/com/scentstation/entity/Product.java)

```java
@Table(name = "products", uniqueConstraints = @UniqueConstraint(name = "uq_products_tenant_sku", columnNames = {"tenant_id", "sku"}))
@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;
@Column(name = "tenant_id", nullable = false)
private Long tenantId;
@Column(nullable = false, length = 100)
private String sku;
@Column(nullable = false, length = 200)
private String name;
@Column(columnDefinition = "TEXT")
private String description;
@Column(name = "fragrance_notes", columnDefinition = "TEXT")
private String fragranceNotes;
@Column(name = "image_url", length = 500)
private String imageUrl;
@Column(nullable = false, precision = 12, scale = 2)
private BigDecimal price;
@Column(name = "volume_per_spray_ml", nullable = false, precision = 8, scale = 2)
private BigDecimal volumePerSprayMl;
@Column(nullable = false, length = 20)
private String status = "ACTIVE";
@Column(name = "created_at", insertable = false, updatable = false)
private LocalDateTime createdAt;
@Column(name = "updated_at", insertable = false, updatable = false)
private LocalDateTime updatedAt;
```

### Refill

[`Refill`](../backend/src/main/java/com/scentstation/entity/Refill.java)

```java
@Table(name = "refills")
@Id
private Long id;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "slot_id", nullable = false)
private MachineSlot slot;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "product_id", nullable = false)
private Product product;
@Column(name = "performed_by_user_id")
private Long performedByUserId;
@Column(name = "volume_added_ml", nullable = false, precision = 8, scale = 2)
private BigDecimal volumeAddedMl;
@Column(name = "notes", columnDefinition = "TEXT")
private String notes;
@Column(name = "refilled_at", nullable = false, updatable = false)
private LocalDateTime refilledAt;
@Column(name = "created_at", nullable = false, updatable = false)
private LocalDateTime createdAt;
private void initializeUtcTimestamps() {
```

### Role

[`Role`](../backend/src/main/java/com/scentstation/entity/Role.java)

```java
@Table(name = "roles")
@Id
private Long id;
@Column(name = "code", nullable = false, unique = true, length = 50)
private String code;
@Column(name = "name", nullable = false, length = 100)
private String name;
@Column(name = "description", length = 255)
private String description;
@Column(name = "created_at", nullable = false,
private LocalDateTime createdAt;
```

### SensorReading

[`SensorReading`](../backend/src/main/java/com/scentstation/entity/SensorReading.java)

```java
@Table(name = "sensor_readings")
@Id
private Long id;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "machine_id", nullable = false)
private Machine machine;
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "slot_id")
private MachineSlot slot;
@Column(name = "sensor_type", nullable = false, length = 50)
private String sensorType;
@Column(
private BigDecimal sensorValue;
@Column(name = "unit", length = 30)
private String unit;
@Column(name = "recorded_at", nullable = false)
private LocalDateTime recordedAt;
```

### Tenant

[`Tenant`](../backend/src/main/java/com/scentstation/entity/Tenant.java)

```java
@Table(name = "tenants")
@Id
private Long id;
@Column(name = "name", nullable = false, length = 150)
private String name;
@Column(name = "code", nullable = false, unique = true, length = 50)
private String code;
@Column(name = "status", nullable = false, length = 20)
private String status;
@Column(name = "created_at", nullable = false)
private LocalDateTime createdAt;
@Column(name = "updated_at", nullable = false)
private LocalDateTime updatedAt;
```

### User

[`User`](../backend/src/main/java/com/scentstation/entity/User.java)

```java
@Table(name = "users")
@Id
private Long id;
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "tenant_id")
private Tenant tenant;
@Column(name = "username", nullable = false, unique = true, length = 100)
private String username;
@Column(name = "email", nullable = false, unique = true, length = 255)
private String email;
@Column(name = "password_hash", nullable = false, length = 255)
private String passwordHash;
@Column(name = "must_change_password", nullable = false)
private boolean mustChangePassword = false;
@Column(name = "token_version", nullable = false)
private long tokenVersion = 0L;
@Column(name = "full_name", nullable = false, length = 150)
private String fullName;
@Column(name = "status", nullable = false, length = 20)
private String status;
@Column(
private LocalDateTime createdAt;
@Column(
private LocalDateTime updatedAt;
private Set<Role> roles = new HashSet<>();
```


## 5. Frontend và IoT

### frontend/src/pages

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
### frontend/src/services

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
### iot/simulator/src/main/java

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

 Thành phần trọng tâm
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

## 2. Thiết kế nhất quán dữ liệu
Đơn và lệnh liên kết qua order ID; command token UUID dùng tra cứu thiết bị. Lệnh vật lý và thanh toán có vòng đời độc lập. Biên bản xác minh được ghi qua audit_logs và maintenance_logs, không tạo bảng mới. Khóa refill dùng `DISABLED` cùng audit marker; không đồng nhất với vô hiệu hóa thông thường. Refill xác minh dùng transaction READ_COMMITTED, khóa khe, kiểm tra product/volume kỳ vọng và telemetry mới; sau ghi thành công mới cho phép bán theo trạng thái tính lại.

## 3. Luồng trạng thái khái niệm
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

## 4. Xử lý lỗi
Validation/role/tenant được kiểm tra trước ghi; khi mất kết nối sau POST, tải lại lịch sử và trạng thái trước retry. Không sửa MySQL trực tiếp để kết thúc đơn. Không dùng Last Result của lệnh khác làm bằng chứng. Xác minh đúng UUID, máy, khe, thời gian và lượng thực tế mô phỏng.
