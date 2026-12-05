# Kế hoạch kiểm thử hệ thống ScentStation

## 1. Phạm vi và phương pháp

JUnit/Mockito cho nghiệp vụ, MockMvc cho hợp đồng HTTP và RBAC; integration test với MySQL test riêng; end-to-end cho frontend, thanh toán sandbox và MQTT simulator. Không sử dụng dữ liệu production. Chạy `cd backend` rồi `.\mvnw.cmd clean test` trên Windows. Lưu Surefire XML làm bằng chứng; không ghi token hoặc mật khẩu vào tài liệu.

## 2. Ma trận kiểm thử theo module

| Module | Kịch bản cần kiểm tra | Tiêu chí |
|---|---|---|
| Auth/JWT | Login đúng/sai, token hết hạn, thiếu token | 401 khi chưa xác thực |
| Tenant/User/RBAC | 5 role, truy cập chéo tenant, khóa user | 403 khi thiếu quyền; không lộ dữ liệu tenant khác |
| Location/Product | CRUD, SKU trùng, liên kết máy/slot, soft delete | Không xóa vật lý; từ chối liên kết không hợp lệ |
| Machine | CRUD, bộ lọc, mã trùng, location khác tenant | 200/201 hợp lệ; 400/403/404/409 tùy lỗi |
| Machine status | OFFLINE hợp lệ, ONLINE thủ công, trạng thái sai, DISABLED | Hai trạng thái độc lập; ONLINE thủ công bị chặn |
| Slot | Gán sản phẩm cùng tenant, dung tích, slot trùng | Không vượt dung tích hoặc truy cập chéo tenant |
| Kiosk/Order | Máy không sẵn sàng, giá, tạo order | Không cho giao dịch không hợp lệ |
| Payment | Callback trùng, sai số tiền, sai currency, gateway transaction ID, RBAC, Kiosk token | Không xác nhận thanh toán sai hoặc lặp; chữ ký gateway thật nằm ngoài phạm vi MVP |
| Dispensing | Command trùng, timeout, ACK, kết quả muộn | Tối đa một lần xịt thành công/order; timeout cần đối soát |
| MQTT | Heartbeat, mất kết nối, message trùng | Xác thực thiết bị, không xử lý lặp |
| Inventory | Refill, adjustment, dispense thành công/thất bại | Chỉ trừ tồn khi xác nhận xịt thành công |
| Alert/Maintenance | Cảnh báo, xử lý ticket, phân quyền | Không lộ dữ liệu tenant khác |
| Reporting/Audit | Tổng hợp, lọc tenant, nhật ký | Dữ liệu nhất quán, không lộ bí mật |
| Frontend | Login/logout, route guard, lỗi API | Đúng dashboard, xử lý lỗi rõ ràng |

## 3. Điều kiện hoàn thành

Mỗi module cần test nghiệp vụ, phân quyền, dữ liệu biên và lỗi; regression không có failure/error; kiểm thử tích hợp có bằng chứng riêng. Các kịch bản trên là kế hoạch, không phải kết quả đã chạy. Xem [báo cáo chung](test-report.md).

## 4. Kiểm thử chi tiết quản lý khe

| Nhóm | Kịch bản | Kỳ vọng |
|---|---|---|
| Volume | capacity=0, volume âm/vượt capacity, threshold âm/vượt capacity | 400; không ghi dữ liệu |
| Product | khác tenant, inactive, null khi tồn dương | 404/409/400 |
| Configuration | đổi/gỡ product khi còn tồn; đổi khi hết tồn; trùng số khe | 409 hoặc thành công hợp lệ |
| Status | EMPTY, LOW_STOCK, AVAILABLE, ERROR, DISABLED | Tính đúng; giữ ERROR khi PUT; DELETE idempotent |
| Tenant | list/create/detail/update/PATCH/delete khác tenant | 404; không ghi dữ liệu |
| RBAC | 5 role x 6 route; thiếu authentication | 30 trường hợp role; 6 trường hợp 401 |
| Inventory | tồn ban đầu dương, bằng 0, disable khi còn tồn | ADJUSTMENT đúng user/volume; không ghi thừa; 409 |
| Integration (chưa xác nhận) | MySQL thật, rollback khi insert transaction lỗi, tạo khe trùng đồng thời, JWT thật | Không mất tồn, không ghi dở dang, không lộ tenant |
| E2E (giai đoạn sau) | Kiosk/order/dispense với slot DISABLED/ERROR/EMPTY | Không cho phun hoặc tạo giao dịch không hợp lệ |

Chạy regression chung một lần sau khi hoàn thiện source. Không cần lặp lại toàn bộ Postman chỉ để chứng minh các mock test đã PASS; bằng chứng tích hợp vẫn được theo dõi riêng.


## TASK-021 — Kiểm thử tích hợp và nghiệm thu Sprint 4

| ID | Kịch bản | Kỳ vọng |
|---|---|---|
| IT-DB-001 | Khởi động Spring context | JdbcTemplate được inject; Hibernate validate thành công |
| IT-DB-002 | SELECT DATABASE() | scentstation_test |
| IT-DB-003 | Đếm base table | 21 |
| IT-DB-004 | SELECT 1 | 1 |

Chạy opt-in theo README. Regression cuối gồm 341 test, trong đó 39 integration. Đối chiếu Postman cũ; thay luồng Register bằng cấp tài khoản có kiểm soát. Không đánh đồng mock test với E2E. Báo cáo chi tiết nằm trong test-report.md.

## Kịch bản tích hợp cuối

Chuẩn bị schema test 21 bảng và seed 5 role; bật biến môi trường theo README. Authentication/BusinessFlow dùng MockMvc, JWT thật, fixture UUID, transaction rollback. Kiểm tra DB đúng trước ghi. Kỳ vọng toàn bộ assertion thành công; tên method dưới đây là định danh kịch bản, kết quả thực tế xem test-report.

### DatabaseIntegrationTest

| ID | Method | Kỳ vọng |
|---|---|---|
| DAT-01 | `applicationContextShouldLoad` | Assertion thành công |
| DAT-02 | `shouldConnectToTestDatabase` | Assertion thành công |
| DAT-03 | `shouldContainAllRequiredTables` | Assertion thành công |
| DAT-04 | `shouldConnectToMySqlServer` | Assertion thành công |

### AuthenticationIntegrationTest

| ID | Method | Kỳ vọng |
|---|---|---|
| AUT-01 | `shouldLoginWithUsername` | Assertion thành công |
| AUT-02 | `shouldLoginWithEmail` | Assertion thành công |
| AUT-03 | `shouldRejectIncorrectPassword` | Assertion thành công |
| AUT-04 | `shouldRejectUnknownUser` | Assertion thành công |
| AUT-05 | `shouldRejectInvalidLoginRequest` | Assertion thành công |
| AUT-06 | `validJwtShouldAccessProtectedApi` | Assertion thành công |
| AUT-07 | `missingJwtShouldReturn401` | Assertion thành công |
| AUT-08 | `invalidJwtShouldReturn401` | Assertion thành công |
| AUT-09 | `tamperedJwtShouldReturn401` | Assertion thành công |
| AUT-10 | `shouldCreateTenantAndBrandAdminThenLogin` | Assertion thành công |
| AUT-11 | `createdUserPasswordShouldBeHashedWithBCrypt` | Assertion thành công |
| AUT-12 | `brandAdminShouldCreateEmployeeInOwnTenant` | Assertion thành công |
| AUT-13 | `shouldRejectDuplicateEmail` | Assertion thành công |
| AUT-14 | `shouldRejectDuplicateUsername` | Assertion thành công |
| AUT-15 | `technicianShouldNotAccessUserManagement` | Assertion thành công |
| AUT-16 | `brandAdminShouldNotCreatePlatformSuperAdmin` | Assertion thành công |
| AUT-17 | `brandAdminShouldNotReadAnotherTenantUser` | Assertion thành công |
| AUT-18 | `lockedUserShouldNotLogin` | Assertion thành công |
| AUT-19 | `lockedUserExistingJwtShouldBeRejected` | Assertion thành công |
| AUT-20 | `brandAdminShouldNotCreateTenant` | Assertion thành công |
| AUT-21 | `publicRegistrationShouldNotBeAllowed` | Assertion thành công |

### BusinessFlowIntegrationTest

| ID | Method | Kỳ vọng |
|---|---|---|
| BUS-01 | `shouldCompleteBusinessConfigurationFlow` | Assertion thành công |
| BUS-02 | `shouldRecordInitialInventoryTransaction` | Assertion thành công |
| BUS-03 | `shouldRejectCrossTenantLocationAccess` | Assertion thành công |
| BUS-04 | `shouldRejectCrossTenantProductAccess` | Assertion thành công |
| BUS-05 | `shouldRejectCrossTenantMachineAccess` | Assertion thành công |
| BUS-06 | `shouldRejectCrossTenantSlotAccess` | Assertion thành công |
| BUS-07 | `shouldRejectProductAssignmentFromAnotherTenant` | Assertion thành công |
| BUS-08 | `shouldRejectDuplicateSlotNumber` | Assertion thành công |
| BUS-09 | `technicianShouldReadButNotCreateMachineSlot` | Assertion thành công |
| BUS-10 | `inventoryStaffShouldCreateSlotButNotDisableIt` | Assertion thành công |
| BUS-11 | `shouldRejectDisablingSlotWithRemainingInventory` | Assertion thành công |
| BUS-12 | `shouldSoftDisableEmptySlot` | Assertion thành công |
| BUS-13 | `platformAdminShouldReadResourcesAcrossTenants` | Assertion thành công |
| BUS-14 | `protectedBusinessEndpointsShouldRequireJwt` | Assertion thành công |

## Account Management & Tenant Identity — Test Plan

### Testing objectives

- Verify authentication and tenant identity.
- Verify current user profile retrieval.
- Verify password change and administrative password reset.
- Verify mandatory password change enforcement.
- Verify JWT revocation.
- Verify role-based access control and tenant isolation.

### Test scenarios

| ID | Scenario | Expected result |
|---|---|---|
| AM-01 | Login with valid credentials | HTTP 200 and tenant identity |
| AM-02 | Retrieve current user profile | HTTP 200 |
| AM-03 | Change password successfully | HTTP 200 |
| AM-04 | Access API using revoked JWT | HTTP 401 |
| AM-05 | Login with new password | HTTP 200 |
| AM-06 | Change password with incorrect current password | HTTP 400 |
| AM-07 | Administrator resets password | HTTP 200 |
| AM-08 | Login with temporary password | HTTP 200 |
| AM-09 | Access business API before mandatory password change | HTTP 403 |
| AM-10 | Complete mandatory password change | HTTP 200 and restored access |
| AM-11 | Cross-tenant password reset | HTTP 404 |
| AM-12 | Unauthorized employee password reset | HTTP 403 |

### Testing tools

- JUnit
- Mockito
- Spring Boot Test
- MockMvc
- Maven Surefire
- Postman
- MySQL Test Database

### Acceptance criteria

- All automated tests pass.
- All planned manual API scenarios pass.
- Revoked JWTs cannot access protected resources.
- Unauthorized users cannot reset passwords.
- Tenant isolation is maintained.
- Mandatory password changes are enforced by the backend.

## TASK-022 — MQTT Device Communication — Test Plan

### Testing objectives

- Verify bidirectional MQTT communication between the backend and registered IoT devices.
- Verify MQTT authentication and device topic isolation.
- Validate incoming MQTT messages against the wire contract.
- Verify typed Spring event publication.
- Verify automatic reconnection and subscription recovery.
- Verify command publishing through a real MQTT broker.
- Ensure existing backend functionality remains unaffected.

### Testing environment

| Component | Configuration |
|---|---|
| Backend | Spring Boot |
| MQTT broker | Eclipse Mosquitto 2.1.4 |
| MQTT client | Eclipse Paho 1.2.5 |
| Protocol | MQTT 3.1.1 |
| Broker address | tcp://127.0.0.1:1883 |
| Quality of Service | QoS 1 |
| Retain | false |
| Database | MySQL — scentstation_test |
| Testing framework | JUnit, Mockito, Spring Boot Test |
| Build tool | Maven Wrapper |
| Infrastructure | Docker Compose |

### Test scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| MQTT-01 | Start Mosquitto broker | Broker starts successfully |
| MQTT-02 | Authenticate backend account | Connection accepted |
| MQTT-03 | Authenticate registered device | Connection accepted |
| MQTT-04 | Connect with invalid credentials | Connection rejected |
| MQTT-05 | Connect anonymously | Connection rejected |
| MQTT-06 | Publish to another device's topic | Publishing rejected |
| MQTT-07 | Start MQTT-enabled Spring Boot | Backend connects and subscribes |
| MQTT-08 | Publish valid HEARTBEAT | Heartbeat event published |
| MQTT-09 | Publish valid TELEMETRY | Telemetry event published |
| MQTT-10 | Publish valid DISPENSE_ACK | DeviceAck event published |
| MQTT-11 | Publish valid DISPENSE_RESULT | DeviceResult event published |
| MQTT-12 | Publish valid DEVICE_FAULT | DeviceFault event published |
| MQTT-13 | Publish incorrect device identity | Message discarded |
| MQTT-14 | Publish mismatched machine ID | Message discarded |
| MQTT-15 | Publish invalid result volume | Message discarded |
| MQTT-16 | Publish unsupported message type | Message discarded |
| MQTT-17 | Stop or restart broker | Connection loss detected |
| MQTT-18 | Restore broker availability | Backend reconnects automatically |
| MQTT-19 | Reconnect MQTT client | Subscriptions restored |
| MQTT-20 | Publish heartbeat after reconnection | Event published successfully |
| MQTT-21 | Publish command using Java MqttGateway | Device client receives valid command |

### Automated testing

| Test class | Purpose |
|---|---|
| MqttGatewayTest | Verify command serialization, topic, QoS and retain configuration |
| MqttMessageRouterTest | Verify message validation and typed event routing |
| MqttSubscriberTest | Verify MQTT subscriber behavior |
| MqttGatewayIntegrationTest | Verify actual command publishing through Mosquitto |
| DatabaseIntegrationTest | Verify database integration |
| ScentstationBackendApplicationTests | Verify Spring ApplicationContext startup using the integration profile |

### Regression testing

Execute the full backend test suite with database integration and real MQTT integration enabled.

Required environment variables:

- RUN_INTEGRATION_TESTS=true
- MQTT_INTEGRATION_TEST=true
- MQTT_ENABLED=false
- TEST_DB_PASSWORD
- TEST_JWT_SECRET
- MQTT_BROKER_URL
- MQTT_PASSWORD
- MQTT_DEVICE_PASSWORD

The Spring application MQTT connection is disabled during ordinary regression contexts. The dedicated MQTT integration test connects directly to the real broker.

Execute from the backend directory:

```powershell
.\mvnw.cmd clean test
```

### Acceptance criteria

- All planned live MQTT scenarios pass.
- All automated MQTT tests pass.
- Real broker integration test passes without being skipped.
- Full backend regression completes with zero failures, errors and skipped tests.
- MQTT credentials and runtime persistence files are excluded from Git.
- The MQTT wire contract and setup instructions are documented.

### Scope limitations

TASK-022 verifies MQTT transport and message routing.

Physical dispensing, payment processing, order lifecycle, inventory deduction and monitoring business updates require separate cross-module integration tests.

Real broker tests must run in an isolated development environment without physical dispensing hardware.

---

## TASK-023 — Kiosk Dispense Control Test Plan

### Testing objectives

- Verify dispense command creation and validation.
- Verify command lifecycle transitions.
- Verify dispatch eligibility and timeout handling.
- Verify tenant isolation and role-based authorization.
- Verify idempotent command and execution processing.
- Verify database transaction consistency.
- Verify concurrent command creation and worker claim protection.
- Verify real MQTT communication between dispense services and simulated devices.
- Ensure existing backend functionality remains unaffected.

### Testing environment

| Component | Configuration |
|---|---|
| Backend | Spring Boot |
| Database | MySQL — scentstation_test |
| MQTT broker | Eclipse Mosquitto |
| MQTT client | Eclipse Paho |
| Protocol | MQTT 3.1.1 |
| Broker address | tcp://127.0.0.1:1883 |
| Testing framework | JUnit, Mockito, Spring Boot Test |
| Build tool | Maven Wrapper |
| Infrastructure | Docker |

### Functional test scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| DSP-01 | Create a valid dispense command | Command persisted successfully |
| DSP-02 | Create a command for an invalid order | Request rejected |
| DSP-03 | Create duplicate commands for one order | Duplicate command prevented |
| DSP-04 | Create conflicting commands for one slot | Conflicting command prevented |
| DSP-05 | Request an invalid dispensing volume | Request rejected |
| DSP-06 | Request dispensing with insufficient stock | Request rejected |
| DSP-07 | Request dispensing on an unavailable machine | Request rejected |
| DSP-08 | Dispatch before order enters DISPENSING | Command not published |
| DSP-09 | Dispatch an eligible pending command | Command claimed and marked SENT |
| DSP-10 | Claim an already sent command | Claim rejected |
| DSP-11 | Process device acknowledgement | Command acknowledgement recorded |
| DSP-12 | Process successful device result | Successful execution recorded |
| DSP-13 | Process failed device result | Failed execution recorded |
| DSP-14 | Process duplicate device result | No duplicate execution created |
| DSP-15 | Detect an unresolved sent command timeout | Command marked UNCERTAIN |
| DSP-16 | Detect an expired pending command | Command cancelled |
| DSP-17 | Scan a recent pending command | Command remains unchanged |

### Security test scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| DSP-SEC-01 | Access without authentication | Access denied |
| DSP-SEC-02 | Access with an unauthorized role | Access denied |
| DSP-SEC-03 | Access with an authorized role | Access granted |
| DSP-SEC-04 | Access another tenant's command | Cross-tenant access prevented |

### Database and concurrency test scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| DSP-DB-01 | Persist valid dispense command | Database record created |
| DSP-DB-02 | Record dispense execution | Execution persisted |
| DSP-DB-03 | Repeat execution processing | Duplicate execution prevented |
| DSP-DB-04 | Trigger transaction failure | Changes rolled back |
| DSP-DB-05 | Concurrent command creation for one order | Only one command created |
| DSP-DB-06 | Concurrent command creation for one slot | Conflicting active commands prevented |
| DSP-DB-07 | Concurrent worker claim of one command | Only one worker claims the command |

### Real MQTT integration scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| DSP-MQTT-01 | Publish command and receive ACK and SUCCESS result | Successful execution recorded |
| DSP-MQTT-02 | Receive duplicate device result | Execution remains idempotent |
| DSP-MQTT-03 | Receive FAILED result | Failed execution recorded |

### Automated test classes

| Test class | Purpose |
|---|---|
| DispenseServiceTest | Verify command validation, lifecycle and result processing |
| DispenseDispatchWorkerTest | Verify dispatch eligibility and worker behavior |
| DispenseTimeoutJobTest | Verify timeout and pending expiration processing |
| DispenseControllerSecurityTest | Verify endpoint authorization |
| DispenseIntegrationTest | Verify MySQL persistence, transactions and concurrency |
| DispenseMqttIntegrationTest | Verify dispense processing through a real MQTT broker |

### Test execution

Run commands from the backend directory.

Targeted dispense tests:

```powershell
.\mvnw.cmd "-Dtest=DispenseServiceTest,DispenseDispatchWorkerTest,DispenseTimeoutJobTest,DispenseControllerSecurityTest,DispenseIntegrationTest" test
```

Real MQTT dispense integration:

```powershell
.\mvnw.cmd "-Dtest=DispenseMqttIntegrationTest" test
```

Final regression:

```powershell
.\mvnw.cmd clean test
```

### Test prerequisites

- MySQL test database is available.
- Test database schema matches the current backend entities.
- Mosquitto broker is running.
- Backend and simulated device MQTT credentials are configured.
- Required database and MQTT integration environment variables are available.
- Integration tests use the isolated scentstation_test database.
- Background dispense scheduling is disabled in the integration test profile.

Required environment variables include:

- RUN_INTEGRATION_TESTS=true
- MQTT_INTEGRATION_TEST=true
- TEST_DB_PASSWORD
- TEST_JWT_SECRET
- MQTT_BROKER_URL
- MQTT_PASSWORD
- MQTT_DEVICE_PASSWORD

MQTT_ENABLED=false remains the baseline configuration for ordinary regression contexts. Dedicated real MQTT tests must explicitly enable or establish the required MQTT connections.

### Acceptance criteria

- All targeted dispense tests pass.
- Database integration tests execute without being skipped.
- Concurrent command creation does not violate business constraints.
- Concurrent worker claims do not dispatch the same command twice.
- Duplicate device results do not create duplicate executions.
- Real MQTT dispense integration tests pass.
- Full backend regression completes with zero failures, errors and skipped tests.
- No database passwords or MQTT credentials are committed to Git.

### Scope limitations

TASK-023 verifies dispense control independently and through the existing MQTT communication module.

Complete payment, order, inventory and monitoring workflows require subsequent cross-module integration testing.

Physical dispensing hardware is excluded from the current test scope.

---

## TASK-024 — Payment Integration Test Plan

### Testing objectives

- Verify payment creation using server-side order information.
- Verify payment reference and gateway transaction ID uniqueness.
- Verify payment callback validation and idempotency.
- Verify Kiosk order token authentication.
- Verify management API authorization and tenant isolation.
- Verify payment persistence and transaction consistency.
- Verify mock callback availability in the demo profile.
- Ensure existing backend functionality remains unaffected.

### Testing environment

| Component | Configuration |
|---|---|
| Backend | Spring Boot |
| Database | MySQL — scentstation_test |
| Payment provider | MOCK |
| Authentication | JWT |
| Kiosk authorization | HMAC-SHA256 order token |
| Token lifetime | 24 hours |
| Testing framework | JUnit, Mockito, Spring Boot Test |
| API testing | MockMvc, Postman |
| Build tool | Maven Wrapper |
| Integration branch | feature/sprint5-backend-integration |

### Functional test scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| PAY-01 | Create payment for a valid pending order | Payment created successfully |
| PAY-02 | Create payment again while a pending payment exists | Existing pending payment returned |
| PAY-03 | Create payment for a nonexistent order | Request rejected |
| PAY-04 | Create payment for an expired order | Request rejected |
| PAY-05 | Create payment for an ineligible order status | Request rejected |
| PAY-06 | Create payment using order information | Amount and currency obtained from backend |
| PAY-07 | Process valid SUCCESS callback | Payment updated to SUCCESS |
| PAY-08 | Process valid FAILED callback | Payment updated to FAILED |
| PAY-09 | Process duplicate callback | No duplicate state transition or event |
| PAY-10 | Process callback with incorrect amount | Request rejected |
| PAY-11 | Process callback with incorrect currency | Request rejected |
| PAY-12 | Process callback with incorrect order ID | Request rejected |
| PAY-13 | Process callback with unsupported status | Request rejected |
| PAY-14 | Process SUCCESS without gateway transaction ID | Request rejected |
| PAY-15 | Reuse another payment's gateway transaction ID | Conflicting transaction rejected |
| PAY-16 | Attempt to overwrite a terminal payment | Terminal payment remains unchanged |
| PAY-17 | Publish payment notification | PaymentNotice published for the valid state transition |
| PAY-18 | Retrieve payment list | Payment information returned |
| PAY-19 | Filter payments by order ID | Matching payments returned |
| PAY-20 | Filter payments by status | Matching payments returned |
| PAY-21 | Retrieve payment details | Correct payment returned |
| PAY-22 | Retrieve nonexistent payment | HTTP 404 |

### Security test scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| PAY-SEC-01 | Kiosk request with valid order token | Access granted |
| PAY-SEC-02 | Kiosk request without order token | HTTP 404 |
| PAY-SEC-03 | Kiosk request with tampered order token | HTTP 404 |
| PAY-SEC-04 | Kiosk request with expired order token | HTTP 404 |
| PAY-SEC-05 | Use token issued for another order | HTTP 404 |
| PAY-SEC-06 | Platform Super Admin reads payments | Access granted |
| PAY-SEC-07 | Brand Admin reads own tenant payments | Access granted |
| PAY-SEC-08 | Operations Manager reads own tenant payments | Access granted |
| PAY-SEC-09 | Technician reads payments | HTTP 403 |
| PAY-SEC-10 | Inventory Staff reads payments | HTTP 403 |
| PAY-SEC-11 | Management request without JWT | HTTP 401 |
| PAY-SEC-12 | Read payment belonging to another tenant | HTTP 404 |
| PAY-SEC-13 | Platform Super Admin processes mock callback | Access granted |
| PAY-SEC-14 | Brand Admin processes own tenant callback | Access granted |
| PAY-SEC-15 | Brand Admin processes another tenant callback | Access denied |
| PAY-SEC-16 | Unauthorized employee processes mock callback | HTTP 403 |
| PAY-SEC-17 | Mock callback outside demo profile | Callback controller unavailable |
| PAY-SEC-18 | Kiosk token secret is missing or insufficient | Token verification fails closed |

### Database integration scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| PAY-DB-01 | Persist payment using MySQL | Payment record created |
| PAY-DB-02 | Retrieve persisted payment | Stored information returned |
| PAY-DB-03 | Update payment through callback | Valid state transition persisted |
| PAY-DB-04 | Process duplicate callback | No duplicate payment update |
| PAY-DB-05 | Retrieve payment with tenant validation | Tenant isolation maintained |
| PAY-DB-06 | Trigger invalid payment transaction | Invalid changes not persisted |
| PAY-DB-07 | Concurrent payment creation | Duplicate pending payments prevented |
| PAY-DB-08 | Concurrent callback processing | No duplicate terminal transition |

### API endpoints under test

```http
POST /api/v1/kiosk/orders/{orderId}/payments
GET  /api/v1/kiosk/orders/{orderId}/payments
GET  /api/v1/payments
GET  /api/v1/payments/{id}
POST /api/v1/payments/mock/callback
```

Kiosk payment creation does not require a request body.

Kiosk payment listing supports an optional status filter. Management payment listing supports optional orderId and status filters.

### Test prerequisites

- MySQL integration database is available.
- Database schema matches the current backend entities.
- Integration tests use the isolated scentstation_test database.
- Required database, JWT and MQTT integration environment variables are configured.
- Kiosk token secret contains at least 32 UTF-8 bytes.
- Mock callback testing uses the demo profile.
- No real payment gateway or financial transaction is involved.
- No destructive testing is performed on the shared cloud database.

### Test execution

Run commands from the backend directory.

Payment database integration:

```powershell
.\mvnw.cmd "-Dtest=PaymentIntegrationTest" test
```

Final backend regression:

```powershell
.\mvnw.cmd clean test
```

### Acceptance criteria

- Payment creation and callback validation behave correctly.
- Duplicate callback processing does not create duplicate business effects.
- Payment information is restricted according to RBAC and tenant isolation.
- Invalid Kiosk order tokens are rejected.
- Payment integration tests execute successfully without being skipped.
- Full backend regression completes with zero failures, errors and skipped tests.
- Payment API and implementation documentation are synchronized.
- Secrets, tokens and database credentials are excluded from Git.

### Scope limitations

The current MOCK provider validates callback data and supported statuses. It does not perform real payment gateway signature verification.

The paidAt and signature fields in the callback request are not used to authenticate the mock callback. Successful payment timestamps are generated by the backend in UTC.

Cryptographic gateway signature verification is required before integrating a real payment provider.

Payment-to-Order orchestration, late payment reconciliation, automatic dispense command creation and inventory deduction require subsequent cross-module integration testing.

The scenarios in this section represent planned verification. Actual execution results and remaining unverified scenarios are recorded in test-report.md.