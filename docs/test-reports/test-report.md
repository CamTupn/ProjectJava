# Báo cáo kiểm thử hệ thống ScentStation

Ngày ghi nhận: 26/11/2026. Nguồn: Surefire XML trong bản source review; không chạy lại Maven tại môi trường soạn tài liệu.

## 1. Kết quả regression

| Test class | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| AuthorizationTestControllerTest | 6 | 0 | 0 | 0 |
| HealthControllerTest | 1 | 0 | 0 | 0 |
| MachineControllerSecurityTest | 48 | 0 | 0 | 0 |
| MachineControllerTest | 2 | 0 | 0 | 0 |
| TenantControllerTest | 4 | 0 | 0 | 0 |
| UserControllerSecurityTest | 11 | 0 | 0 | 0 |
| ScentstationBackendApplicationTests | 1 | 0 | 0 | 0 |
| AuthServiceTest | 7 | 0 | 0 | 0 |
| JwtServiceTest | 6 | 0 | 0 | 0 |
| MachineServiceTest | 39 | 0 | 0 | 0 |
| UserServiceTest | 10 | 0 | 0 | 0 |
| **Tổng** | 135 | 0 | 0 | 0 |

## 2. Chi tiết từng test tự động

### AuthorizationTestControllerTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `brandAdminShouldNotAccessTechnicianEndpoint` | PASS | 0.208 |
| `brandAdminShouldNotAccessPlatformAdminEndpoint` | PASS | 0.011 |
| `technicianShouldNotAccessBrandAdminEndpoint` | PASS | 0.008 |
| `technicianShouldAccessTechnicianEndpoint` | PASS | 0.011 |
| `brandAdminShouldAccessBrandAdminEndpoint` | PASS | 0.007 |
| `platformAdminShouldAccessPlatformAdminEndpoint` | PASS | 0.006 |

### HealthControllerTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `healthCheck_ShouldReturnUpStatus` | PASS | 0.047 |

### MachineControllerSecurityTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `inaccessibleMachineConnectionUpdateShouldReturn404` | PASS | 0.075 |
| `nonAdminRolesShouldNotUpdateMachine(String)[1]` | PASS | 0.113 |
| `nonAdminRolesShouldNotUpdateMachine(String)[2]` | PASS | 0.008 |
| `nonAdminRolesShouldNotUpdateMachine(String)[3]` | PASS | 0.008 |
| `unauthenticatedUserShouldNotCreateMachine` | PASS | 0.006 |
| `inventoryStaffShouldNotAccessMachineDetail` | PASS | 0.006 |
| `inventoryStaffShouldNotUpdateOperationalStatus` | PASS | 0.006 |
| `unauthenticatedUserShouldNotUpdateConnectionStatus` | PASS | 0.004 |
| `nonAdminShouldNotSetDisabledStatus(String)[1]` | PASS | 0.007 |
| `nonAdminShouldNotSetDisabledStatus(String)[2]` | PASS | 0.008 |
| `unauthorizedRolesShouldNotUpdateConnectionStatus(String)[1]` | PASS | 0.007 |
| `unauthorizedRolesShouldNotUpdateConnectionStatus(String)[2]` | PASS | 0.005 |
| `unauthorizedRolesShouldNotUpdateConnectionStatus(String)[3]` | PASS | 0.006 |
| `unauthenticatedUserShouldNotUpdateMachine` | PASS | 0.004 |
| `manualOnlineStatusShouldReturn403(String)[1]` | PASS | 0.006 |
| `manualOnlineStatusShouldReturn403(String)[2]` | PASS | 0.007 |
| `nonAdminRolesShouldNotDeleteMachine(String)[1]` | PASS | 0.006 |
| `nonAdminRolesShouldNotDeleteMachine(String)[2]` | PASS | 0.006 |
| `nonAdminRolesShouldNotDeleteMachine(String)[3]` | PASS | 0.005 |
| `unauthenticatedUserShouldNotUpdateOperationalStatus` | PASS | 0.006 |
| `adminRolesShouldCreateMachine(String)[1]` | PASS | 0.023 |
| `adminRolesShouldCreateMachine(String)[2]` | PASS | 0.007 |
| `unauthenticatedUserShouldNotDeleteMachine` | PASS | 0.003 |
| `adminRolesShouldUpdateMachine(String)[1]` | PASS | 0.007 |
| `adminRolesShouldUpdateMachine(String)[2]` | PASS | 0.008 |
| `authorizedRolesShouldUpdateConnectionStatus(String)[1]` | PASS | 0.005 |
| `authorizedRolesShouldUpdateConnectionStatus(String)[2]` | PASS | 0.005 |
| `unauthenticatedUserShouldNotAccessMachineList` | PASS | 0.004 |
| `inventoryStaffShouldNotAccessMachineList` | PASS | 0.008 |
| `adminRolesShouldDisableMachine(String)[1]` | PASS | 0.006 |
| `adminRolesShouldDisableMachine(String)[2]` | PASS | 0.005 |
| `inaccessibleMachineShouldReturn404` | PASS | 0.006 |
| `authorizedRolesShouldAccessMachineList(String)[1]` | PASS | 0.016 |
| `authorizedRolesShouldAccessMachineList(String)[2]` | PASS | 0.004 |
| `authorizedRolesShouldAccessMachineList(String)[3]` | PASS | 0.006 |
| `authorizedRolesShouldAccessMachineList(String)[4]` | PASS | 0.005 |
| `authorizedRolesShouldUpdateOperationalStatus(String)[1]` | PASS | 0.004 |
| `authorizedRolesShouldUpdateOperationalStatus(String)[2]` | PASS | 0.005 |
| `authorizedRolesShouldUpdateOperationalStatus(String)[3]` | PASS | 0.006 |
| `authorizedRolesShouldUpdateOperationalStatus(String)[4]` | PASS | 0.005 |
| `nonAdminRolesShouldNotCreateMachine(String)[1]` | PASS | 0.005 |
| `nonAdminRolesShouldNotCreateMachine(String)[2]` | PASS | 0.006 |
| `nonAdminRolesShouldNotCreateMachine(String)[3]` | PASS | 0.005 |
| `unauthenticatedUserShouldNotAccessMachineDetail` | PASS | 0.003 |
| `authorizedRolesShouldAccessMachineDetail(String)[1]` | PASS | 0.005 |
| `authorizedRolesShouldAccessMachineDetail(String)[2]` | PASS | 0.006 |
| `authorizedRolesShouldAccessMachineDetail(String)[3]` | PASS | 0.006 |
| `authorizedRolesShouldAccessMachineDetail(String)[4]` | PASS | 0.004 |

### MachineControllerTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `getMachineById_WhenNotFound_ShouldReturn404` | PASS | 0.01 |
| `getAllMachines_ShouldReturnMachineList` | PASS | 0.011 |

### TenantControllerTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `getTenantById_WhenIdIsInvalid_ShouldReturn400` | PASS | 0.015 |
| `getAllTenants_ShouldReturnTenantList` | PASS | 0.009 |
| `getTenantById_ShouldReturnTenant` | PASS | 0.006 |
| `getTenantById_WhenNotFound_ShouldReturn404` | PASS | 0.008 |

### UserControllerSecurityTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `operationsManagerShouldNotAccessUserList` | PASS | 0.013 |
| `technicianShouldNotUpdateUser` | PASS | 0.024 |
| `brandAdminShouldAccessUpdateStatusEndpoint` | PASS | 0.008 |
| `superAdminShouldAccessUserList` | PASS | 0.005 |
| `inventoryStaffShouldNotLockUser` | PASS | 0.006 |
| `unauthenticatedUserShouldNotAccessUserList` | PASS | 0.003 |
| `brandAdminShouldAccessUserList` | PASS | 0.005 |
| `technicianShouldNotAccessUserList` | PASS | 0.004 |
| `operationsManagerShouldNotLockUser` | PASS | 0.004 |
| `operationsManagerShouldNotAccessUserDetail` | PASS | 0.005 |
| `inventoryStaffShouldNotAccessUserList` | PASS | 0.004 |

### ScentstationBackendApplicationTests

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `contextLoads` | PASS | 0.009 |

### AuthServiceTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `loginWithLockedAccountShouldThrowException` | PASS | 0.066 |
| `loginWithUnknownAccountShouldThrowException` | PASS | 0.003 |
| `loginWithEmailShouldReturnAuthResponse` | PASS | 0.002 |
| `loginWithUsernameShouldReturnAuthResponse` | PASS | 0.002 |
| `loginWithInactiveAccountShouldThrowException` | PASS | 0.004 |
| `loginWithWrongPasswordShouldThrowException` | PASS | 0.003 |
| `loginWithoutTenantShouldReturnNullTenantCode` | PASS | 0.003 |

### JwtServiceTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `shouldReturnFalseForWrongUsername` | PASS | 0.087 |
| `shouldReturnFalseForTamperedToken` | PASS | 0.001 |
| `shouldDetectExpiredToken` | PASS | 2.504 |
| `shouldGenerateTokenSuccessfully` | PASS | 0.002 |
| `shouldReturnTrueForValidToken` | PASS | 0.001 |
| `shouldExtractCustomClaims` | PASS | 0.001 |

### MachineServiceTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `updateMachine_DuplicateSerialNumber_Throws409` | PASS | 0.182 |
| `getAll_InvalidConnectionStatus_ThrowsException` | PASS | 0.002 |
| `getAll_FilterByOperationalStatus` | PASS | 0.003 |
| `createMachine_WithDuplicateSerialNumber_Throws409` | PASS | 0.003 |
| `createMachine_WithInactiveLocation_Throws409` | PASS | 0.003 |
| `updateOperationalStatus_ByBrandAdmin_ReenableDisabled_Success` | PASS | 0.001 |
| `getAll_RequestOtherTenant_Throws404` | PASS | 0.001 |
| `updateMachine_DuplicateMachineCode_Throws409` | PASS | 0.003 |
| `getAll_ByBrandAdmin_OnlySearchOwnTenant` | PASS | 0.003 |
| `updateConnectionStatus_ByPlatformAdmin_ToOnline_Throws403` | PASS | 0.002 |
| `updateMachine_DuplicateDeviceIdentity_Throws409` | PASS | 0.002 |
| `updateConnectionStatus_ByPlatformAdmin_ToOffline_Success` | PASS | 0.003 |
| `deleteMachine_OtherTenantMachine_Throws404` | PASS | 0.003 |
| `getById_OtherTenantMachine_Throws404` | PASS | 0.003 |
| `createMachine_WithOtherTenantLocation_Throws404` | PASS | 0.002 |
| `softDelete_SetsOperationalStatusDisabled` | PASS | 0.004 |
| `updateOperationalStatus_OtherTenantMachine_Throws404` | PASS | 0.002 |
| `updateConnectionStatus_ByInventoryStaff_Throws403` | PASS | 0.001 |
| `getAll_FilterByLocationId` | PASS | 0.002 |
| `updateMachine_ValidRequest_Success` | PASS | 0.003 |
| `updateOperationalStatus_InvalidStatus_ThrowsException` | PASS | 0.002 |
| `updateConnectionStatus_ByBrandAdmin_Throws403` | PASS | 0.002 |
| `updateConnectionStatus_ByTechnician_UpdatesConnectionOnly` | PASS | 0.002 |
| `getAll_ByPlatformAdmin_SearchAllTenants` | PASS | 0.002 |
| `updateMachine_WithOtherTenantLocation_Throws404` | PASS | 0.003 |
| `updateConnectionStatus_OtherTenantMachine_Throws404` | PASS | 0.002 |
| `createMachine_ByBrandAdmin_ForOtherTenant_Throws403` | PASS | 0.002 |
| `updateConnectionStatus_ByOperationsManager_Throws403` | PASS | 0.002 |
| `updateConnectionStatus_ByTechnician_ToOnline_Throws403` | PASS | 0.002 |
| `updateOperationalStatus_DoesNotModifyConnectionStatus` | PASS | 0.002 |
| `getAll_FilterByConnectionStatus` | PASS | 0.002 |
| `createMachine_ByBrandAdmin_DefaultsOfflineAndActive` | PASS | 0.003 |
| `createMachine_WithDuplicateMachineCode_Throws409` | PASS | 0.004 |
| `createMachine_WithDuplicateDeviceIdentity_Throws409` | PASS | 0.002 |
| `updateOperationalStatus_ByTechnician_ReenableDisabled_Throws403` | PASS | 0.002 |
| `inventoryStaff_CannotAccessMachines` | PASS | 0.002 |
| `updateOperationalStatus_ByTechnician_ToDisabled_Throws403` | PASS | 0.002 |
| `updateConnectionStatus_InvalidStatus_ThrowsException` | PASS | 0.002 |
| `updateMachine_OtherTenantMachine_Throws404` | PASS | 0.001 |

### UserServiceTest

| Test case | Kết quả | Thời gian (s) |
|---|---|---:|
| `brandAdminShouldNotLockAnotherBrandAdmin` | PASS | 0.038 |
| `superAdminShouldUpdateAnyUser` | PASS | 0.003 |
| `brandAdminShouldUpdateEmployeeInSameTenant` | PASS | 0.002 |
| `brandAdminShouldNotUpdateAnotherBrandAdmin` | PASS | 0.002 |
| `brandAdminShouldNotUpdateOwnAdminAccount` | PASS | 0.002 |
| `invalidUserStatusShouldBeRejected` | PASS | 0.002 |
| `superAdminShouldNotLockOwnAccount` | PASS | 0.002 |
| `brandAdminShouldLockEmployeeInSameTenant` | PASS | 0.002 |
| `brandAdminShouldNotUpdateOtherTenantUser` | PASS | 0.002 |
| `technicianShouldNotUpdateUsers` | PASS | 0.002 |

## 3. Bằng chứng và giới hạn



Ảnh Postman/MySQL trong cuộc trao đổi xác nhận: GET filter OFFLINE trả 200 và có ID 8; PATCH OFFLINE được phép trả 200; invalid status trả 400; request ngoài tenant tới ID 7 trả 404; request không đủ quyền trả 403. DB cho thấy ID 8 tenant 1/location 4 vẫn OFFLINE/ACTIVE; ID 7 tenant 2 vẫn OFFLINE/ERROR. Không suy ra role từ token bị che hoặc khẳng định đã đổi trạng thái thực tế khi giá trị trước/sau giống nhau.

### Giới hạn

89/89 Machine tests và 135/135 regression tests PASS. Controller tests dùng mock service; security tests dùng mock authentication; service tests dùng mock repository. Không tương đương kiểm thử JWT thật, MySQL transaction/concurrency, MQTT heartbeat hoặc code coverage 100%. Không có kết quả chạy lại toàn bộ collection. Dữ liệu seed/ID và password phải cấu hình phù hợp nếu chạy lại. Merge chưa xác nhận.


Location/Product chưa có test class riêng trong báo cáo XML này; không suy ra PASS từ kết quả regression. Các module kiosk, payment, dispensing, MQTT, inventory và maintenance chưa có bằng chứng kiểm thử trong bộ XML.

## Kiểm thử quản lý khe và regression sau tích hợp

Ngày 27/11/2026 00:18:48 +07:00, Windows PowerShell, `./mvnw.cmd clean test` (trên Windows: `.\mvnw.cmd clean test`). Nhánh fix/task-020-machine-slot-management. Kết quả từ ảnh terminal do nhóm cung cấp: BUILD SUCCESS, 45.547 s, 229 tests, 0 failures, 0 errors, 0 skipped. PR #64 gốc đã merge; bản sửa chưa merge tại thời điểm báo cáo.

| Bộ test | Số lượt | Failure | Error | Skipped |
|---|---:|---:|---:|---:|
| MachineSlotServiceTest | 42 | 0 | 0 | 0 |
| MachineSlotControllerTest | 4 | 0 | 0 | 0 |
| MachineSlotControllerSecurityTest | 48 | 0 | 0 | 0 |
| Các module trước | 135 | 0 | 0 | 0 |
| Tổng | 229 | 0 | 0 | 0 |

Phân rã dựa trên source và tổng kết Maven; không có Surefire XML trong ZIP.

### Danh mục Service Test

| ID | Method | Kết quả theo regression |
|---|---|---|
| MS-S-01 | `createSlotCalculatesEmptyStatusAndStoresInitialVolume` | PASS |
| MS-S-02 | `createSlotRecordsNonZeroInitialVolumeAsInventoryAdjustment` | PASS |
| MS-S-03 | `createSlotRejectsProductFromAnotherTenant` | PASS |
| MS-S-04 | `createSlotRejectsDuplicateSlotNumber` | PASS |
| MS-S-05 | `createSlotRejectsThresholdAboveCapacity` | PASS |
| MS-S-06 | `updateSlotDoesNotAllowCapacityBelowCurrentVolume` | PASS |
| MS-S-07 | `updateSlotPreservesCurrentVolumeAndRecalculatesStatus` | PASS |
| MS-S-08 | `disableSlotRefusesToDiscardRemainingInventory` | PASS |
| MS-S-09 | `disableSlotSoftDisablesAnEmptySlot` | PASS |
| MS-S-10 | `updateSlotStatusRecalculatesInventoryStatuses` | PASS |
| MS-S-11 | `listSlotsRejectsCrossTenantProductReference` | PASS |
| MS-S-12 | `tenantCannotReadAnotherTenantsSlot` | PASS |
| MS-S-13 | `createSlotRejectsPositiveInventoryWithoutProduct` | PASS |
| MS-S-14 | `createSlotRejectsInactiveProduct` | PASS |
| MS-S-15 | `updateSlotRejectsProductChangeWhileInventoryRemains` | PASS |
| MS-S-16 | `updateSlotRejectsProductRemovalWhileInventoryRemains` | PASS |
| MS-S-17 | `updateSlotAllowsProductChangeWhenEmpty` | PASS |
| MS-S-18 | `createSlotRejectsDisabledMachine` | PASS |
| MS-S-19 | `updateSlotRejectsDisabledMachine` | PASS |
| MS-S-20 | `updateSlotStatusRejectsDisabledMachine` | PASS |
| MS-S-21 | `createSlotRejectsNegativeThreshold` | PASS |
| MS-S-22 | `createSlotRejectsZeroCapacity` | PASS |
| MS-S-23 | `createSlotRejectsNegativeCurrentVolume` | PASS |
| MS-S-24 | `createSlotRejectsCurrentVolumeAboveCapacity` | PASS |
| MS-S-25 | `updateSlotPreservesErrorStatus` | PASS |
| MS-S-26 | `updateSlotRejectsDisabledSlot` | PASS |
| MS-S-27 | `updateSlotStatusRejectsDisabledSlot` | PASS |
| MS-S-28 | `disableSlotIsIdempotent` | PASS |
| MS-S-29 | `updateSlotStatusRejectsInvalidStatus` | PASS |
| MS-S-30 | `tenantCannotCreateSlotOnAnotherTenantsMachine` | PASS |
| MS-S-31 | `tenantCannotListSlotsOfAnotherTenantsMachine` | PASS |
| MS-S-32 | `tenantCannotUpdateAnotherTenantsSlot` | PASS |
| MS-S-33 | `tenantCannotUpdateAnotherTenantsSlotStatus` | PASS |
| MS-S-34 | `tenantCannotDisableAnotherTenantsSlot` | PASS |
| MS-S-35 | `updateSlotRejectsProductFromAnotherTenant` | PASS |
| MS-S-36 | `superAdminCanReadSlotFromAnotherTenant` | PASS |
| MS-S-37 | `superAdminCannotAssignProductFromDifferentTenant` | PASS |
| MS-S-38 | `technicianCannotCreateSlot` | PASS |
| MS-S-39 | `technicianCannotUpdateSlotConfiguration` | PASS |
| MS-S-40 | `technicianCannotDisableSlot` | PASS |
| MS-S-41 | `inventoryStaffCannotDisableSlot` | PASS |
| MS-S-42 | `inventoryStaffCannotUpdateSlotStatus` | PASS |

### Controller và Security

| Nhóm | Lượt | Kết quả |
|---|---:|---|
| Controller response/validation | 4 | PASS |
| RBAC theo 6 endpoint | 30 | PASS |
| Unauthenticated | 6 | PASS |
| ResourceNotFound mapping | 6 | PASS |
| Conflict mapping | 3 | PASS |
| Bad request | 2 | PASS |
| Access denied mapping | 1 | PASS |

| Thao tác | Super Admin | Brand Admin | Operations | Technician | Inventory |
|---|---|---|---|---|---|
| List/detail | Global | Own | Own | Own | Own |
| Create/update | Global | Own | Own | 403 | Own |
| PATCH status | Global | Own | Own | Own | 403 |
| DELETE | Global | Own | Own | 403 | 403 |

Giới hạn: Mockito mock repository và service; MockMvc security không chứng minh JWT thật hoặc truy vấn DB thật. Các test mapping 404/409 dùng exception giả lập; kiểm tra tenant nghiệp vụ nằm ở service tests. Chưa có ảnh Postman TASK-020 hoặc bằng chứng rollback/concurrency MySQL trong ZIP; không đánh dấu các kiểm thử đó PASS. Không có số liệu JaCoCo.


## Mốc kiểm thử trung gian TASK-021 (27/11/2026, 01:18)

Nguồn: 15 báo cáo Maven Surefire XML trong Sprint4_TestReports.zip và ảnh terminal do nhóm cung cấp. Lệnh `./mvnw.cmd clean test`, RUN_INTEGRATION_TESTS=true. BUILD SUCCESS lúc 01:18:21 +07:00, 23.805 giây. Tổng 233 test, 0 failure, 0 error, 0 skipped. Đây là kết quả một lần chạy, không cộng các lần chạy trước.

| Test class | Tests | Failures | Errors | Skipped | Time (s) |
|---|---:|---:|---:|---:|---:|
| ScentstationBackendApplicationTests | 1 | 0 | 0 | 0 | 0.858 |
| AuthorizationTestControllerTest | 6 | 0 | 0 | 0 | 3.342 |
| HealthControllerTest | 1 | 0 | 0 | 0 | 0.43 |
| MachineControllerSecurityTest | 48 | 0 | 0 | 0 | 1.588 |
| MachineControllerTest | 2 | 0 | 0 | 0 | 0.331 |
| MachineSlotControllerSecurityTest | 48 | 0 | 0 | 0 | 0.827 |
| MachineSlotControllerTest | 4 | 0 | 0 | 0 | 0.086 |
| TenantControllerTest | 4 | 0 | 0 | 0 | 0.424 |
| UserControllerSecurityTest | 11 | 0 | 0 | 0 | 0.553 |
| DatabaseIntegrationTest | 4 | 0 | 0 | 0 | 3.68 |
| AuthServiceTest | 7 | 0 | 0 | 0 | 0.095 |
| JwtServiceTest | 6 | 0 | 0 | 0 | 2.636 |
| MachineServiceTest | 39 | 0 | 0 | 0 | 0.303 |
| MachineSlotServiceTest | 42 | 0 | 0 | 0 | 0.256 |
| UserServiceTest | 10 | 0 | 0 | 0 | 0.068 |

### Đối chiếu điều kiện nghiệm thu

| Yêu cầu | Bằng chứng | Đánh giá |
|---|---|---|
| Tích hợp module | Regression toàn backend và Spring context/MySQL | PASS trong phạm vi suite; luồng liên module thật chưa đủ bằng chứng |
| Register → Login → JWT | AuthServiceTest, JwtServiceTest | PASS từng thành phần; chưa chứng minh chuỗi HTTP thật |
| RBAC | Controller security tests | PASS phạm vi test; không thay thế JWT thật |
| Tenant isolation | Machine/Slot service tests và security tests | PASS phạm vi test; chưa chứng minh mọi truy vấn DB thật |
| Quan hệ User, Tenant, Product, Machine, Slot | Service tests và Hibernate validate | Một phần; chưa có test ghi liên module thật |
| Postman | Đã thực hiện trong các task trước; XML không chứa bằng chứng Postman | Cần đối chiếu bằng chứng cũ |
| Tổng hợp lỗi | Các sửa lỗi TASK-019/020 và cấu hình integration | Đã ghi nhận trong báo cáo từng task |
| Tài liệu | Bộ tài liệu chung và README | Cập nhật TASK-021; cần review trước merge |

Không có class kiểm thử riêng Location/Product trong lần chạy này. Không suy diễn coverage 100%, kiểm thử rollback/concurrency, E2E hoặc Postman PASS từ XML. Không sao chép XML thô vào repository vì có thể chứa biến môi trường và thông tin cấu hình.

### Danh mục từng lượt kiểm thử từ Surefire


#### ScentstationBackendApplicationTests

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `contextLoads` | PASS | 0.002 |

#### AuthorizationTestControllerTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `brandAdminShouldNotAccessTechnicianEndpoint` | PASS | 0.216 |
| 2 | `brandAdminShouldNotAccessPlatformAdminEndpoint` | PASS | 0.012 |
| 3 | `technicianShouldNotAccessBrandAdminEndpoint` | PASS | 0.008 |
| 4 | `technicianShouldAccessTechnicianEndpoint` | PASS | 0.011 |
| 5 | `brandAdminShouldAccessBrandAdminEndpoint` | PASS | 0.005 |
| 6 | `platformAdminShouldAccessPlatformAdminEndpoint` | PASS | 0.006 |

#### HealthControllerTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `healthCheck_ShouldReturnUpStatus` | PASS | 0.047 |

#### MachineControllerSecurityTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `inaccessibleMachineConnectionUpdateShouldReturn404` | PASS | 0.159 |
| 2 | `nonAdminRolesShouldNotUpdateMachine(String)[1]` | PASS | 0.14 |
| 3 | `nonAdminRolesShouldNotUpdateMachine(String)[2]` | PASS | 0.011 |
| 4 | `nonAdminRolesShouldNotUpdateMachine(String)[3]` | PASS | 0.01 |
| 5 | `unauthenticatedUserShouldNotCreateMachine` | PASS | 0.007 |
| 6 | `inventoryStaffShouldNotAccessMachineDetail` | PASS | 0.007 |
| 7 | `inventoryStaffShouldNotUpdateOperationalStatus` | PASS | 0.01 |
| 8 | `unauthenticatedUserShouldNotUpdateConnectionStatus` | PASS | 0.009 |
| 9 | `nonAdminShouldNotSetDisabledStatus(String)[1]` | PASS | 0.012 |
| 10 | `nonAdminShouldNotSetDisabledStatus(String)[2]` | PASS | 0.011 |
| 11 | `unauthorizedRolesShouldNotUpdateConnectionStatus(String)[1]` | PASS | 0.01 |
| 12 | `unauthorizedRolesShouldNotUpdateConnectionStatus(String)[2]` | PASS | 0.007 |
| 13 | `unauthorizedRolesShouldNotUpdateConnectionStatus(String)[3]` | PASS | 0.009 |
| 14 | `unauthenticatedUserShouldNotUpdateMachine` | PASS | 0.008 |
| 15 | `manualOnlineStatusShouldReturn403(String)[1]` | PASS | 0.009 |
| 16 | `manualOnlineStatusShouldReturn403(String)[2]` | PASS | 0.012 |
| 17 | `nonAdminRolesShouldNotDeleteMachine(String)[1]` | PASS | 0.009 |
| 18 | `nonAdminRolesShouldNotDeleteMachine(String)[2]` | PASS | 0.012 |
| 19 | `nonAdminRolesShouldNotDeleteMachine(String)[3]` | PASS | 0.009 |
| 20 | `unauthenticatedUserShouldNotUpdateOperationalStatus` | PASS | 0.004 |
| 21 | `adminRolesShouldCreateMachine(String)[1]` | PASS | 0.032 |
| 22 | `adminRolesShouldCreateMachine(String)[2]` | PASS | 0.007 |
| 23 | `unauthenticatedUserShouldNotDeleteMachine` | PASS | 0.005 |
| 24 | `adminRolesShouldUpdateMachine(String)[1]` | PASS | 0.009 |
| 25 | `adminRolesShouldUpdateMachine(String)[2]` | PASS | 0.007 |
| 26 | `authorizedRolesShouldUpdateConnectionStatus(String)[1]` | PASS | 0.01 |
| 27 | `authorizedRolesShouldUpdateConnectionStatus(String)[2]` | PASS | 0.007 |
| 28 | `unauthenticatedUserShouldNotAccessMachineList` | PASS | 0.006 |
| 29 | `inventoryStaffShouldNotAccessMachineList` | PASS | 0.008 |
| 30 | `adminRolesShouldDisableMachine(String)[1]` | PASS | 0.008 |
| 31 | `adminRolesShouldDisableMachine(String)[2]` | PASS | 0.007 |
| 32 | `inaccessibleMachineShouldReturn404` | PASS | 0.007 |
| 33 | `authorizedRolesShouldAccessMachineList(String)[1]` | PASS | 0.017 |
| 34 | `authorizedRolesShouldAccessMachineList(String)[2]` | PASS | 0.005 |
| 35 | `authorizedRolesShouldAccessMachineList(String)[3]` | PASS | 0.007 |
| 36 | `authorizedRolesShouldAccessMachineList(String)[4]` | PASS | 0.006 |
| 37 | `authorizedRolesShouldUpdateOperationalStatus(String)[1]` | PASS | 0.008 |
| 38 | `authorizedRolesShouldUpdateOperationalStatus(String)[2]` | PASS | 0.005 |
| 39 | `authorizedRolesShouldUpdateOperationalStatus(String)[3]` | PASS | 0.005 |
| 40 | `authorizedRolesShouldUpdateOperationalStatus(String)[4]` | PASS | 0.005 |
| 41 | `nonAdminRolesShouldNotCreateMachine(String)[1]` | PASS | 0.005 |
| 42 | `nonAdminRolesShouldNotCreateMachine(String)[2]` | PASS | 0.006 |
| 43 | `nonAdminRolesShouldNotCreateMachine(String)[3]` | PASS | 0.006 |
| 44 | `unauthenticatedUserShouldNotAccessMachineDetail` | PASS | 0.003 |
| 45 | `authorizedRolesShouldAccessMachineDetail(String)[1]` | PASS | 0.004 |
| 46 | `authorizedRolesShouldAccessMachineDetail(String)[2]` | PASS | 0.003 |
| 47 | `authorizedRolesShouldAccessMachineDetail(String)[3]` | PASS | 0.004 |
| 48 | `authorizedRolesShouldAccessMachineDetail(String)[4]` | PASS | 0.004 |

#### MachineControllerTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `getMachineById_WhenNotFound_ShouldReturn404` | PASS | 0.021 |
| 2 | `getAllMachines_ShouldReturnMachineList` | PASS | 0.012 |

#### MachineSlotControllerSecurityTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `inaccessibleSlotReturnsNotFoundWhenUpdatingStatus` | PASS | 0.023 |
| 2 | `invalidSlotStatusReturnsBadRequest` | PASS | 0.021 |
| 3 | `inaccessibleSlotReturnsNotFoundWhenDisabling` | PASS | 0.006 |
| 4 | `authorizedRolesCanGetSlotDetail(String)[1]` | PASS | 0.006 |
| 5 | `authorizedRolesCanGetSlotDetail(String)[2]` | PASS | 0.006 |
| 6 | `authorizedRolesCanGetSlotDetail(String)[3]` | PASS | 0.005 |
| 7 | `authorizedRolesCanGetSlotDetail(String)[4]` | PASS | 0.006 |
| 8 | `authorizedRolesCanGetSlotDetail(String)[5]` | PASS | 0.005 |
| 9 | `serviceAccessDeniedReturnsForbidden` | PASS | 0.006 |
| 10 | `unauthenticatedUserCannotCreateSlot` | PASS | 0.003 |
| 11 | `invalidCapacityReturnsBadRequest` | PASS | 0.042 |
| 12 | `authorizedRolesCanListSlots(String)[1]` | PASS | 0.006 |
| 13 | `authorizedRolesCanListSlots(String)[2]` | PASS | 0.005 |
| 14 | `authorizedRolesCanListSlots(String)[3]` | PASS | 0.004 |
| 15 | `authorizedRolesCanListSlots(String)[4]` | PASS | 0.003 |
| 16 | `authorizedRolesCanListSlots(String)[5]` | PASS | 0.004 |
| 17 | `inaccessibleSlotReturnsNotFoundWhenReadingDetail` | PASS | 0.004 |
| 18 | `inaccessibleMachineReturnsNotFoundWhenListingSlots` | PASS | 0.005 |
| 19 | `unauthenticatedUserCannotListSlots` | PASS | 0.003 |
| 20 | `inaccessibleMachineReturnsNotFoundWhenCreatingSlot` | PASS | 0.008 |
| 21 | `updateSlotEnforcesRolePermissions(String, int)[1]` | PASS | 0.018 |
| 22 | `updateSlotEnforcesRolePermissions(String, int)[2]` | PASS | 0.008 |
| 23 | `updateSlotEnforcesRolePermissions(String, int)[3]` | PASS | 0.005 |
| 24 | `updateSlotEnforcesRolePermissions(String, int)[4]` | PASS | 0.006 |
| 25 | `updateSlotEnforcesRolePermissions(String, int)[5]` | PASS | 0.006 |
| 26 | `unauthenticatedUserCannotUpdateSlotStatus` | PASS | 0.003 |
| 27 | `disableSlotEnforcesRolePermissions(String, int)[1]` | PASS | 0.006 |
| 28 | `disableSlotEnforcesRolePermissions(String, int)[2]` | PASS | 0.004 |
| 29 | `disableSlotEnforcesRolePermissions(String, int)[3]` | PASS | 0.004 |
| 30 | `disableSlotEnforcesRolePermissions(String, int)[4]` | PASS | 0.006 |
| 31 | `disableSlotEnforcesRolePermissions(String, int)[5]` | PASS | 0.004 |
| 32 | `updateSlotStatusEnforcesRolePermissions(String, int)[1]` | PASS | 0.005 |
| 33 | `updateSlotStatusEnforcesRolePermissions(String, int)[2]` | PASS | 0.004 |
| 34 | `updateSlotStatusEnforcesRolePermissions(String, int)[3]` | PASS | 0.005 |
| 35 | `updateSlotStatusEnforcesRolePermissions(String, int)[4]` | PASS | 0.003 |
| 36 | `updateSlotStatusEnforcesRolePermissions(String, int)[5]` | PASS | 0.004 |
| 37 | `inaccessibleSlotReturnsNotFoundWhenUpdatingConfiguration` | PASS | 0.006 |
| 38 | `unauthenticatedUserCannotUpdateSlot` | PASS | 0.005 |
| 39 | `disablingSlotWithRemainingInventoryReturnsConflict` | PASS | 0.005 |
| 40 | `unauthenticatedUserCannotGetSlotDetail` | PASS | 0.003 |
| 41 | `duplicateSlotNumberReturnsConflict` | PASS | 0.006 |
| 42 | `updatingDisabledSlotReturnsConflict` | PASS | 0.006 |
| 43 | `unauthenticatedUserCannotDisableSlot` | PASS | 0.005 |
| 44 | `createSlotEnforcesRolePermissions(String, int)[1]` | PASS | 0.006 |
| 45 | `createSlotEnforcesRolePermissions(String, int)[2]` | PASS | 0.005 |
| 46 | `createSlotEnforcesRolePermissions(String, int)[3]` | PASS | 0.005 |
| 47 | `createSlotEnforcesRolePermissions(String, int)[4]` | PASS | 0.006 |
| 48 | `createSlotEnforcesRolePermissions(String, int)[5]` | PASS | 0.005 |

#### MachineSlotControllerTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `getSlotsReturnsListAndCount` | PASS | 0.02 |
| 2 | `createSlotReturnsCreatedResponse` | PASS | 0.017 |
| 3 | `createSlotRejectsInvalidCapacityBeforeCallingService` | PASS | 0.014 |
| 4 | `technicianCannotCreateSlotConfiguration` | PASS | 0.01 |

#### TenantControllerTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `getTenantById_WhenIdIsInvalid_ShouldReturn400` | PASS | 0.013 |
| 2 | `getAllTenants_ShouldReturnTenantList` | PASS | 0.012 |
| 3 | `getTenantById_ShouldReturnTenant` | PASS | 0.007 |
| 4 | `getTenantById_WhenNotFound_ShouldReturn404` | PASS | 0.009 |

#### UserControllerSecurityTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `operationsManagerShouldNotAccessUserList` | PASS | 0.011 |
| 2 | `technicianShouldNotUpdateUser` | PASS | 0.034 |
| 3 | `brandAdminShouldAccessUpdateStatusEndpoint` | PASS | 0.008 |
| 4 | `superAdminShouldAccessUserList` | PASS | 0.006 |
| 5 | `inventoryStaffShouldNotLockUser` | PASS | 0.004 |
| 6 | `unauthenticatedUserShouldNotAccessUserList` | PASS | 0.003 |
| 7 | `brandAdminShouldAccessUserList` | PASS | 0.005 |
| 8 | `technicianShouldNotAccessUserList` | PASS | 0.005 |
| 9 | `operationsManagerShouldNotLockUser` | PASS | 0.004 |
| 10 | `operationsManagerShouldNotAccessUserDetail` | PASS | 0.005 |
| 11 | `inventoryStaffShouldNotAccessUserList` | PASS | 0.005 |

#### DatabaseIntegrationTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `applicationContextShouldLoad` | PASS | 0.018 |
| 2 | `shouldConnectToMySqlServer` | PASS | 0.017 |
| 3 | `shouldContainAllRequiredTables` | PASS | 0.003 |
| 4 | `shouldConnectToTestDatabase` | PASS | 0.003 |

#### AuthServiceTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `loginWithLockedAccountShouldThrowException` | PASS | 0.076 |
| 2 | `loginWithUnknownAccountShouldThrowException` | PASS | 0.002 |
| 3 | `loginWithEmailShouldReturnAuthResponse` | PASS | 0.002 |
| 4 | `loginWithUsernameShouldReturnAuthResponse` | PASS | 0.002 |
| 5 | `loginWithInactiveAccountShouldThrowException` | PASS | 0.003 |
| 6 | `loginWithWrongPasswordShouldThrowException` | PASS | 0.003 |
| 7 | `loginWithoutTenantShouldReturnNullTenantCode` | PASS | 0.004 |

#### JwtServiceTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `shouldReturnFalseForWrongUsername` | PASS | 0.124 |
| 2 | `shouldReturnFalseForTamperedToken` | PASS | 0.001 |
| 3 | `shouldDetectExpiredToken` | PASS | 2.504 |
| 4 | `shouldGenerateTokenSuccessfully` | PASS | 0.002 |
| 5 | `shouldReturnTrueForValidToken` | PASS | 0.001 |
| 6 | `shouldExtractCustomClaims` | PASS | 0.003 |

#### MachineServiceTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `updateMachine_DuplicateSerialNumber_Throws409` | PASS | 0.218 |
| 2 | `getAll_InvalidConnectionStatus_ThrowsException` | PASS | 0.003 |
| 3 | `getAll_FilterByOperationalStatus` | PASS | 0.001 |
| 4 | `createMachine_WithDuplicateSerialNumber_Throws409` | PASS | 0.003 |
| 5 | `createMachine_WithInactiveLocation_Throws409` | PASS | 0.003 |
| 6 | `updateOperationalStatus_ByBrandAdmin_ReenableDisabled_Success` | PASS | 0.002 |
| 7 | `getAll_RequestOtherTenant_Throws404` | PASS | 0.002 |
| 8 | `updateMachine_DuplicateMachineCode_Throws409` | PASS | 0.002 |
| 9 | `getAll_ByBrandAdmin_OnlySearchOwnTenant` | PASS | 0.002 |
| 10 | `updateConnectionStatus_ByPlatformAdmin_ToOnline_Throws403` | PASS | 0.002 |
| 11 | `updateMachine_DuplicateDeviceIdentity_Throws409` | PASS | 0.002 |
| 12 | `updateConnectionStatus_ByPlatformAdmin_ToOffline_Success` | PASS | 0.003 |
| 13 | `deleteMachine_OtherTenantMachine_Throws404` | PASS | 0.003 |
| 14 | `getById_OtherTenantMachine_Throws404` | PASS | 0.003 |
| 15 | `createMachine_WithOtherTenantLocation_Throws404` | PASS | 0.002 |
| 16 | `softDelete_SetsOperationalStatusDisabled` | PASS | 0.002 |
| 17 | `updateOperationalStatus_OtherTenantMachine_Throws404` | PASS | 0.002 |
| 18 | `updateConnectionStatus_ByInventoryStaff_Throws403` | PASS | 0.002 |
| 19 | `getAll_FilterByLocationId` | PASS | 0.001 |
| 20 | `updateMachine_ValidRequest_Success` | PASS | 0.002 |
| 21 | `updateOperationalStatus_InvalidStatus_ThrowsException` | PASS | 0.001 |
| 22 | `updateConnectionStatus_ByBrandAdmin_Throws403` | PASS | 0.002 |
| 23 | `updateConnectionStatus_ByTechnician_UpdatesConnectionOnly` | PASS | 0.001 |
| 24 | `getAll_ByPlatformAdmin_SearchAllTenants` | PASS | 0.001 |
| 25 | `updateMachine_WithOtherTenantLocation_Throws404` | PASS | 0.001 |
| 26 | `updateConnectionStatus_OtherTenantMachine_Throws404` | PASS | 0.002 |
| 27 | `createMachine_ByBrandAdmin_ForOtherTenant_Throws403` | PASS | 0.002 |
| 28 | `updateConnectionStatus_ByOperationsManager_Throws403` | PASS | 0.001 |
| 29 | `updateConnectionStatus_ByTechnician_ToOnline_Throws403` | PASS | 0.001 |
| 30 | `updateOperationalStatus_DoesNotModifyConnectionStatus` | PASS | 0.001 |
| 31 | `getAll_FilterByConnectionStatus` | PASS | 0.003 |
| 32 | `createMachine_ByBrandAdmin_DefaultsOfflineAndActive` | PASS | 0.002 |
| 33 | `createMachine_WithDuplicateMachineCode_Throws409` | PASS | 0.001 |
| 34 | `createMachine_WithDuplicateDeviceIdentity_Throws409` | PASS | 0.001 |
| 35 | `updateOperationalStatus_ByTechnician_ReenableDisabled_Throws403` | PASS | 0.001 |
| 36 | `inventoryStaff_CannotAccessMachines` | PASS | 0.002 |
| 37 | `updateOperationalStatus_ByTechnician_ToDisabled_Throws403` | PASS | 0.001 |
| 38 | `updateConnectionStatus_InvalidStatus_ThrowsException` | PASS | 0.001 |
| 39 | `updateMachine_OtherTenantMachine_Throws404` | PASS | 0.002 |

#### MachineSlotServiceTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `createSlotRejectsNegativeCurrentVolume` | PASS | 0.174 |
| 2 | `superAdminCanReadSlotFromAnotherTenant` | PASS | 0.002 |
| 3 | `updateSlotRejectsDisabledMachine` | PASS | 0.002 |
| 4 | `tenantCannotUpdateAnotherTenantsSlot` | PASS | 0.002 |
| 5 | `superAdminCannotAssignProductFromDifferentTenant` | PASS | 0.002 |
| 6 | `createSlotRejectsProductFromAnotherTenant` | PASS | 0.001 |
| 7 | `createSlotRejectsPositiveInventoryWithoutProduct` | PASS | 0.0 |
| 8 | `disableSlotSoftDisablesAnEmptySlot` | PASS | 0.001 |
| 9 | `updateSlotRejectsProductRemovalWhileInventoryRemains` | PASS | 0.001 |
| 10 | `createSlotRejectsZeroCapacity` | PASS | 0.002 |
| 11 | `updateSlotStatusRejectsDisabledSlot` | PASS | 0.002 |
| 12 | `inventoryStaffCannotUpdateSlotStatus` | PASS | 0.002 |
| 13 | `createSlotRejectsDuplicateSlotNumber` | PASS | 0.001 |
| 14 | `updateSlotRejectsDisabledSlot` | PASS | 0.001 |
| 15 | `updateSlotPreservesErrorStatus` | PASS | 0.002 |
| 16 | `createSlotCalculatesEmptyStatusAndStoresInitialVolume` | PASS | 0.002 |
| 17 | `updateSlotAllowsProductChangeWhenEmpty` | PASS | 0.001 |
| 18 | `tenantCannotCreateSlotOnAnotherTenantsMachine` | PASS | 0.003 |
| 19 | `disableSlotRefusesToDiscardRemainingInventory` | PASS | 0.002 |
| 20 | `technicianCannotCreateSlot` | PASS | 0.002 |
| 21 | `listSlotsRejectsCrossTenantProductReference` | PASS | 0.002 |
| 22 | `createSlotRejectsCurrentVolumeAboveCapacity` | PASS | 0.002 |
| 23 | `tenantCannotUpdateAnotherTenantsSlotStatus` | PASS | 0.002 |
| 24 | `updateSlotRejectsProductFromAnotherTenant` | PASS | 0.001 |
| 25 | `disableSlotIsIdempotent` | PASS | 0.001 |
| 26 | `tenantCannotListSlotsOfAnotherTenantsMachine` | PASS | 0.001 |
| 27 | `createSlotRecordsNonZeroInitialVolumeAsInventoryAdjustment` | PASS | 0.002 |
| 28 | `createSlotRejectsDisabledMachine` | PASS | 0.001 |
| 29 | `inventoryStaffCannotDisableSlot` | PASS | 0.002 |
| 30 | `tenantCannotDisableAnotherTenantsSlot` | PASS | 0.002 |
| 31 | `createSlotRejectsInactiveProduct` | PASS | 0.001 |
| 32 | `updateSlotStatusRejectsDisabledMachine` | PASS | 0.001 |
| 33 | `updateSlotDoesNotAllowCapacityBelowCurrentVolume` | PASS | 0.003 |
| 34 | `updateSlotRejectsProductChangeWhileInventoryRemains` | PASS | 0.002 |
| 35 | `createSlotRejectsNegativeThreshold` | PASS | 0.002 |
| 36 | `createSlotRejectsThresholdAboveCapacity` | PASS | 0.002 |
| 37 | `updateSlotStatusRejectsInvalidStatus` | PASS | 0.002 |
| 38 | `technicianCannotDisableSlot` | PASS | 0.002 |
| 39 | `tenantCannotReadAnotherTenantsSlot` | PASS | 0.002 |
| 40 | `updateSlotStatusRecalculatesInventoryStatuses` | PASS | 0.002 |
| 41 | `technicianCannotUpdateSlotConfiguration` | PASS | 0.001 |
| 42 | `updateSlotPreservesCurrentVolumeAndRecalculatesStatus` | PASS | 0.003 |

#### UserServiceTest

| STT | Test case (Surefire) | Kết quả | Time (s) |
|---:|---|---|---:|
| 1 | `brandAdminShouldNotLockAnotherBrandAdmin` | PASS | 0.049 |
| 2 | `superAdminShouldUpdateAnyUser` | PASS | 0.002 |
| 3 | `brandAdminShouldUpdateEmployeeInSameTenant` | PASS | 0.002 |
| 4 | `brandAdminShouldNotUpdateAnotherBrandAdmin` | PASS | 0.003 |
| 5 | `brandAdminShouldNotUpdateOwnAdminAccount` | PASS | 0.001 |
| 6 | `invalidUserStatusShouldBeRejected` | PASS | 0.001 |
| 7 | `superAdminShouldNotLockOwnAccount` | PASS | 0.002 |
| 8 | `brandAdminShouldLockEmployeeInSameTenant` | PASS | 0.001 |
| 9 | `brandAdminShouldNotUpdateOtherTenantUser` | PASS | 0.002 |
| 10 | `technicianShouldNotUpdateUsers` | PASS | 0.002 |

## TASK-021 — Regression cuối Sprint 4

Nguồn: ảnh terminal và bảng tổng hợp Surefire do nhóm cung cấp, 27/11/2026 02:47:34 +07:00; `./mvnw.cmd clean test` với RUN_INTEGRATION_TESTS=true, 32.783 giây, BUILD SUCCESS. 341/341 PASS, 0 failures/errors/skipped, 19 class. Mốc 233 trước đó là lịch sử, không cộng dồn. 145 service, 145 security/authorization, 11 controller, 39 integration, 1 application context. Không có thời gian từng class của lần cuối.

| Class | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| AuthorizationTestControllerTest | 6 | 0 | 0 | 0 |
| HealthControllerTest | 1 | 0 | 0 | 0 |
| MachineControllerSecurityTest | 48 | 0 | 0 | 0 |
| MachineControllerTest | 2 | 0 | 0 | 0 |
| MachineSlotControllerSecurityTest | 48 | 0 | 0 | 0 |
| MachineSlotControllerTest | 4 | 0 | 0 | 0 |
| TenantControllerSecurityTest | 25 | 0 | 0 | 0 |
| TenantControllerTest | 4 | 0 | 0 | 0 |
| UserControllerSecurityTest | 18 | 0 | 0 | 0 |
| AuthenticationIntegrationTest | 21 | 0 | 0 | 0 |
| BusinessFlowIntegrationTest | 14 | 0 | 0 | 0 |
| DatabaseIntegrationTest | 4 | 0 | 0 | 0 |
| ScentstationBackendApplicationTests | 1 | 0 | 0 | 0 |
| AuthServiceTest | 7 | 0 | 0 | 0 |
| JwtServiceTest | 6 | 0 | 0 | 0 |
| MachineServiceTest | 39 | 0 | 0 | 0 |
| MachineSlotServiceTest | 42 | 0 | 0 | 0 |
| TenantServiceTest | 26 | 0 | 0 | 0 |
| UserServiceTest | 25 | 0 | 0 | 0 |

| Tổng | 341 | 0 | 0 | 0 |

Authentication và BusinessFlow dùng SpringBootTest + MockMvc với filter thật, JDBC/MySQL thật, @Transactional rollback mặc định; không phải HTTP qua cổng mạng hoặc E2E trình duyệt. Fixture admin được insert trực tiếp vào DB test, role lấy từ seed, UUID riêng từng test. Kiểm tra SELECT DATABASE() trước ghi.

| Điều kiện issue | Bằng chứng cuối |
|---|---|
| Register/Login/JWT | Thay Register bằng cấp tài khoản; 21 authentication test, public register 401 |
| RBAC và tenant isolation | Security/service và integration, gồm cross-tenant resource |
| Quan hệ liên module | 14 business flow test; tạo tenant/user/location/product/machine/slot, ADJUSTMENT tồn ban đầu |
| Postman | Bằng chứng các task trước; chưa có bộ Postman đầy đủ cho lần cuối |
| Lỗi | Cấu hình DB test và tên cột inventory_transactions.slot_id đã sửa; regression PASS |
| Tài liệu | Bộ tài liệu chung cập nhật, chờ review/merge |

Không suy ra coverage 100%, kiểm thử concurrency, commit thực tế ngoài transaction test, MQTT/payment/dispense hay production readiness.

### DatabaseIntegrationTest

| ID | Method | Kết quả lần regression |
|---|---|---|
| DAT-01 | `applicationContextShouldLoad` | PASS |
| DAT-02 | `shouldConnectToTestDatabase` | PASS |
| DAT-03 | `shouldContainAllRequiredTables` | PASS |
| DAT-04 | `shouldConnectToMySqlServer` | PASS |

### AuthenticationIntegrationTest

| ID | Method | Kết quả lần regression |
|---|---|---|
| AUT-01 | `shouldLoginWithUsername` | PASS |
| AUT-02 | `shouldLoginWithEmail` | PASS |
| AUT-03 | `shouldRejectIncorrectPassword` | PASS |
| AUT-04 | `shouldRejectUnknownUser` | PASS |
| AUT-05 | `shouldRejectInvalidLoginRequest` | PASS |
| AUT-06 | `validJwtShouldAccessProtectedApi` | PASS |
| AUT-07 | `missingJwtShouldReturn401` | PASS |
| AUT-08 | `invalidJwtShouldReturn401` | PASS |
| AUT-09 | `tamperedJwtShouldReturn401` | PASS |
| AUT-10 | `shouldCreateTenantAndBrandAdminThenLogin` | PASS |
| AUT-11 | `createdUserPasswordShouldBeHashedWithBCrypt` | PASS |
| AUT-12 | `brandAdminShouldCreateEmployeeInOwnTenant` | PASS |
| AUT-13 | `shouldRejectDuplicateEmail` | PASS |
| AUT-14 | `shouldRejectDuplicateUsername` | PASS |
| AUT-15 | `technicianShouldNotAccessUserManagement` | PASS |
| AUT-16 | `brandAdminShouldNotCreatePlatformSuperAdmin` | PASS |
| AUT-17 | `brandAdminShouldNotReadAnotherTenantUser` | PASS |
| AUT-18 | `lockedUserShouldNotLogin` | PASS |
| AUT-19 | `lockedUserExistingJwtShouldBeRejected` | PASS |
| AUT-20 | `brandAdminShouldNotCreateTenant` | PASS |
| AUT-21 | `publicRegistrationShouldNotBeAllowed` | PASS |

### BusinessFlowIntegrationTest

| ID | Method | Kết quả lần regression |
|---|---|---|
| BUS-01 | `shouldCompleteBusinessConfigurationFlow` | PASS |
| BUS-02 | `shouldRecordInitialInventoryTransaction` | PASS |
| BUS-03 | `shouldRejectCrossTenantLocationAccess` | PASS |
| BUS-04 | `shouldRejectCrossTenantProductAccess` | PASS |
| BUS-05 | `shouldRejectCrossTenantMachineAccess` | PASS |
| BUS-06 | `shouldRejectCrossTenantSlotAccess` | PASS |
| BUS-07 | `shouldRejectProductAssignmentFromAnotherTenant` | PASS |
| BUS-08 | `shouldRejectDuplicateSlotNumber` | PASS |
| BUS-09 | `technicianShouldReadButNotCreateMachineSlot` | PASS |
| BUS-10 | `inventoryStaffShouldCreateSlotButNotDisableIt` | PASS |
| BUS-11 | `shouldRejectDisablingSlotWithRemainingInventory` | PASS |
| BUS-12 | `shouldSoftDisableEmptySlot` | PASS |
| BUS-13 | `platformAdminShouldReadResourcesAcrossTenants` | PASS |
| BUS-14 | `protectedBusinessEndpointsShouldRequireJwt` | PASS |

## Account Management & Tenant Identity — Regression Test Report

Ngày kiểm thử: 28/11/2026.

### Automated Testing

Công cụ: JUnit, Mockito, Spring Boot Test, MockMvc, Maven Surefire và MySQL Test Database.

Lệnh kiểm thử:

```powershell
.\mvnw.cmd clean test
```

| Metric | Result |
|---|---:|
| Tests run | 420 |
| Passed | 420 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build | SUCCESS |

Số lượng test tăng từ 341 lên 420, bổ sung 79 test so với baseline Sprint 4.

### Manual API Testing — Postman

| ID | Test scenario | Expected | Actual | Result |
|---|---|---|---|---|
| AM-01 | Login and tenant identity | 200 | 200 | PASS |
| AM-02 | Retrieve current profile | 200 | 200 | PASS |
| AM-03 | Change password | 200 | 200 | PASS |
| AM-04 | Access using revoked JWT | 401 | 401 | PASS |
| AM-05 | Login with new password | 200 | 200 | PASS |
| AM-06 | Incorrect current password | 400 | 400 | PASS |
| AM-07 | Administrator password reset | 200 | 200 | PASS |
| AM-08 | Login with temporary password | 200 | 200 | PASS |
| AM-09 | Business API before mandatory password change | 403 | 403 | PASS |
| AM-10 | Mandatory password change and restored access | 200 | 200 | PASS |
| AM-11 | Cross-tenant password reset | 404 | 404 | PASS |
| AM-12 | Unauthorized employee password reset | 403 | 403 | PASS |

### Conclusion

Backend Account Management đã vượt qua toàn bộ bộ kiểm thử tự động và các kịch bản Postman đã thực hiện.

Các chức năng đã được kiểm chứng:

- Authentication và Tenant Identity.
- Current User Profile.
- Change Password.
- Administrator Password Reset.
- Mandatory Password Change.
- JWT Revocation.
- Role-based Access Control.
- Tenant Isolation.

Frontend integration và kiểm thử end-to-end toàn hệ thống sẽ được thực hiện trong giai đoạn tiếp theo.

## TASK-022 — MQTT Device Communication — Test Report

- Sprint: Sprint 5
- Test date: 2026-11-30
- Branch: feature/sprint5-backend-integration
- Module: MQTT Device Communication
- Verification status: PASSED

### Automated Testing

| Test suite | Tests | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|
| DatabaseIntegrationTest | 4 | 4 | 0 | 0 | 0 |
| MqttGatewayIntegrationTest | 1 | 1 | 0 | 0 | 0 |
| Final backend regression | 437 | 437 | 0 | 0 | 0 |

The individual test results are included in the final regression total and must not be counted twice.

Final Maven execution:

```text
Tests run: 437, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS

Total time: 58.679 s
Finished at: 2026-11-30T03:31:15+07:00
```

Command:

```powershell
.\mvnw.cmd clean test
```

### Live MQTT Verification

| Test ID | Scenario | Actual result | Status |
|---|---|---|---|
| MQTT-01 | Broker startup | Mosquitto started successfully | PASS |
| MQTT-02 | Backend authentication | Backend connection accepted | PASS |
| MQTT-03 | Device authentication | Device connection accepted | PASS |
| MQTT-04 | Invalid credentials | Connection rejected | PASS |
| MQTT-05 | Anonymous connection | Connection rejected | PASS |
| MQTT-06 | Cross-device publishing | Publishing rejected by ACL | PASS |
| MQTT-07 | Spring Boot MQTT connection | Connected and subscribed | PASS |
| MQTT-08 | HEARTBEAT | Heartbeat event published | PASS |
| MQTT-09 | TELEMETRY | Telemetry event published | PASS |
| MQTT-10 | DISPENSE_ACK | DeviceAck event published | PASS |
| MQTT-11 | DISPENSE_RESULT | DeviceResult event published | PASS |
| MQTT-12 | DEVICE_FAULT | DeviceFault event published | PASS |
| MQTT-13 | Incorrect device identity | Message discarded | PASS |
| MQTT-14 | Mismatched machine ID | Message discarded | PASS |
| MQTT-15 | Invalid result volume | Message discarded | PASS |
| MQTT-16 | Unsupported message type | Message discarded | PASS |
| MQTT-17 | Broker disconnection | Connection loss detected | PASS |
| MQTT-18 | Automatic reconnection | Backend reconnected | PASS |
| MQTT-19 | Automatic resubscription | Status and event subscriptions restored | PASS |
| MQTT-20 | Heartbeat after reconnect | Heartbeat event published | PASS |
| MQTT-21 | Real Java gateway publishing | Device received command payload | PASS |

Live MQTT verification: 21/21 scenarios passed.

### Real Broker Integration Test

Test class:

`com.scentstation.integration.MqttGatewayIntegrationTest`

Test method:

`publishesCommandThroughRealBroker`

The test invokes the actual Java MqttGateway and sends a command through an authenticated Mosquitto broker to a test device client.

Observed output:

```text
REAL MQTT INTEGRATION TEST PASSED
Topic: scentstation/1/command

Tests run: 1, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS
```

Received command fields:

| Field | Observed value |
|---|---|
| type | DISPENSE_COMMAND |
| commandId | Unique integration test command ID |
| machineId | 1 |
| deviceIdentity | scent-device-0001 |
| slotId | 1 |
| volumeMl | 0.5 |
| timestamp | UTC ISO-8601 timestamp |

The test verifies MQTT command transport. It does not execute a physical spray.

### Message Routing Evidence

The Spring Boot backend successfully published the following typed events:

```text
MQTT event published: type=Heartbeat, machineId=1
MQTT event published: type=Telemetry, machineId=1
MQTT event published: type=DeviceAck, machineId=1
MQTT event published: type=DeviceResult, machineId=1
MQTT event published: type=DeviceFault, machineId=1
```

Invalid messages were rejected with the following validation reasons:

```text
Unknown device
Machine mismatch
Invalid result volume
Unsupported message type/topic
```

### Connection Recovery Evidence

The broker was restarted while the Spring Boot backend remained running.

Observed recovery sequence:

```text
MQTT connection lost; automatic reconnect is enabled

MQTT reconnected to tcp://127.0.0.1:1883;
subscribed to device status and events

MQTT event published: type=Heartbeat, machineId=1
```

The backend recovered its MQTT connection and subscriptions without requiring an application restart.

### Issues Encountered and Resolution

| Issue | Resolution | Final status |
|---|---|---|
| MySQL authentication failure | Corrected test database credentials | Resolved |
| MQTT device authentication failure | Corrected device credentials | Resolved |
| MQTT backend authentication failure | Corrected backend credentials | Resolved |
| Spring ApplicationContext startup failure | Applied integration profile to contextLoads test | Resolved |
| Paho runtime persistence directory appeared in Git status | Added runtime directory to .gitignore | Resolved |

The contextLoads test now uses the integration database instead of the default application database configuration.

### Security Verification

- Anonymous connections rejected.
- Invalid credentials rejected.
- Cross-device topic publishing rejected.
- Device identity validated against the database.
- MQTT passwordfile and local ACL excluded from Git.
- Mosquitto runtime data and logs excluded from Git.
- Paho runtime persistence directory excluded from Git.
- Broker restricted to localhost for development.

### Acceptance Criteria Evaluation

| Acceptance criterion | Result |
|---|---|
| Live MQTT communication | PASS |
| Authentication and device isolation | PASS |
| Incoming message validation | PASS |
| Typed event publication | PASS |
| Automatic reconnection | PASS |
| Automatic resubscription | PASS |
| Real broker command publishing | PASS |
| Full backend regression | PASS — 437/437 |
| Runtime file exclusion | PASS |

### Limitations

- The MQTT broker uses authenticated local connections without TLS.
- Live testing uses MQTT test clients rather than physical hardware.
- QoS 1 does not guarantee exactly-once physical execution.
- Successful event publication does not prove downstream business processing.
- The default application profile is not covered by the integration context smoke test.
- Order, payment, dispense, inventory and monitoring integration require subsequent verification.

### Conclusion

TASK-022 successfully passed MQTT transport verification and the final backend regression.

Final results:

- Live MQTT verification: 21/21 scenarios passed.
- Real broker integration: 1/1 test passed.
- Backend regression: 437/437 tests passed.
- Failures: 0.
- Errors: 0.
- Skipped: 0.

The MQTT communication module is ready for integration with the subsequent Sprint 5 business modules.

See [TASK-022 implementation documentation](../tasks/TASK-022.md) and the [MQTT wire contract](../../iot/protocol/mqtt-message-contract.md).

---

## TASK-023 — Kiosk Dispense Control Test Report

### Test execution summary

| Item | Information |
|---|---|
| Task | TASK-023 |
| Module | Kiosk Dispense Control |
| Integration branch | feature/sprint5-backend-integration |
| Test database | scentstation_test |
| MQTT broker | Eclipse Mosquitto |
| Test completion date | December 1, 2026 |
| Final result | PASS |

### Automated test results

| Test suite | Tests | Failures | Errors | Skipped | Result |
|---|---:|---:|---:|---:|---|
| Targeted dispense suite | 66 | 0 | 0 | 0 | PASS |
| Real MQTT dispense integration | 3 | 0 | 0 | 0 | PASS |
| Final backend regression | 506 | 0 | 0 | 0 | PASS |

The targeted and MQTT integration tests are included in the final regression suite and must not be counted again when calculating the total number of tests.

### Targeted dispense verification

The targeted test suite covers the dispense service, dispatch worker, timeout job, controller security and database integration.

The final targeted execution completed successfully:

```text
Tests run: 66, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS

Total time: 13.063 s
Finished at: 2026-12-01T01:27:13+07:00
```

### Database integration verification

The dispense module was tested against the MySQL integration database.

Verification included:

- Command persistence.
- Execution persistence.
- Duplicate execution prevention.
- Transaction rollback.
- Concurrent command creation for the same order.
- Concurrent command creation for the same slot.
- Concurrent worker claim protection.

A concurrency test initially detected that two workers could successfully claim the same command.

The dispatch implementation was corrected to retrieve a scalar candidate projection before acquiring transactional locks and to recheck the command status after locking.

The affected concurrency test passed after the correction.

### Real MQTT integration verification

The dispense module was connected to the real Mosquitto broker using authenticated MQTT clients.

The integration tests exercised command publication and simulated device responses.

| Scenario | Result |
|---|---|
| Successful dispensing response | PASS |
| Duplicate device result | PASS |
| Failed dispensing response | PASS |

Execution evidence:

```text
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS

Total time: 39.368 s
Finished at: 2026-12-01T01:39:19+07:00
```

### Issues encountered and resolution

| Issue | Resolution | Final status |
|---|---|---|
| Dispatch worker referenced outdated service methods | Updated worker to use transactional command claiming | Resolved |
| Timeout job referenced outdated service methods | Updated timeout processing methods | Resolved |
| Existing unit tests referenced outdated interfaces | Updated test fixtures and service expectations | Resolved |
| Product test fixture could not use an ID setter | Used ReflectionTestUtils for test fixture initialization | Resolved |
| Concurrent workers could claim the same command | Introduced scalar candidate projection, transactional locking and status revalidation | Resolved |
| Background scheduling could interfere with integration tests | Disabled dispense scheduling in the integration test profile | Resolved |

### Final regression evidence

Command:

```powershell
.\mvnw.cmd clean test
```

Final Maven output:

```text
[INFO] Results:
[INFO]
[INFO] Tests run: 506, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] BUILD SUCCESS
[INFO]
[INFO] Total time: 49.064 s
[INFO] Finished at: 2026-12-01T01:40:52+07:00
```

### Regression comparison

| Development milestone | Tests passed |
|---|---:|
| Account Management | 420 |
| TASK-022 MQTT Communication | 437 |
| TASK-023 Dispense Control | 506 |

The final TASK-023 regression contains 69 more tests than the TASK-022 regression baseline.

### Acceptance criteria evaluation

| Acceptance criterion | Result |
|---|---|
| Dispense command management | PASS |
| Command dispatch validation | PASS |
| Timeout and pending expiration handling | PASS |
| Idempotent result processing | PASS |
| Role-based authorization | PASS |
| Database transaction verification | PASS |
| Concurrent command creation protection | PASS |
| Concurrent worker claim protection | PASS |
| Real MQTT dispense integration | PASS — 3/3 |
| Full backend regression | PASS — 506/506 |

### Limitations

- Tests use simulated MQTT devices rather than physical dispensing hardware.
- Physical exactly-once execution is not guaranteed by MQTT QoS 1.
- Full payment and order orchestration is not included in this verification.
- Inventory deduction and monitoring updates require separate integration tests.
- The default application profile is not covered by the integration profile context smoke test.
- Credential exclusion must be verified during the final Git review.

### Conclusion

TASK-023 successfully passed its module-level functional, security, database, concurrency and real MQTT integration tests.

Final results:

- Targeted dispense tests: 66/66 passed.
- Real MQTT dispense integration: 3/3 passed.
- Full backend regression: 506/506 passed.
- Failures: 0.
- Errors: 0.
- Skipped: 0.

The dispense control module is ready for subsequent Sprint 5 payment, order and inventory integration.

See [TASK-023 implementation documentation](../tasks/TASK-023.md) for implementation details.

---

## TASK-024 — Payment Integration Test Report

### Test execution summary

| Item | Information |
|---|---|
| Task | TASK-024 |
| Module | Payment Integration |
| Sprint | Sprint 5 |
| Integration branch | feature/sprint5-backend-integration |
| Test database | scentstation_test |
| Payment provider | MOCK |
| Test completion date | December 3, 2026 |
| Automated test result | PASS |

### Automated test results

| Test suite | Tests | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|
| PaymentIntegrationTest | 6 | 6 | 0 | 0 | 0 |
| Final backend regression | 536 | 536 | 0 | 0 | 0 |

The payment integration tests are included in the final regression total and must not be counted twice.

### Manual API verification — Postman

| Test scenario | Expected | Actual | Result |
|---|---|---|---|
| Retrieve payment list | 200 | 200 | PASS |
| Retrieve valid payment details | 200 | 200 | PASS |
| Filter payments by order ID | 200 | 200 | PASS |
| Filter payments by status | 200 | 200 | PASS |
| Retrieve nonexistent payment | 404 | 404 | PASS |
| Operations Manager reads payments | 200 | 200 | PASS |
| Technician reads payments | 403 | 403 | PASS |
| Inventory Staff reads payments | 403 | 403 | PASS |
| Management request without JWT | 401 | 401 | PASS |
| Kiosk request without valid order token | 404 | 404 | PASS |

These results summarize the manual API verification recorded during TASK-024 development. They do not represent a complete end-to-end Kiosk payment workflow.

### Database integration verification

The PaymentIntegrationTest suite was executed against the isolated MySQL integration database.

```text
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS
```

Result: 6/6 tests passed.

The individual test method results are not reproduced in this report because the complete Surefire XML breakdown has not been attached.

### Issues encountered and resolution

| Issue | Resolution | Final status |
|---|---|---|
| LazyInitializationException when accessing Payment–Order information | Corrected transaction and data retrieval handling | Resolved |
| Management callback tenant validation | Added processManagementCallback handling | Resolved |
| Payment integration database configuration | Used isolated MySQL test database | Resolved |
| Payment endpoint authorization | Updated Kiosk and management security handling | Resolved |
| HTTP 500 during payment access verification | Corrected payment data access handling | Resolved |

### Security implementation verification

The current implementation includes:

- JWT authentication for management endpoints.
- Role-based access control.
- Tenant-scoped payment access.
- HMAC-SHA256 Kiosk order tokens.
- Order-specific token validation.
- Token expiration after 24 hours.
- Minimum Kiosk secret length of 32 UTF-8 bytes.
- Constant-time token signature comparison.
- Mock callback restricted to the demo profile.
- Validation of supported callback statuses and gateway transaction ID requirements.

The MOCK provider is not a real payment gateway. Its signature request field is not cryptographically verified.

### Final regression evidence

Command:

```powershell
.\mvnw.cmd clean test
```

Recorded Maven execution summary:

```text
Tests run: 536, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS

Total time: 01:14 min
Finished at: 2026-12-03T03:18:24+07:00
```

### Regression comparison

| Development milestone | Tests passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| Sprint 4 final regression | 341 | 0 | 0 | 0 |
| Account Management | 420 | 0 | 0 | 0 |
| TASK-022 MQTT Communication | 437 | 0 | 0 | 0 |
| TASK-023 Dispense Control | 506 | 0 | 0 | 0 |
| TASK-024 Payment Integration | 536 | 0 | 0 | 0 |

The final TASK-024 regression contains 30 more tests than the TASK-023 baseline.

### Acceptance criteria evaluation

| Acceptance criterion | Result |
|---|---|
| Payment module implementation | Implemented |
| Management Payment API | PASS — recorded API scenarios |
| Management role authorization | PASS — recorded API scenarios |
| Invalid Kiosk token rejection | PASS — recorded API scenario |
| Payment callback validation | Implemented; individual test evidence not reproduced |
| Payment callback idempotency | Implemented; individual test evidence not reproduced |
| Payment database integration | PASS — 6/6 |
| Full backend regression | PASS — 536/536 |
| Real payment gateway integration | Out of scope |
| Complete Kiosk payment workflow | Pending TASK-025 |
| Payment-to-Dispense orchestration | Pending TASK-025 |
| Inventory deduction | Pending TASK-026 |
| Final Git credential review | Pending final commit review |

### Limitations

- Payment processing uses a simulated MOCK provider.
- No real financial transaction is executed.
- Real gateway signature verification is not implemented.
- Callback paidAt is not trusted as the successful payment timestamp; the backend generates its own UTC timestamp.
- Full Order–Payment–Dispense–Inventory integration has not been verified.
- Dedicated concurrent payment creation and callback verification require individual test evidence before being reported as passed.
- A successful regression does not imply 100% code coverage.
- Test results were recorded from the development environment; Maven was not rerun during documentation preparation.

### Conclusion

TASK-024 successfully completed the recorded Payment API verification, database integration testing and final backend regression.

Final results:

- Payment integration tests: 6/6 passed.
- Full backend regression: 536/536 passed.
- Failures: 0.
- Errors: 0.
- Skipped: 0.
- Build: SUCCESS.

The Payment module is ready for subsequent integration with the Order and Dispense workflow in TASK-025.

See [TASK-024 implementation documentation](../tasks/TASK-024.md) for implementation details.