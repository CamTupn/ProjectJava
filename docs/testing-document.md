# Tài liệu kiểm thử và kết quả

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Chiến lược
Unit/service kiểm tra nghiệp vụ; controller security kiểm tra role, validation; integration kiểm tra MySQL thật trong container tạm; MQTT integration kiểm tra broker thật; simulator unit/contract; frontend lint/build; E2E thủ công theo UAT.

## 2. Kết quả trước cleanup (ảnh/log nhóm ngày 12/12/2026)
| Hạng mục | Kết quả |
|---|---|
| Backend full regression | 1131 tests, 0 failures, 0 errors, 0 skipped |
| Simulator | 30 tests, 0 failures, 0 errors, 0 skipped |
| Frontend npm run build | exit 0; cảnh báo chunk 765.41 kB và ineffective dynamic import |
| Frontend npm run lint | exit 0 |
| DatabaseIntegrationTest | 4/4, MySQL 8.4 Testcontainers |
| Manual E2E | Đơn 6–9 thành công; 10 DEVICE_ERROR hoàn mock; 11 timeout trước hoàn mock; 12–13 timeout sau hoàn thành; 14 offline hoàn mock giữ UNCERTAIN; 15 expired; empty/refill và khóa khe đã demo |

Không dùng kết quả này để tuyên bố patch cleanup đã được test. Không có báo cáo test raw trong hai ZIP.

## 3. Chạy regression cách ly
Docker và broker đang chạy; tắt backend demo/simulator để tránh va chạm broker. Kiểm tra test profile, không ghi đè datasource sang DB thật. Từ backend, tạo JWT secret test và khai báo:
```powershell
$bytes = New-Object byte[] 64
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:TEST_JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
$env:RUN_INTEGRATION_TESTS='true'
$env:MQTT_INTEGRATION_TEST='true'
$env:MONITORING_SCHEDULER_ENABLED='false'
$env:DISPENSE_SCHEDULER_ENABLED='false'
$env:MQTT_BROKER_URL='tcp://127.0.0.1:1883'
$env:MQTT_USERNAME='scentstation-backend'
$env:MQTT_PASSWORD=Read-Host 'Backend MQTT password'
$env:MQTT_DEVICE_PASSWORD=Read-Host 'Device MQTT password'
.\mvnw.cmd clean test *> full-regression.log
$LASTEXITCODE
Get-Content full-regression.log -Tail 20
```
Các test MQTT yêu cầu broker đúng ACL và tài khoản thiết bị. Testcontainers tự tạo MySQL với port động, fixture riêng; Ryuk dọn container khi JVM kết thúc. Không dùng `scentstation_test` local cố định. Nếu skip >0, kiểm tra env flags. Nếu context fail, lọc Caused by từ log, không chỉnh dialect để che lỗi kết nối. Sau test dùng terminal mới để chạy demo tránh env scheduler false.

Simulator: `cd iot/simulator` rồi `.\mvnw.cmd clean test`. Frontend: `cd frontend` rồi `npm ci`, `npm run lint`, `npm run build`. Kiểm tra exit code mỗi lệnh.

## 4. Tiêu chí release
0 failure/error/skip cho full suite đã kích hoạt; UAT luồng chính và RBAC/tenant isolation; 21 bảng; git diff sạch và không secret; smoke test deploy riêng. Các test concurrency, idempotency, stale telemetry và late result không được thay bằng ảnh UI.


## 5. Danh mục test từ snapshot

### ScentstationBackendApplicationTests

[`ScentstationBackendApplicationTests`](../backend/src/test/java/com/scentstation/ScentstationBackendApplicationTests.java)

- `contextLoads`

### AlertControllerSecurityTest

[`AlertControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/AlertControllerSecurityTest.java)

- `authorizedRolesCanListAlerts`
- `authorizedRolesCanManageAlerts`
- `unauthorizedRolesCannotManageAlerts`
- `platformAdminCannotListTenantAlertsWithoutTenantSelection`
- `unauthenticatedUserShouldReceive401`
- `accountWithoutTenantCannotListAlerts`
- `accountWithoutTenantCannotManageAlerts`
- `crossTenantAlertCannotBeAcknowledged`
- `crossTenantAlertCannotBeResolved`
- `crossTenantAlertCannotBeDismissed`
- `invalidStatusShouldReturn400`
- `invalidAlertTransitionShouldReturn400`
- `clientCannotOverrideTenantId`
- `clientCannotOverrideTenantOrUserId`
- `platformAdminCanReadSelectedTenant`
- `tenantUserCannotOverrideAlertScope`
- `inventoryCanReadMachineOptionsWithinTenant`
- `inventoryCannotResolveTechnicalAlertThroughApi`

### AuditLogControllerSecurityTest

[`AuditLogControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/AuditLogControllerSecurityTest.java)

- `authorizedRolesCanReadAuditLogsAndDetail`
- `unauthorizedRolesCannotReadAuditLogs`
- `unauthenticatedRequestsReturnUnauthorized`
- `crossTenantAuditLogAccessReturnsForbidden`
- `invalidQueryParamReturnsBadRequest`
- `auditLogEndpointsAreAppendOnlyFromApi`

### AuthorizationTestControllerTest

[`AuthorizationTestControllerTest`](../backend/src/test/java/com/scentstation/controller/AuthorizationTestControllerTest.java)

- `brandAdminShouldAccessBrandAdminEndpoint`
- `technicianShouldNotAccessBrandAdminEndpoint`
- `technicianShouldAccessTechnicianEndpoint`
- `brandAdminShouldNotAccessTechnicianEndpoint`
- `platformAdminShouldAccessPlatformAdminEndpoint`
- `brandAdminShouldNotAccessPlatformAdminEndpoint`

### DashboardAndReportControllerSecurityTest

[`DashboardAndReportControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/DashboardAndReportControllerSecurityTest.java)

- `unauthenticated_returns401`
- `opsManager_forbiddenOnRevenueAndTenants`
- `brandAdmin_allowedOnRevenue_forbiddenOnTenants`
- `technician_allowedOperationalDashboards_butNotReports`
- `inventoryStaff_allowedOnlyInventoryAndOverview_forbiddenOnOthers`
- `superAdmin_allowedOnTenantsReport`
- `invalidFilter_returns400`
- `crossTenantAccess_returns403`

### DispenseControllerSecurityTest

[`DispenseControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/DispenseControllerSecurityTest.java)

- `technicianCanReadDispenseCommands`
- `inventoryStaffCannotReadDispenseCommands`
- `anonymousUserCannotReadDispenseCommands`

### HealthControllerTest

[`HealthControllerTest`](../backend/src/test/java/com/scentstation/controller/HealthControllerTest.java)

- `healthCheck_ShouldReturnUpStatus`

### InventoryControllerSecurityTest

[`InventoryControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/InventoryControllerSecurityTest.java)

- `listInventoryEnforcesRolePermissions`
- `listInventoryPassesMachineFilter`
- `authorizedRolesCanReadSlotInventoryAndTransactions`
- `unauthorizedRoleCannotReadSlotInventoryOrTransactions`
- `anonymousRequestsAreRejectedWith401`
- `nonNumericPathVariableReturns400`

### MachineControllerSecurityTest

[`MachineControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/MachineControllerSecurityTest.java)

- `authorizedRolesShouldAccessMachineList`
- `inventoryStaffShouldNotAccessMachineList`
- `authorizedRolesShouldAccessMachineDetail`
- `inventoryStaffShouldNotAccessMachineDetail`
- `adminRolesShouldCreateMachine`
- `nonAdminRolesShouldNotCreateMachine`
- `adminRolesShouldUpdateMachine`
- `nonAdminRolesShouldNotUpdateMachine`
- `adminRolesShouldDisableMachine`
- `nonAdminRolesShouldNotDeleteMachine`
- `authorizedRolesShouldUpdateOperationalStatus`
- `inventoryStaffShouldNotUpdateOperationalStatus`
- `authorizedRolesShouldUpdateConnectionStatus`
- `unauthorizedRolesShouldNotUpdateConnectionStatus`
- `manualOnlineStatusShouldReturn403`
- `nonAdminShouldNotSetDisabledStatus`
- `inaccessibleMachineShouldReturn404`
- `inaccessibleMachineConnectionUpdateShouldReturn404`
- `unauthenticatedUserShouldNotAccessMachineList`
- `unauthenticatedUserShouldNotAccessMachineDetail`
- `unauthenticatedUserShouldNotCreateMachine`
- `unauthenticatedUserShouldNotUpdateMachine`
- `unauthenticatedUserShouldNotDeleteMachine`
- `unauthenticatedUserShouldNotUpdateOperationalStatus`
- `unauthenticatedUserShouldNotUpdateConnectionStatus`

### MachineControllerTest

[`MachineControllerTest`](../backend/src/test/java/com/scentstation/controller/MachineControllerTest.java)

- `getAllMachines_ShouldReturnMachineList`
- `getMachineById_WhenNotFound_ShouldReturn404`

### MachineSlotControllerSecurityTest

[`MachineSlotControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/MachineSlotControllerSecurityTest.java)

- `authorizedRolesCanListSlots`
- `authorizedRolesCanGetSlotDetail`
- `createSlotEnforcesRolePermissions`
- `updateSlotEnforcesRolePermissions`
- `updateSlotStatusEnforcesRolePermissions`
- `disableSlotEnforcesRolePermissions`
- `unauthenticatedUserCannotListSlots`
- `unauthenticatedUserCannotGetSlotDetail`
- `unauthenticatedUserCannotCreateSlot`
- `unauthenticatedUserCannotUpdateSlot`
- `unauthenticatedUserCannotUpdateSlotStatus`
- `unauthenticatedUserCannotDisableSlot`
- `inaccessibleMachineReturnsNotFoundWhenListingSlots`
- `inaccessibleSlotReturnsNotFoundWhenReadingDetail`
- `inaccessibleMachineReturnsNotFoundWhenCreatingSlot`
- `inaccessibleSlotReturnsNotFoundWhenUpdatingConfiguration`
- `inaccessibleSlotReturnsNotFoundWhenUpdatingStatus`
- `inaccessibleSlotReturnsNotFoundWhenDisabling`
- `duplicateSlotNumberReturnsConflict`
- `disablingSlotWithRemainingInventoryReturnsConflict`
- `updatingDisabledSlotReturnsConflict`
- `invalidSlotStatusReturnsBadRequest`
- `invalidCapacityReturnsBadRequest`
- `serviceAccessDeniedReturnsForbidden`

### MachineSlotControllerTest

[`MachineSlotControllerTest`](../backend/src/test/java/com/scentstation/controller/MachineSlotControllerTest.java)

- `getSlotsReturnsListAndCount`
- `createSlotReturnsCreatedResponse`
- `technicianCannotCreateSlotConfiguration`
- `createSlotRejectsInvalidCapacityBeforeCallingService`

### MaintenanceTicketControllerSecurityTest

[`MaintenanceTicketControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/MaintenanceTicketControllerSecurityTest.java)

- `otherRolesCannotLoadTechnicianOptions`
- `deniedReaders`
- `readers`

### MockPaymentControllerTest

[`MockPaymentControllerTest`](../backend/src/test/java/com/scentstation/controller/MockPaymentControllerTest.java)

- `technicianCannotInvokeMockCallback`
- `unauthenticatedMockCallbackIsRejected`

### MonitoringControllerSecurityTest

[`MonitoringControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/MonitoringControllerSecurityTest.java)

- `authorizedRolesCanAccessMonitoring`
- `unauthorizedRolesCannotAccessMonitoring`
- `unauthenticatedUserShouldReceive401`
- `accountWithoutTenantShouldReceive403`
- `crossTenantMachineShouldReturn404`
- `crossTenantSensorReadingsShouldReturn404`
- `crossTenantDeviceEventsShouldReturn404`
- `clientCannotOverrideTenantId`
- `platformAdminCanReadSelectedTenantOnly`
- `tenantUserCannotOverrideScope`

### OrderControllerSecurityTest

[`OrderControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/OrderControllerSecurityTest.java)

- `authorizedRolesCanListAndViewOrders`
- `unauthorizedRolesCannotAccessOrders`
- `unauthenticatedUserIsRejected`
- `crossTenantOrderAccessReturnsForbidden`
- `clientCannotUpdateOrderStatusDirectly`

### PaymentControllerSecurityTest

[`PaymentControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/PaymentControllerSecurityTest.java)

- `operationsManagerCanReadPayments`
- `unauthorizedRoleCannotReadPayments`
- `invalidKioskTokenReturnsNotFound`
- `missingKioskTokenReturnsNotFound`
- `validKioskTokenAllowsAnonymousRead`
- `unauthenticatedUserCannotReadManagementPayments`
- `tokenForAnotherOrderCannotCreatePayment`
- `tokenForAnotherOrderCannotReadPayments`
- `missingKioskTokenCannotReadPayments`

### ReconciliationControllerSecurityTest

[`ReconciliationControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/ReconciliationControllerSecurityTest.java)

- `managersCanReadAndReconcile`

### RefillControllerSecurityTest

[`RefillControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/RefillControllerSecurityTest.java)

- `createRefillEnforcesRolePermissions`
- `anonymousCreateIsRejectedWith401`
- `invalidBodyIsRejectedWith400`
- `requestContractHasNoTenantOrProductField`
- `readRolesCanListAndGetRefills`
- `unauthorizedRoleCannotReadRefills`
- `anonymousReadIsRejectedWith401`
- `listWithoutSlotIdIsRejectedBeforeService`
- `listWithInvalidSlotIdTypeReturns400`
- `listWithInvalidLimitTypeReturns400`
- `listWithoutLimitUsesServiceDefault`

### TechnicalVerificationControllerSecurityTest

[`TechnicalVerificationControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/TechnicalVerificationControllerSecurityTest.java)

- `managersCanReadAndDecideNotSubmit`

### TenantControllerSecurityTest

[`TenantControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/TenantControllerSecurityTest.java)

- `superAdminShouldCreateTenant`
- `nonSuperAdminShouldNotCreateTenant`
- `unauthenticatedUserShouldNotCreateTenant`
- `createTenantShouldRejectDuplicateCode`
- `createTenantShouldRejectInvalidRequest`
- `adminShouldAccessTenantList`
- `employeeShouldNotAccessTenantList`
- `unauthenticatedUserShouldNotAccessTenantList`
- `crossTenantAccessShouldReturn404`
- `adminShouldAccessUpdateTenantEndpoint`
- `employeeShouldNotUpdateTenant`
- `crossTenantUpdateShouldReturn404`

### TenantControllerTest

[`TenantControllerTest`](../backend/src/test/java/com/scentstation/controller/TenantControllerTest.java)

- `getAllTenants_ShouldReturnTenantList`
- `getTenantById_ShouldReturnTenant`
- `getTenantById_WhenNotFound_ShouldReturn404`
- `getTenantById_WhenIdIsInvalid_ShouldReturn400`

### UserControllerSecurityTest

[`UserControllerSecurityTest`](../backend/src/test/java/com/scentstation/controller/UserControllerSecurityTest.java)

- `superAdminShouldAccessUserList`
- `brandAdminShouldAccessUserList`
- `operationsManagerShouldNotAccessUserList`
- `technicianShouldNotAccessUserList`
- `inventoryStaffShouldNotAccessUserList`
- `operationsManagerShouldNotAccessUserDetail`
- `technicianShouldNotUpdateUser`
- `inventoryStaffShouldNotLockUser`
- `operationsManagerShouldNotLockUser`
- `brandAdminShouldAccessUpdateStatusEndpoint`
- `unauthenticatedUserShouldNotAccessUserList`
- `authorizedAdminShouldCreateUser`
- `employeeShouldNotCreateUser`
- `unauthenticatedUserShouldNotCreateUser`
- `createUserShouldRejectInvalidRequest`

### JwtAuthenticationFilterTest

[`JwtAuthenticationFilterTest`](../backend/src/test/java/com/scentstation/filter/JwtAuthenticationFilterTest.java)

- `shouldAuthenticateValidToken`
- `shouldNotAuthenticateWithoutToken`
- `shouldIgnoreNonBearerAuthorization`
- `shouldRejectEmptyBearerToken`
- `shouldRejectInvalidToken`
- `shouldRejectExpiredToken`
- `shouldRejectTokenWithoutUserId`
- `shouldRejectTokenWithoutVersion`
- `shouldRejectOldTokenAfterPasswordChange`
- `shouldRejectOldTokenAfterPasswordReset`
- `shouldRejectFutureTokenVersion`
- `shouldRejectNonexistentUser`
- `shouldRejectUsernameMismatch`
- `shouldRejectLockedAccount`
- `shouldRejectInactiveAccount`
- `shouldRejectInactiveTenant`
- `shouldRejectUserWithoutRoles`
- `shouldRejectBrandAdminWithoutTenant`
- `shouldAuthenticatePlatformAdminWithoutTenant`
- `shouldRejectPlatformAdminWithTenant`
- `shouldUseRolesFromDatabase`
- `shouldBlockBusinessApiWhenPasswordChangeRequired`
- `shouldAllowProfileWhenPasswordChangeRequired`
- `shouldAllowChangePasswordWhenRequired`
- `shouldAllowLoginWhenPasswordChangeRequired`
- `shouldAllowOptionsWhenPasswordChangeRequired`
- `shouldBlockPostProfileWhenPasswordChangeRequired`
- `shouldBlockGetChangePasswordWhenRequired`
- `shouldBlockResetPasswordWhenPasswordChangeRequired`
- `shouldAuthenticateNewTokenAfterPasswordChange`

### AuditLogIntegrationTest

[`AuditLogIntegrationTest`](../backend/src/test/java/com/scentstation/integration/AuditLogIntegrationTest.java)

- `cleanUp`
- `createUserAndStatusChangePersistAuditLogsWithWhitelistedJsonAndNoOpGuard`
- `refillCreatesAuditLogAndFailedRefillLeavesNoAuditLog`
- `globalAuditLogIsVisibleToSuperAdminAndBlockedForBrandAdmin`
- `auditFailureRollsBackBusinessMutation`
- `auditInsertFailureRollsBackRefillInSharedTransaction`

### AuthenticationIntegrationTest

[`AuthenticationIntegrationTest`](../backend/src/test/java/com/scentstation/integration/AuthenticationIntegrationTest.java)

- `shouldLoginWithUsername`
- `shouldLoginWithEmail`
- `shouldRejectIncorrectPassword`
- `shouldRejectUnknownUser`
- `shouldRejectInvalidLoginRequest`
- `validJwtShouldAccessProtectedApi`
- `missingJwtShouldReturn401`
- `invalidJwtShouldReturn401`
- `tamperedJwtShouldReturn401`
- `shouldCreateTenantAndBrandAdminThenLogin`
- `createdUserPasswordShouldBeHashedWithBCrypt`
- `brandAdminShouldCreateEmployeeInOwnTenant`
- `shouldRejectDuplicateEmail`
- `shouldRejectDuplicateUsername`
- `technicianShouldNotAccessUserManagement`
- `brandAdminShouldNotCreatePlatformSuperAdmin`
- `brandAdminShouldNotReadAnotherTenantUser`
- `lockedUserShouldNotLogin`
- `lockedUserExistingJwtShouldBeRejected`
- `brandAdminShouldNotCreateTenant`
- `publicRegistrationShouldNotBeAllowed`

### BusinessFlowIntegrationTest

[`BusinessFlowIntegrationTest`](../backend/src/test/java/com/scentstation/integration/BusinessFlowIntegrationTest.java)

- `shouldCompleteBusinessConfigurationFlow`
- `shouldRecordInitialInventoryTransaction`
- `shouldRejectCrossTenantLocationAccess`
- `shouldRejectCrossTenantProductAccess`
- `shouldRejectCrossTenantMachineAccess`
- `shouldRejectCrossTenantSlotAccess`
- `shouldRejectProductAssignmentFromAnotherTenant`
- `shouldRejectDuplicateSlotNumber`
- `technicianShouldReadButNotCreateMachineSlot`
- `inventoryStaffShouldCreateSlotButNotDisableIt`
- `shouldRejectDisablingSlotWithRemainingInventory`
- `shouldSoftDisableEmptySlot`
- `platformAdminShouldReadResourcesAcrossTenants`
- `protectedBusinessEndpointsShouldRequireJwt`

### DashboardReportingIntegrationTest

[`DashboardReportingIntegrationTest`](../backend/src/test/java/com/scentstation/integration/DashboardReportingIntegrationTest.java)

- `payment`
- `command`
- `login`
- `paid`

### DatabaseIntegrationTest

[`DatabaseIntegrationTest`](../backend/src/test/java/com/scentstation/integration/DatabaseIntegrationTest.java)

- `applicationContextShouldLoad`
- `shouldConnectToTestDatabase`
- `shouldContainAllRequiredTables`
- `shouldConnectToMySqlServer`

### DispenseIntegrationTest

[`DispenseIntegrationTest`](../backend/src/test/java/com/scentstation/integration/DispenseIntegrationTest.java)

- `cleanUp`
- `shouldUseTestDatabaseAndDisableScheduler`
- `shouldPersistDispenseCommand`
- `shouldRejectDuplicateOrderCommand`
- `shouldRejectSecondOrderOnBusySlot`
- `shouldRollbackCommandCreation`
- `shouldPreventConcurrentDuplicateOrderCommands`
- `shouldPreventConcurrentOrdersOnSameSlot`
- `shouldAllowOnlyOneWorkerToClaimCommand`

### DispenseMqttIntegrationTest

[`DispenseMqttIntegrationTest`](../backend/src/test/java/com/scentstation/integration/DispenseMqttIntegrationTest.java)

- `shouldCompleteSuccessfulDispenseThroughRealMqtt`
- `shouldIgnoreDuplicateResultThroughRealMqtt`
- `shouldRecordFailedDispenseThroughRealMqtt`
- `cleanUp`

### InventoryIntegrationTest

[`InventoryIntegrationTest`](../backend/src/test/java/com/scentstation/integration/InventoryIntegrationTest.java)

- `createFixture`
- `cleanUp`
- `sameExecutionDeliveredConcurrentlyIsDeductedExactlyOnce`
- `concurrentRefillsNeverExceedCapacity`
- `rejectedDeductionRollsBackEverything`
- `refillIsRejectedWhileACommandIsUnreconciledAndLeavesNoRows`
- `refillRejectedWhenPendingOrderIsActive`
- `refillRejectedWhenOrderIsPaid`
- `refillRejectedWhenOrderIsDispensing`
- `refillAllowedWhenPendingOrderHasExpired`
- `refillAllowedWhenOrderIsCompleted`
- `concurrentOrderAndRefillPreserveConsistency`

### MaintenanceIntegrationTest

[`MaintenanceIntegrationTest`](../backend/src/test/java/com/scentstation/integration/MaintenanceIntegrationTest.java)

- `login`
- `manager`
- `tech`

### MonitoringIntegrationTest

[`MonitoringIntegrationTest`](../backend/src/test/java/com/scentstation/integration/MonitoringIntegrationTest.java)

- `setup`
- `cleanup`
- `heartbeatReconnectResolvesOfflineAlertAndPreservesOperationalStatus`
- `invalidIdentityDoesNotChangeMachine`
- `staleHeartbeatDoesNotOverwriteLatestTimestamp`
- `telemetryPersistsWithoutChangingInventory`
- `invalidTelemetryIdentityDoesNotPersistReading`
- `repeatedInventoryMismatchCreatesOnlyOneActiveAlert`
- `liquidLevelTelemetryCreatesInventoryMismatchAlert`
- `faultPersistsEventsAndDeduplicatesActiveAlert`
- `stockTransitionsFromLowToEmptyToRecovered`
- `actualRefillCommitsAndResolvesLowStockThroughListener`
- `rolledBackRefillDoesNotResolveAlertOrChangeStock`
- `actualTenantIsolationProtectsMachineAndAlert`
- `alertLifecyclePersistsAndRejectsInvalidTransition`
- `heartbeatTimeoutShouldMarkMachineOfflineAndCreateAlert`
- `repeatedHeartbeatTimeoutShouldNotDuplicateAlert`
- `recentHeartbeatShouldKeepMachineOnline`
- `heartbeatAfterTimeoutShouldResolveOfflineAlert`
- `faultAlertReferencesPersistedDeviceEvent`
- `criticalDeviceFaultPreservesCriticalSeverity`
- `invalidFaultIdentityDoesNotPersistEventOrAlert`
- `deviceFaultDoesNotChangeMachineOperationalStatus`
- `alertFiltersAndOptionsAreTenantScoped`

### MonitoringMqttIntegrationTest

[`MonitoringMqttIntegrationTest`](../backend/src/test/java/com/scentstation/integration/MonitoringMqttIntegrationTest.java)

- `setup`
- `heartbeatRestoresConnectionAndResolvesOfflineAlert`
- `temperatureTelemetryPersistsWithoutChangingInventory`
- `liquidLevelCreatesOneMismatchWithoutOverwritingInventory`
- `errorFaultPersistsEventAndKeepsFirstEventOnDuplicates`
- `criticalFaultPreservesCriticalSeverity`
- `wrongIdentityIsRejectedWhileValidMessageIsProcessed`
- `cleanup`

### MqttGatewayIntegrationTest

[`MqttGatewayIntegrationTest`](../backend/src/test/java/com/scentstation/integration/MqttGatewayIntegrationTest.java)

- `publishesCommandThroughRealBroker`

### OrderConcurrencyIntegrationTest

[`OrderConcurrencyIntegrationTest`](../backend/src/test/java/com/scentstation/integration/OrderConcurrencyIntegrationTest.java)

- `createFixture`
- `cleanUp`
- `concurrentOrdersOnSameSlotOnlyOneSucceeds`
- `activePendingOrderBlocksAnotherOrder`
- `paidOrderBlocksAnotherOrder`
- `dispensingOrderBlocksAnotherOrder`
- `expiredPendingOrderDoesNotBlockNewOrder`
- `completedOrderDoesNotBlockNewOrder`
- `concurrentOrdersOnDifferentSlotsBothSucceed`
- `catalogHidesSlotAfterOrderCreated`
- `catalogShowsSlotWhenPendingOrderExpired`
- `catalogShowsSlotWhenOrderCompleted`
- `recoveryDetectsStalledPaidOrder`
- `recoveryDetectsStalledDispensingOrder`
- `recoveryIgnoresRecentlyPaidOrder`
- `recoveryIgnoresOrderWithDispenseCommand`
- `recoveryIgnoresTerminalAndReviewOrders`
- `recoveryDetectionDoesNotModifyBusinessData`

### OrderWorkflowIntegrationTest

[`OrderWorkflowIntegrationTest`](../backend/src/test/java/com/scentstation/integration/OrderWorkflowIntegrationTest.java)

- `createFixture`
- `cleanUp`
- `createOrderIssuesTokenAndPreservesInventory`
- `successfulPaymentAutomaticallyCreatesDispenseCommand`
- `completeWorkflowDeductsInventoryAndCompletesOrder`
- `duplicatePaymentCallbackDoesNotCreateSecondCommand`
- `duplicateDispenseResultDoesNotDeductInventoryTwice`
- `failedPaymentDoesNotCreateDispenseCommand`
- `lateSuccessfulPaymentMovesOrderToReview`
- `failedDispenseDoesNotDeductInventory`
- `uncertainDispenseMovesOrderToReviewWithoutDeduction`
- `validKioskTokenAllowsReadingOwnOrder`
- `missingKioskTokenCannotReadOrder`
- `tamperedKioskTokenCannotReadOrder`
- `tokenForAnotherOrderCannotReadExistingOrder`
- `validKioskTokenAllowsCreatingPayment`
- `validKioskTokenAllowsReadingOwnPayments`
- `tokenForAnotherOrderCannotAccessPayments`
- `anonymousUserCannotAccessManagementApis`
- `refillAfterCompletedOrderPreservesInventoryConsistency`
- `refillDuringDispensingIsRejectedWithoutInventoryChanges`
- `uncertainDispenseBlocksRefillAndNewCustomerOrder`

### PaymentIntegrationTest

[`PaymentIntegrationTest`](../backend/src/test/java/com/scentstation/integration/PaymentIntegrationTest.java)

- `cleanUp`
- `brandAdminCanReadOwnTenantPayment`
- `brandAdminCannotReadOtherTenantPayment`
- `operationsManagerCanReadOwnTenantPayment`
- `platformAdminCanReadPayment`
- `brandAdminCannotListOtherTenantPayments`
- `brandAdminCanListOwnTenantPayments`

### ReconciliationIntegrationTest

[`ReconciliationIntegrationTest`](../backend/src/test/java/com/scentstation/integration/ReconciliationIntegrationTest.java)



### TechnicalVerificationIntegrationTest

[`TechnicalVerificationIntegrationTest`](../backend/src/test/java/com/scentstation/integration/TechnicalVerificationIntegrationTest.java)



### MqttGatewayTest

[`MqttGatewayTest`](../backend/src/test/java/com/scentstation/mqtt/MqttGatewayTest.java)



### MqttMessageRouterTest

[`MqttMessageRouterTest`](../backend/src/test/java/com/scentstation/mqtt/MqttMessageRouterTest.java)

- `send`
- `sendRaw`

### MqttSubscriberTest

[`MqttSubscriberTest`](../backend/src/test/java/com/scentstation/mqtt/MqttSubscriberTest.java)

- `registersCallbackAndConnectsBeforeSubscribing`
- `subscribesAgainAfterReconnect`
- `splitModeSubscribesOnlyToStatus`
- `dedicatedEventLaneRoutesOnlyNonRetainedEvents`

### HeartbeatMonitorTest

[`HeartbeatMonitorTest`](../backend/src/test/java/com/scentstation/scheduler/HeartbeatMonitorTest.java)

- `shouldMarkTimedOutMachineOffline`
- `shouldDoNothingWhenNoMachineTimedOut`
- `shouldSkipMachineWhenNotFoundAfterLock`
- `shouldSkipMachineAlreadyOffline`
- `shouldSkipMachineWithRecentHeartbeatAfterLock`
- `shouldSkipMachineWithNullLastPing`
- `shouldPreserveOperationalStatus`
- `shouldNotCreateAnotherAlertForOfflineMachine`

### InventoryAlertEventHandlerTest

[`InventoryAlertEventHandlerTest`](../backend/src/test/java/com/scentstation/scheduler/InventoryAlertEventHandlerTest.java)

- `inventoryChanged_shouldReconcileCorrectSlot`
- `multipleEvents_shouldReconcileCorrespondingSlots`
- `reconciliationFails_shouldNotPropagateException`
- `listenerShouldUseAfterCommitPhase`

### StockAlertJobTest

[`StockAlertJobTest`](../backend/src/test/java/com/scentstation/scheduler/StockAlertJobTest.java)

- `noSlots_shouldNotReconcileAnything`
- `singleSlot_shouldReconcileSlot`
- `multipleSlots_shouldReconcileAllSlots`
- `oneSlotFails_shouldContinueWithRemainingSlots`
- `shouldProcessCandidatesInRepositoryOrder`

### KioskTokenServiceTest

[`KioskTokenServiceTest`](../backend/src/test/java/com/scentstation/security/KioskTokenServiceTest.java)

- `acceptsTokenIssuedForSameOrder`
- `rejectsTokenForAnotherOrderOrTamperedToken`
- `rejectsMissingToken`
- `rejectsMissingSecret`
- `rejectsModifiedExpiration`
- `rejectsInvalidOrderId`
- `rejectsExpiredTokenWithValidSignature`
- `acceptsUnexpiredTokenWithValidSignature`
- `rejectsTokenSignedWithDifferentSecret`
- `rejectsShortSecret`
- `rejectsMalformedTokens`
- `rejectsOversizedToken`
- `rejectsInvalidOrderIdDuringVerification`

### AlertAccessPolicyTest

[`AlertAccessPolicyTest`](../backend/src/test/java/com/scentstation/service/AlertAccessPolicyTest.java)



### AlertServiceTest

[`AlertServiceTest`](../backend/src/test/java/com/scentstation/service/AlertServiceTest.java)

- `createIfAbsent_shouldCreateWhenNoActiveAlert`
- `createIfAbsent_shouldNotDuplicateWhenActiveAlertExists`
- `acknowledge_fromOpen_shouldSucceed`
- `acknowledge_fromResolved_shouldThrowBadRequest`
- `acknowledge_otherTenant_shouldReturnNotFound`
- `createIfAbsent_shouldLinkDeviceEventAndPreserveSeverity`
- `createIfAbsent_shouldRejectEventFromAnotherMachine`
- `createIfAbsent_shouldKeepOriginalDeviceEventWhenDuplicate`
- `inventoryCannotResolveTechnicalAlert`
- `technicianCannotDismissAlert`

### AnalyticsScopeServiceTest

[`AnalyticsScopeServiceTest`](../backend/src/test/java/com/scentstation/service/AnalyticsScopeServiceTest.java)

- `superAdmin_globalAndTenantFilter_allowed`
- `superAdmin_nonExistentTenant_throwsNotFound`
- `brandAdmin_crossTenantRejected_andOwnMachineVerified`
- `operationsManager_noFinancialAccess`
- `technician_dashboardAccessAndOnlyOwnMaintenance`
- `inventoryStaff_onlyInventory`
- `resolveDateRange_convertsHoChiMinhHalfOpenToUtc`
- `resolveDateRange_validatesInvalidRanges`
- `locationScopeRejectsForeignTenantAndWrongMachine`
- `superAdminLocationInfersTenantAndRejectsMismatch`
- `dashboardPermissionMatrixForAllFiveRoles`

### AuditLogServiceTest

[`AuditLogServiceTest`](../backend/src/test/java/com/scentstation/service/AuditLogServiceTest.java)

- `userUpdateRecordsOnlyChangeFlags`
- `passwordAuditHasNoSnapshot`
- `recordUserCreated_usesTargetTenantAndExcludesSecrets`
- `recordUserStatusChanged_recordsOldAndNewStatus`
- `recordUserStatusChanged_rejectsNoOpStatus`
- `recordSlotRefilled_recordsVolumesAndRefillMetadata`
- `record_stripsForbiddenAndNonWhitelistedKeys`
- `getAuditLogs_superAdminCanQueryGlobalAndTenantFilterWithDefaultSort`
- `getAuditLogs_brandAdminForcedToOwnTenantAndBlockedFromCrossTenantFilter`
- `getAuditLogs_rejectsInvalidFilterParameters`
- `getAuditLogById_deniesBrandAdminOnGlobalOrCrossTenantLog`
- `getAuditLogById_deniesNonAuditRolesAndReturnsNotFoundWhenMissing`
- `record_rejectsForgedActorAndForeignTenant`
- `record_rejectsSecretsDisguisedAsAllowedFields`
- `getAuditLogById_filtersLegacySnapshotKeysAndValues`
- `reconciliationAuditKeepsStructuredEvidenceAndDropsUnapprovedFields`
- `reconciliationAuditRejectsInvalidStatusAndNegativeVolume`
- `reconciliationAuditRejectsCrossTenantAndForgedActor`

### AuthServiceTest

[`AuthServiceTest`](../backend/src/test/java/com/scentstation/service/AuthServiceTest.java)

- `loginWithUsernameShouldReturnAuthResponse`
- `loginWithEmailShouldReturnAuthResponse`
- `loginWithUnknownAccountShouldThrowException`
- `loginWithWrongPasswordShouldThrowException`
- `loginWithLockedAccountShouldThrowException`
- `loginWithInactiveAccountShouldThrowException`
- `loginWithoutTenantShouldReturnNullTenantCode`
- `loginShouldIncludeTokenVersionInJwt`
- `loginWithInactiveTenantShouldThrowException`

### DashboardServiceTest

[`DashboardServiceTest`](../backend/src/test/java/com/scentstation/service/DashboardServiceTest.java)

- `machines_separatesConnectionAndOperationalStatus`
- `revenue_usesBigDecimal_keepsRefundedSeparate_andHandlesEmpty`
- `dispense_separatesUncertainAndProcessing_handlesZeroDenominator`
- `inventory_mutuallyExclusiveCountsAndRefillList`
- `maintenance_technicianScopedToOwnTickets`
- `overview_opsManagerDoesNotReceiveRevenue_andRevenueEndpointDenied`
- `machineDashboardForwardsLocationToRepository`
- `overview_technicianGetsMachinesDispenseAndOwnMaintenanceOnly`
- `overview_inventoryStaffGetsInventoryOnly`
- `overview_adminRolesReceiveAllSections`

### DispenseDispatchWorkerTest

[`DispenseDispatchWorkerTest`](../backend/src/test/java/com/scentstation/service/DispenseDispatchWorkerTest.java)

- `publishesCommandWhenClaimSucceeds`
- `doesNotPublishWhenClaimFails`
- `doesNotPublishSameCommandTwice`
- `marksCommandUncertainWhenPublishFails`
- `skipsDispatchWhenPublisherIsUnavailable`
- `doesNothingWhenNoPendingCommandsExist`

### DispenseReconciliationServiceTest

[`DispenseReconciliationServiceTest`](../backend/src/test/java/com/scentstation/service/DispenseReconciliationServiceTest.java)



### DispenseServiceTest

[`DispenseServiceTest`](../backend/src/test/java/com/scentstation/service/DispenseServiceTest.java)

- `createsCommandWhenAllChecksPass`
- `rejectsUnpaidOrder`
- `rejectsOfflineMachine`
- `rejectsDisabledMachine`
- `rejectsUnavailableSlot`
- `rejectsInsufficientVolume`
- `rejectsWrongProduct`
- `rejectsInactiveProduct`
- `rejectsIncorrectRequestedVolume`
- `rejectsCrossTenantOrder`
- `rejectsDuplicateOrderCommand`
- `rejectsBusySlot`
- `claimsPendingCommandWhenOrderIsDispensing`
- `doesNotClaimPaidOrderBeforeDispensing`
- `doesNotClaimAlreadySentCommand`
- `acknowledgesCommandFromCorrectMachine`
- `rejectsAckFromAnotherMachine`
- `ignoresDuplicateAck`
- `recordsSuccessfulExecution`
- `resultLocksParentsBeforeCommand`
- `diagnosticResultDoesNotLockOrder`
- `diagnosticFailureDoesNotDeductStock`
- `recordsFailedExecutionWithZeroVolume`
- `rejectsSuccessWithWrongVolume`
- `rejectsFailedResultWithNonZeroVolume`
- `rejectsNegativeVolume`
- `rejectsResultFromAnotherMachine`
- `rejectsResultBeforeDispatch`
- `doesNotCreateDuplicateExecution`
- `acceptsLateResultAfterTimeout`
- `marksTimedOutCommandUncertain`
- `doesNotTimeoutRecentCommand`
- `doesNotOverwriteSuccessfulCommandOnTimeout`
- `marksPublishFailureUncertainWithoutExecution`
- `allowsSameTenantCommandAccess`
- `rejectsCrossTenantCommandAccess`
- `rejectsCrossTenantExecutionAccess`
- `allowsPlatformSuperAdminAccess`
- `rejectsDispatchWhenMachineBecomesOffline`
- `rejectsDispatchWhenSlotBecomesUnavailable`
- `rejectsDispatchWhenProductBecomesInactive`
- `cancelsExpiredPendingCommand`
- `doesNotCancelRecentPendingCommand`
- `doesNotCancelAlreadySentCommand`
- `doesNotClaimExpiredPendingCommand`
- `doesNotClaimCommandWithoutCreatedAt`
- `matchingLateDeviceResultDoesNotPublishApprovedTechnicalOutcome`
- `conflictingLateDeviceResultCannotOverwriteApprovedTechnicalOutcome`

### DispenseTimeoutJobTest

[`DispenseTimeoutJobTest`](../backend/src/test/java/com/scentstation/service/DispenseTimeoutJobTest.java)

- `marksSentCommandUncertainAfterTimeout`
- `marksAcknowledgedCommandAfterTimeout`
- `leavesRecentCommandUntouched`
- `skipsCommandWithoutSentTimestamp`
- `doesNothingWhenNoCommandsExist`
- `continuesProcessingWhenOneCommandFails`
- `cancelsPendingCommandOlderThanFiveMinutes`
- `leavesRecentPendingCommandUntouched`

### InventoryServiceTest

[`InventoryServiceTest`](../backend/src/test/java/com/scentstation/service/InventoryServiceTest.java)

- `getInventoryIsScopedToTheCallersTenant`
- `getInventoryForPlatformAdminHasNoTenantFilter`
- `getInventoryRejectsTenantLessNonPlatformUser`
- `getSlotInventoryReturnsSlot`
- `getTransactionsReturnsHistoryNewestFirstWithLimit`
- `getTransactionsRejectsInvalidLimit`
- `otherTenantCannotSeeSlotInventoryOrTransactions`
- `platformAdminCanReadAnyTenantsSlot`
- `rolesOutsideTheReadSetAreDenied`
- `successfulDispenseDeductsStockAndRecordsTransaction`
- `diagnosticSprayIsRecordedAsDiagnosticSpray`
- `duplicateExecutionDoesNotDeductTwice`
- `unknownExecutionIsRejected`
- `failedOrUncertainExecutionDoesNotChangeStock`
- `inconsistentExecutionIsRejected`
- `executionOfAnotherMachineIsRejected`
- `stockNeverGoesNegative`
- `deductionBelowThresholdMarksLowStock`
- `deductionToZeroMarksEmpty`
- `deductionDoesNotOverwriteErrorStatus`
- `hasUnreconciledCommandsReflectsRepositoryCount`
- `statusRulesFollowVolumeAndThreshold`

### InventoryTestData

[`InventoryTestData`](../backend/src/test/java/com/scentstation/service/InventoryTestData.java)



### JwtServiceTest

[`JwtServiceTest`](../backend/src/test/java/com/scentstation/service/JwtServiceTest.java)

- `shouldGenerateTokenSuccessfully`
- `shouldExtractCustomClaims`
- `shouldReturnTrueForValidToken`
- `shouldReturnFalseForWrongUsername`
- `shouldReturnFalseForTamperedToken`
- `shouldDetectExpiredToken`
- `shouldExtractTokenVersion`
- `shouldReturnNullWhenTokenVersionIsMissing`
- `shouldExtractInitialTokenVersion`

### KioskCatalogServiceTest

[`KioskCatalogServiceTest`](../backend/src/test/java/com/scentstation/service/KioskCatalogServiceTest.java)

- `getAvailableProducts_returnsOnlyOrderableActiveProducts`
- `getAvailableProducts_throwsWhenMachineOffline`
- `getAvailableProducts_throwsWhenMachineNotFound`
- `getAvailableProducts_excludesUnreconciledSlot`
- `getAvailableProducts_returnsEmptyWhenAllSlotsBlocked`
- `getAvailableProducts_excludesCrossTenantProduct`
- `getAvailableProducts_throwsWhenMachineInactive`
- `getAvailableProducts_excludesInvalidSprayVolume`
- `getAvailableProducts_excludesSlotWithoutProduct`
- `getAvailableProducts_excludesSlotWithActiveOrder`
- `getAvailableProducts_returnsEmptyWhenAllSlotsReserved`
- `getAvailableProducts_skipsActiveOrderQueryForUnreconciledSlot`

### LocationAuditTest

[`LocationAuditTest`](../backend/src/test/java/com/scentstation/service/LocationAuditTest.java)



### MachineServiceTest

[`MachineServiceTest`](../backend/src/test/java/com/scentstation/service/MachineServiceTest.java)

- `createMachine_ByBrandAdmin_DefaultsOfflineAndActive`
- `createMachine_WithDuplicateMachineCode_Throws409`
- `createMachine_WithOtherTenantLocation_Throws404`
- `updateOperationalStatus_DoesNotModifyConnectionStatus`
- `updateConnectionStatus_ByTechnician_UpdatesConnectionOnly`
- `softDelete_SetsOperationalStatusDisabled`
- `inventoryStaff_CannotAccessMachines`
- `updateConnectionStatus_ByTechnician_ToOnline_Throws403`
- `updateOperationalStatus_ByTechnician_ToDisabled_Throws403`
- `updateOperationalStatus_ByTechnician_ReenableDisabled_Throws403`
- `updateOperationalStatus_ByBrandAdmin_ReenableDisabled_Success`
- `updateConnectionStatus_ByBrandAdmin_Throws403`
- `updateOperationalStatus_OtherTenantMachine_Throws404`
- `deleteMachine_OtherTenantMachine_Throws404`
- `updateOperationalStatus_InvalidStatus_ThrowsException`
- `createMachine_WithDuplicateSerialNumber_Throws409`
- `createMachine_WithDuplicateDeviceIdentity_Throws409`
- `createMachine_WithInactiveLocation_Throws409`
- `createMachine_ByBrandAdmin_ForOtherTenant_Throws403`
- `updateMachine_OtherTenantMachine_Throws404`
- `updateMachine_WithOtherTenantLocation_Throws404`
- `getAll_ByBrandAdmin_OnlySearchOwnTenant`
- `getAll_ByPlatformAdmin_SearchAllTenants`
- `getAll_RequestOtherTenant_Throws404`
- `getById_OtherTenantMachine_Throws404`
- `getAll_FilterByConnectionStatus`
- `getAll_FilterByOperationalStatus`
- `getAll_FilterByLocationId`
- `getAll_InvalidConnectionStatus_ThrowsException`
- `updateMachine_ValidRequest_Success`
- `updateMachine_DuplicateMachineCode_Throws409`
- `updateMachine_DuplicateSerialNumber_Throws409`
- `updateMachine_DuplicateDeviceIdentity_Throws409`
- `updateConnectionStatus_InvalidStatus_ThrowsException`
- `updateConnectionStatus_OtherTenantMachine_Throws404`
- `updateConnectionStatus_ByOperationsManager_Throws403`
- `updateConnectionStatus_ByInventoryStaff_Throws403`
- `updateConnectionStatus_ByPlatformAdmin_ToOffline_Success`
- `updateConnectionStatus_ByPlatformAdmin_ToOnline_Throws403`

### MachineSlotServiceTest

[`MachineSlotServiceTest`](../backend/src/test/java/com/scentstation/service/MachineSlotServiceTest.java)

- `createSlotCalculatesEmptyStatusAndStoresInitialVolume`
- `createSlotRecordsNonZeroInitialVolumeAsInventoryAdjustment`
- `createSlotRejectsProductFromAnotherTenant`
- `createSlotRejectsDuplicateSlotNumber`
- `createSlotRejectsThresholdAboveCapacity`
- `updateSlotDoesNotAllowCapacityBelowCurrentVolume`
- `updateSlotPreservesCurrentVolumeAndRecalculatesStatus`
- `disableSlotRefusesToDiscardRemainingInventory`
- `disableSlotSoftDisablesAnEmptySlot`
- `updateSlotStatusRecalculatesInventoryStatuses`
- `listSlotsRejectsCrossTenantProductReference`
- `tenantCannotReadAnotherTenantsSlot`
- `createSlotRejectsPositiveInventoryWithoutProduct`
- `createSlotRejectsInactiveProduct`
- `updateSlotRejectsProductChangeWhileInventoryRemains`
- `updateSlotRejectsProductRemovalWhileInventoryRemains`
- `updateSlotAllowsProductChangeWhenEmpty`
- `createSlotRejectsDisabledMachine`
- `updateSlotRejectsDisabledMachine`
- `updateSlotStatusRejectsDisabledMachine`
- `createSlotRejectsNegativeThreshold`
- `createSlotRejectsZeroCapacity`
- `createSlotRejectsNegativeCurrentVolume`
- `createSlotRejectsCurrentVolumeAboveCapacity`
- `updateSlotPreservesErrorStatus`
- `updateSlotRejectsDisabledSlot`
- `updateSlotStatusRejectsDisabledSlot`
- `disableSlotIsIdempotent`
- `updateSlotStatusRejectsInvalidStatus`
- `tenantCannotCreateSlotOnAnotherTenantsMachine`
- `tenantCannotListSlotsOfAnotherTenantsMachine`
- `tenantCannotUpdateAnotherTenantsSlot`
- `tenantCannotUpdateAnotherTenantsSlotStatus`
- `tenantCannotDisableAnotherTenantsSlot`
- `updateSlotRejectsProductFromAnotherTenant`
- `superAdminCanReadSlotFromAnotherTenant`
- `superAdminCannotAssignProductFromDifferentTenant`
- `technicianCannotCreateSlot`
- `technicianCannotUpdateSlotConfiguration`
- `technicianCannotDisableSlot`
- `inventoryStaffCannotDisableSlot`
- `inventoryStaffCannotUpdateSlotStatus`

### MaintenanceTicketServiceTest

[`MaintenanceTicketServiceTest`](../backend/src/test/java/com/scentstation/service/MaintenanceTicketServiceTest.java)

- `actor`

### MonitoringServiceTest

[`MonitoringServiceTest`](../backend/src/test/java/com/scentstation/service/MonitoringServiceTest.java)

- `processHeartbeat_validReconnect_shouldSetOnlineAndResolveOfflineAlert`
- `processHeartbeat_wrongDeviceIdentity_shouldIgnore`
- `processDeviceFault_shouldPersistEventAndPassSeverityToAlert`
- `processDeviceFault_wrongIdentity_shouldNotPersistOrCreateAlert`

### OrderEventHandlerTest

[`OrderEventHandlerTest`](../backend/src/test/java/com/scentstation/service/OrderEventHandlerTest.java)

- `onPaymentResult_dispatchesWhenPlanReturned`
- `onPaymentResult_doesNotDispatchWhenNoPlanReturned`
- `onDispenseResult_delegatesToOrderService`
- `reconciliationFailureMarksReviewThroughSeparateServiceCall`

### OrderExpiryJobTest

[`OrderExpiryJobTest`](../backend/src/test/java/com/scentstation/service/OrderExpiryJobTest.java)

- `expireOrders_delegatesToOrderService`

### OrderIncidentClassifierTest

[`OrderIncidentClassifierTest`](../backend/src/test/java/com/scentstation/service/OrderIncidentClassifierTest.java)



### OrderMapperExpiryTest

[`OrderMapperExpiryTest`](../backend/src/test/java/com/scentstation/service/OrderMapperExpiryTest.java)



### OrderReconciliationServiceTest

[`OrderReconciliationServiceTest`](../backend/src/test/java/com/scentstation/service/OrderReconciliationServiceTest.java)



### OrderRecoveryJobTest

[`OrderRecoveryJobTest`](../backend/src/test/java/com/scentstation/service/OrderRecoveryJobTest.java)

- `detectStalledOrdersUsesFiveMinuteCutoff`
- `detectStalledOrdersHandlesEmptyResult`
- `detectStalledOrdersDelegatesPaidOrder`
- `detectStalledOrdersDelegatesDispensingOrder`

### OrderServiceTest

[`OrderServiceTest`](../backend/src/test/java/com/scentstation/service/OrderServiceTest.java)

- `createOrder_succeedsWithBackendPriceAndProductNameSnapshot`
- `createOrder_rejectsOfflineMachine`
- `createOrder_rejectsSlotBelongingToDifferentMachine`
- `createOrder_rejectsInactiveProduct`
- `createOrder_rejectsInsufficientInventory`
- `processPaymentResult_successTransitionsToDispensingAndDispatchesOnce`
- `processPaymentResult_duplicateEventDoesNotCreateSecondCommand`
- `processPaymentResult_latePaymentAfterExpiryMovesToReviewWithoutDispensing`
- `expirePendingOrders_marksExpiredOrders`
- `processDispenseResult_successDeductsInventoryAndMarksDispensed`
- `processDispenseResult_failedMarksOrderFailedWithoutInventoryDeduction`
- `processDispenseResult_uncertainMarksOrderReviewWithoutInventoryDeduction`
- `processDispenseResult_inventoryDeductionFailurePropagatesForSeparateReviewTransaction`
- `getOrder_enforcesTenantIsolation`
- `getOrders_scopesBrandAdminToOwnTenantAndSuperAdminGlobal`
- `orderPort_getOrderByIdReturnsSnapshot`
- `processPaymentResult_wrongAmountMovesToReview`
- `processPaymentResult_wrongCurrencyMovesToReview`
- `processPaymentResult_expiredPendingOrderMovesToReview`
- `processPaymentResult_machineOfflineAfterPaymentMovesToReview`
- `processPaymentResult_insufficientInventoryAfterPaymentMovesToReview`
- `processPaymentResult_unreconciledCommandMovesToReview`
- `createOrder_rejectsSlotWithActiveOrder`
- `createOrder_rejectsSlotWithUnreconciledCommand`
- `createOrder_allowsSlotWithoutActiveOrder`
- `getKioskOrder_validTokenReturnsOrderWithoutNewToken`
- `getKioskOrder_invalidTokenRejectedBeforeDatabaseQuery`
- `getKioskOrder_missingTokenRejected`
- `getKioskOrder_blankTokenRejected`
- `getKioskOrder_tokenForAnotherOrderRejected`
- `getKioskOrder_validTokenButMissingOrderReturnsNotFound`

### PasswordServiceTest

[`PasswordServiceTest`](../backend/src/test/java/com/scentstation/service/PasswordServiceTest.java)

- `shouldChangePasswordSuccessfully`
- `shouldClearMustChangePasswordAfterChange`
- `shouldRejectIncorrectCurrentPassword`
- `shouldRejectSamePassword`
- `shouldRejectShortNewPassword`
- `shouldRejectNewPasswordExceeding72Bytes`
- `shouldRejectBlankCurrentPassword`
- `shouldRejectBlankNewPassword`
- `shouldRejectLockedAccount`
- `shouldRejectInactiveAccount`
- `shouldRejectInactiveTenant`
- `shouldRejectNonexistentAccount`
- `shouldRejectRevokedSession`
- `superAdminShouldResetBrandAdminPassword`
- `brandAdminShouldResetOwnEmployeePassword`
- `brandAdminShouldNotResetOtherTenantEmployee`
- `brandAdminShouldNotResetAnotherBrandAdmin`
- `superAdminShouldNotResetAnotherSuperAdmin`
- `adminShouldNotResetOwnPassword`
- `employeeShouldNotResetPassword`
- `shouldRejectResetForNonexistentUser`
- `shouldRejectShortTemporaryPassword`
- `shouldRejectTemporaryPasswordExceeding72Bytes`
- `shouldRejectTemporaryPasswordMatchingCurrentPassword`
- `brandAdminShouldNotResetUserWithMixedRoles`

### PaymentServiceTest

[`PaymentServiceTest`](../backend/src/test/java/com/scentstation/service/PaymentServiceTest.java)

- `createsPendingPaymentUsingAmountFromOrder`
- `returnsExistingPendingPayment`
- `rejectsAlreadyPaidOrder`
- `rejectsExpiredOrder`
- `rejectsNewMockCallbackAfterExpiryWithoutRecordingPayment`
- `processesSuccessCallbackAndPublishesNotice`
- `rejectsCallbackWithWrongAmountOrCurrency`
- `duplicateCallbackDoesNotOverwriteSuccess`
- `rejectsGatewayTransactionUsedByAnotherPayment`
- `acceptsLateSuccessfulPaymentForReconciliation`
- `rejectsUnsupportedCallbackStatus`

### ProductAuditTest

[`ProductAuditTest`](../backend/src/test/java/com/scentstation/service/ProductAuditTest.java)



### ProfileServiceTest

[`ProfileServiceTest`](../backend/src/test/java/com/scentstation/service/ProfileServiceTest.java)

- `shouldReturnBrandAdminProfile`
- `shouldReturnPlatformAdminWithoutTenant`
- `shouldReturnOperationsManagerProfile`
- `shouldReturnTechnicianProfile`
- `shouldReturnInventoryStaffProfile`
- `shouldReturnAllUserRoles`
- `shouldReturnMustChangePasswordTrue`
- `shouldReturnMustChangePasswordFalse`
- `shouldRejectNonexistentUser`
- `shouldRejectLockedAccount`
- `shouldRejectInactiveAccount`
- `shouldRejectInactiveTenant`
- `shouldRejectUnauthenticatedUser`
- `shouldReturnUpdatedTenantIdentity`

### ReconciliationHistoryTest

[`ReconciliationHistoryTest`](../backend/src/test/java/com/scentstation/service/ReconciliationHistoryTest.java)



### ReconciliationQueryServiceTest

[`ReconciliationQueryServiceTest`](../backend/src/test/java/com/scentstation/service/ReconciliationQueryServiceTest.java)



### RefillServiceTest

[`RefillServiceTest`](../backend/src/test/java/com/scentstation/service/RefillServiceTest.java)

- `validRefillIncreasesStockAndStoresRefillAndTransaction`
- `refillUpToExactCapacityIsAccepted`
- `refillAboveCapacityIsRejected`
- `zeroOrNegativeVolumeIsRejectedBeforeTouchingTheSlot`
- `missingVolumeOrSlotIdOrTooManyDecimalsAreRejected`
- `slotWithoutProductIsRejected`
- `disabledSlotIsRejected`
- `slotOfDisabledMachineIsRejected`
- `slotWithUnreconciledCommandIsRejected`
- `unknownSlotIsNotFound`
- `refillFromEmptyBelowThresholdBecomesLowStock`
- `refillAboveThresholdBecomesAvailable`
- `refillDoesNotOverwriteErrorStatus`
- `otherTenantCannotRefillAndGetsNotFound`
- `tenantLessNonPlatformUserCannotRefill`
- `platformAdminCanRefillAnyTenantsSlot`
- `rolesWithoutRefillPermissionAreDenied`
- `refillRolesAreAccepted`
- `getRefillReturnsRefillOfOwnTenant`
- `getRefillOfOtherTenantIsNotFound`
- `getRefillsBySlotChecksTenantAndReturnsHistory`
- `getRefillsBySlotOfOtherTenantIsNotFound`
- `refillRejectedWhenSlotHasActiveOrder`
- `refillAllowedWhenSlotHasNoActiveOrder`
- `platformAdminCannotBypassActiveOrderProtection`

### ReportServiceTest

[`ReportServiceTest`](../backend/src/test/java/com/scentstation/service/ReportServiceTest.java)

- `revenueReport_dayBucketsAndEmptyResult`
- `machinePerformance_hidesFinancialFieldsForOpsManager`
- `dispenseReport_separatesTypesInEachBucket`
- `tenantReport_onlySuperAdminAllowed`
- `tenantReport_superAdminGetsIndependentAggregations`
- `technicianDashboardAccessDoesNotGrantReportingAccess`

### StalledOrderRecoveryServiceTest

[`StalledOrderRecoveryServiceTest`](../backend/src/test/java/com/scentstation/service/StalledOrderRecoveryServiceTest.java)



### StockAlertServiceTest

[`StockAlertServiceTest`](../backend/src/test/java/com/scentstation/service/StockAlertServiceTest.java)

- `normalStock_shouldResolveStockAlerts`
- `lowStock_shouldCreateLowStockAlert`
- `stockEqualToThreshold_shouldCreateLowStockAlert`
- `emptySlot_shouldCreateEmptyAlertAndResolveLowStock`
- `disabledSlot_shouldResolveStockAlerts`
- `unassignedSlot_shouldNotCreateStockAlert`
- `missingMachine_shouldIgnore`
- `missingSlot_shouldIgnore`
- `slotBelongsToDifferentMachine_shouldIgnore`
- `negativeVolume_shouldIgnore`
- `nullMachineId_shouldIgnore`
- `nullSlotId_shouldIgnore`
- `reconcileSlot_shouldLockMachineBeforeSlot`
- `shouldUseIndividualSlotThreshold`

### TechnicalVerificationApprovalServiceTest

[`TechnicalVerificationApprovalServiceTest`](../backend/src/test/java/com/scentstation/service/TechnicalVerificationApprovalServiceTest.java)



### TechnicalVerificationQueryServiceTest

[`TechnicalVerificationQueryServiceTest`](../backend/src/test/java/com/scentstation/service/TechnicalVerificationQueryServiceTest.java)

- `actor`
- `command`

### TechnicalVerificationServiceTest

[`TechnicalVerificationServiceTest`](../backend/src/test/java/com/scentstation/service/TechnicalVerificationServiceTest.java)



### TenantServiceTest

[`TenantServiceTest`](../backend/src/test/java/com/scentstation/service/TenantServiceTest.java)

- `employeeShouldNotListTenants`
- `employeeShouldNotReadTenant`
- `employeeShouldNotUpdateTenant`
- `superAdminShouldCreateTenant`
- `createTenantShouldNormalizeNameAndCode`
- `createTenantShouldRejectDuplicateCode`
- `createTenantShouldHandleDatabaseConstraintViolation`
- `nonSuperAdminShouldNotCreateTenant`
- `superAdminShouldGetAllTenants`
- `brandAdminShouldGetOnlyOwnTenant`
- `brandAdminShouldGetOwnTenantDetail`
- `brandAdminShouldNotReadAnotherTenant`
- `getTenantShouldRejectNonexistentTenant`
- `superAdminShouldUpdateAnyTenant`
- `brandAdminShouldUpdateOwnTenant`
- `brandAdminShouldNotUpdateAnotherTenant`
- `updateTenantShouldRejectDuplicateCode`

### UserServiceTest

[`UserServiceTest`](../backend/src/test/java/com/scentstation/service/UserServiceTest.java)

- `superAdminShouldUpdateAnyUser`
- `brandAdminShouldUpdateEmployeeInSameTenant`
- `brandAdminShouldNotUpdateAnotherBrandAdmin`
- `brandAdminShouldNotUpdateOwnAdminAccount`
- `brandAdminShouldNotUpdateOtherTenantUser`
- `brandAdminShouldLockEmployeeInSameTenant`
- `brandAdminShouldNotLockAnotherBrandAdmin`
- `superAdminShouldNotLockOwnAccount`
- `invalidUserStatusShouldBeRejected`
- `technicianShouldNotUpdateUsers`
- `superAdminShouldCreateBrandAdmin`
- `brandAdminShouldCreateEmployeeInOwnTenant`
- `brandAdminShouldNotCreateUserInAnotherTenant`
- `brandAdminShouldNotCreateAnotherBrandAdmin`
- `superAdminShouldNotCreatePlatformSuperAdmin`
- `technicianShouldNotCreateUser`
- `createUserShouldRejectDuplicateUsername`
- `createUserShouldRejectDuplicateEmail`
- `createUserShouldRejectNonexistentTenant`
- `createUserShouldRejectInactiveTenant`
- `createUserShouldRejectInvalidRole`
- `superAdminShouldProvideTenantId`
- `createUserShouldRejectMissingRoleInDatabase`
- `createUserShouldRejectPasswordExceedingBCryptLimit`
- `createUserShouldNormalizeUsernameAndEmail`
- `unlockingUserShouldIncrementTokenVersion`
- `unchangedStatusShouldNotIncrementTokenVersion`
- `brandAdminShouldNotChangeOtherTenantUserStatus`
- `deactivatingUserShouldIncrementTokenVersion`
- `updateStatusShouldRejectNonexistentUser`
- `createUserAndUpdateStatusTriggerAuditLogOnlyOnActualChanges`

### VerificationRequestServiceTest

[`VerificationRequestServiceTest`](../backend/src/test/java/com/scentstation/service/VerificationRequestServiceTest.java)



### VerifiedRefillServiceTest

[`VerifiedRefillServiceTest`](../backend/src/test/java/com/scentstation/service/VerifiedRefillServiceTest.java)

- `authenticated`
- `measured`
