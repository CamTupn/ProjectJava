# Đặc tả hệ thống

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Thành phần và giao diện
| Thành phần | Công nghệ | Vai trò |
|---|---|---|
| Backend | Java 21, Spring Boot 4.1.2, Maven | REST, JPA, security, MQTT, nghiệp vụ |
| Frontend | React, TypeScript, Vite, Tailwind | Quản trị, staff, kiosk |
| Database | MySQL 8.x | 21 bảng nghiệp vụ |
| Broker | Eclipse Mosquitto 2 | Chuyển tiếp MQTT |
| Simulator | JavaFX, SQLite | Mô phỏng IoT, bằng chứng local |
| Test | JUnit, Mockito, Testcontainers MySQL 8.4 | Regression độc lập |

## 2. Môi trường
Local: MySQL `scentstation` cổng 3306; API 8080; Vite 5173; MQTT 1883 loopback. Cloud: profile `cloud` kết nối MySQL từ env; script hiện chạy `cloud,demo` trên máy local. Integration: DB tạm `scentstation_test` trong Docker với port động, không cần database test thường trực. SQLite là dữ liệu thiết bị, không thay thế MySQL.

## 3. Quy ước trạng thái
- Kết nối máy ONLINE/OFFLINE độc lập với trạng thái vận hành ACTIVE/MAINTENANCE.
- Khe AVAILABLE, LOW_STOCK, EMPTY, DISABLED, ERROR; khóa refill dùng DISABLED kèm audit, không thêm REFILLING.
- Đơn DISPENSED là hoàn thành; REVIEW là cần đối soát; REFUNDED là trạng thái tài chính đã ghi nhận; EXPIRED là hết phiên.
- Command UNCERTAIN không đồng nghĩa FAILED. Refund có thể giữ command UNCERTAIN.
- Cảnh báo OPEN/ACKNOWLEDGED/RESOLVED/DISMISSED; phiếu bảo trì dùng các trạng thái trong schema.

## 4. Ràng buộc tích hợp
Heartbeat simulator 10 giây, telemetry 60 giây, QoS 1; backend kiểm tra timestamp, identity và topic. Giá trị cấu hình thay đổi theo profile. Kiosk dùng token gắn order ngoài JWT quản trị. Work inbox là hàng đợi truy vấn theo trạng thái, không phải push notification hay lịch sử đã đọc.


## 5. Cấu hình theo profile

| File | Key | Biến môi trường |
|---|---|---|
| `application-cloud.properties` | `spring.datasource.url` | `CLOUD_DB_URL` |
| `application-cloud.properties` | `spring.datasource.username` | `CLOUD_DB_USERNAME` |
| `application-cloud.properties` | `spring.datasource.password` | `CLOUD_DB_PASSWORD` |
| `application-cloud.properties` | `spring.datasource.driver-class-name` |  |
| `application-cloud.properties` | `spring.jpa.hibernate.ddl-auto` |  |
| `application-cloud.properties` | `spring.jpa.show-sql` |  |
| `application-cloud.properties` | `spring.jpa.open-in-view` |  |
| `application-cloud.properties` | `spring.sql.init.mode` |  |
| `application-cloud.properties` | `spring.datasource.hikari.maximum-pool-size` |  |
| `application-cloud.properties` | `spring.datasource.hikari.minimum-idle` |  |
| `application-cloud.properties` | `spring.datasource.hikari.connection-timeout` |  |
| `application-cloud.properties` | `spring.datasource.hikari.idle-timeout` |  |
| `application-cloud.properties` | `app.jwt.secret` | `CLOUD_JWT_SECRET` |
| `application-cloud.properties` | `scentstation.mqtt.enabled` | `CLOUD_MQTT_ENABLED` |
| `application-cloud.properties` | `dispense.scheduler.enabled` | `CLOUD_DISPENSE_SCHEDULER_ENABLED` |
| `application-cloud.properties` | `monitoring.scheduler.enabled` | `MONITORING_SCHEDULER_ENABLED` |
| `application-cloud.properties` | `scentstation.mqtt.split-event-connection` | `CLOUD_MQTT_SPLIT_EVENT_CONNECTION` |
| `application-cloud.properties` | `dispense.timeout-ms` | `CLOUD_DISPENSE_TIMEOUT_MS` |
| `application.properties` | `spring.application.name` |  |
| `application.properties` | `server.port` |  |
| `application.properties` | `server.servlet.context-path` |  |
| `application.properties` | `app.api.base-path` |  |
| `application.properties` | `spring.datasource.url` |  |
| `application.properties` | `spring.datasource.username` | `DB_USERNAME` |
| `application.properties` | `spring.datasource.password` | `DB_PASSWORD` |
| `application.properties` | `spring.jpa.hibernate.ddl-auto` |  |
| `application.properties` | `spring.jpa.show-sql` |  |
| `application.properties` | `spring.jpa.properties.hibernate.format_sql` |  |
| `application.properties` | `spring.jpa.open-in-view` |  |
| `application.properties` | `app.jwt.secret` | `JWT_SECRET` |
| `application.properties` | `app.jwt.expiration` |  |
| `application.properties` | `scentstation.mqtt.enabled` | `MQTT_ENABLED` |
| `application.properties` | `scentstation.mqtt.broker-url` | `MQTT_BROKER_URL` |
| `application.properties` | `scentstation.mqtt.client-id` | `MQTT_CLIENT_ID` |
| `application.properties` | `scentstation.mqtt.username` | `MQTT_USERNAME` |
| `application.properties` | `scentstation.mqtt.password` | `MQTT_PASSWORD` |
| `application.properties` | `scentstation.mqtt.connection-timeout-seconds` | `MQTT_CONNECTION_TIMEOUT` |
| `application.properties` | `scentstation.mqtt.keep-alive-seconds` | `MQTT_KEEP_ALIVE` |
| `application.properties` | `logging.level.com.scentstation.mqtt` | `MQTT_LOG_LEVEL` |
| `application.properties` | `dispense.scheduler.enabled` | `DISPENSE_SCHEDULER_ENABLED` |
| `application.properties` | `app.kiosk.token-secret` | `KIOSK_TOKEN_SECRET` |
| `application.properties` | `spring.jpa.properties.hibernate.jdbc.time_zone` |  |
| `application.properties` | `spring.jackson.time-zone` |  |
| `application.properties` | `monitoring.scheduler.enabled` | `MONITORING_SCHEDULER_ENABLED` |
| `application.properties` | `monitoring.heartbeat.offline-threshold-seconds` | `MONITORING_HEARTBEAT_OFFLINE_THRESHOLD_SECONDS` |
| `application.properties` | `monitoring.heartbeat.check-interval-ms` | `MONITORING_HEARTBEAT_CHECK_INTERVAL_MS` |
| `application.properties` | `monitoring.stock.check-interval-ms` | `MONITORING_STOCK_CHECK_INTERVAL_MS` |
| `application.properties` | `monitoring.inventory-mismatch-tolerance-ml` | `MONITORING_INVENTORY_MISMATCH_TOLERANCE_ML` |

## 6. Enum chính thức

### AlertStatus
```java
public enum AlertStatus {
    OPEN,
    ACKNOWLEDGED,
    RESOLVED,
    DISMISSED
}
```

### AlertType
```java
public enum AlertType {
    LOW_STOCK,
    EMPTY_SLOT,
    MACHINE_OFFLINE,
    DEVICE_ERROR,
    INVENTORY_MISMATCH
}
```

### AuditAction
```java
public enum AuditAction {
    CREATE_USER,
    CHANGE_USER_STATUS,
    REFILL_SLOT,
    UPDATE_USER,
    RESET_USER_PASSWORD,
    CHANGE_PASSWORD,
    CREATE_TENANT,
    UPDATE_TENANT,
    CREATE_LOCATION,
    UPDATE_LOCATION,
    DEACTIVATE_LOCATION,
    CREATE_PRODUCT,
    UPDATE_PRODUCT,
    DEACTIVATE_PRODUCT,
    CREATE_MACHINE,
    UPDATE_MACHINE,
    DEACTIVATE_MACHINE,
    CHANGE_MACHINE_STATUS,
    CHANGE_MACHINE_CONNECTION_STATUS,
    CREATE_MACHINE_SLOT,
    UPDATE_MACHINE_SLOT,
    CHANGE_SLOT_STATUS,
    CREATE_MAINTENANCE_TICKET,
    ASSIGN_MAINTENANCE_TICKET,
    START_MAINTENANCE,
    ADD_MAINTENANCE_LOG,
    RESOLVE_MAINTENANCE,
    CLOSE_MAINTENANCE_TICKET,
    CANCEL_MAINTENANCE_TICKET,
    ACKNOWLEDGE_ALERT,
    RESOLVE_ALERT,
    DISMISS_ALERT,
    RECONCILE_DISPENSE,
    RECOVER_UNCERTAIN_SLOT,
    RECONCILE_ORDER,
    SUBMIT_TECHNICAL_VERIFICATION,
    APPROVE_TECHNICAL_VERIFICATION,
    REJECT_TECHNICAL_VERIFICATION;

    public static final String ENTITY_TECHNICAL_VERIFICATION = "TECHNICAL_VERIFICATION";
    public static final String ENTITY_ORDER = "ORDER";
    public static final String ENTITY_DISPENSE_COMMAND = "DISPENSE_COMMAND";
    public static final String ENTITY_MAINTENANCE_TICKET = "MAINTENANCE_TICKET";
    public static final String ENTITY_ALERT = "ALERT";
    public static final String ENTITY_MACHINE = "MACHINE";
    public static final String ENTITY_TENANT = "TENANT";
    public static final String ENTITY_LOCATION = "LOCATION";
    public static final String ENTITY_PRODUCT = "PRODUCT";
    public static final String ENTITY_USER = "USER";
    public static final String ENTITY_MACHINE_SLOT = "MACHINE_SLOT";
}

```

### DispenseCommandStatus
```java
public enum DispenseCommandStatus {
    PENDING, SENT, ACKNOWLEDGED, SUCCESS, FAILED, UNCERTAIN, CANCELLED
}

```

### DispenseCommandType
```java
public enum DispenseCommandType {
    CUSTOMER_ORDER, DIAGNOSTIC
}

```

### DispenseExecutionStatus
```java
public enum DispenseExecutionStatus {
    SUCCESS, FAILED, UNCERTAIN
}

```

### MachineSlotStatus
```java
public enum MachineSlotStatus {
    AVAILABLE,
    LOW_STOCK,
    EMPTY,
    DISABLED,
    ERROR
}

```

### MaintenancePriority
```java
public enum MaintenancePriority { LOW, MEDIUM, HIGH, CRITICAL }

```

### MaintenanceTicketStatus
```java
public enum MaintenanceTicketStatus { OPEN, IN_PROGRESS, ON_HOLD, RESOLVED, CLOSED, CANCELLED }

```

### PaymentStatus
```java
public enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    CANCELLED,
    EXPIRED,
    REFUNDED
}

```

### ReconciliationEvidenceType
```java
public enum ReconciliationEvidenceType {
    DEVICE_EVENT, DISPENSE_EXECUTION, MAINTENANCE_LOG, INVENTORY_TRANSACTION, PAYMENT, TECHNICAL_VERIFICATION
}

```

### ReconciliationReason
```java
public enum ReconciliationReason {
    DEVICE_RESULT_VERIFIED, INVENTORY_DISCREPANCY, PAYMENT_MISMATCH, LATE_PAYMENT, DISPENSE_FAILURE_VERIFIED, TECHNICAL_VERIFICATION_APPROVED, MOCK_PAYMENT_REVIEW_CLOSED, MOCK_REFUND_VERIFIED_FAILURE, MOCK_REFUND_UNKNOWN_OUTCOME
}

```
