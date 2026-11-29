# TASK-022 — MQTT Device Communication

## 1. Task Overview

- Sprint: Sprint 5
- Module: IoT Communication
- Status: Implementation and verification completed; final documentation and Git review pending.
- Protocol: MQTT 3.1.1
- Broker: Eclipse Mosquitto
- Java MQTT Client: Eclipse Paho 1.2.5

The MQTT communication module provides bidirectional communication between the Spring Boot backend and registered IoT devices.

See the [MQTT wire contract](../../iot/protocol/mqtt-message-contract.md).

## 2. Implementation

| Component | Responsibility |
|---|---|
| MqttGateway | Publishes device commands |
| MqttSubscriber | Manages subscriptions and reconnection |
| MqttMessageRouter | Validates inbound messages and publishes typed Spring events |
| MqttProperties | Provides external MQTT configuration |
| MqttPort | Defines the MQTT publishing contract |
| DisabledMqttGateway | Rejects publishing when MQTT is disabled |

Supported message types:

- DISPENSE_COMMAND
- HEARTBEAT
- TELEMETRY
- DISPENSE_ACK
- DISPENSE_RESULT
- DEVICE_FAULT

## 3. MQTT Topics

| Topic | Publisher | Subscriber |
|---|---|---|
| scentstation/{machineId}/command | Backend | Device |
| scentstation/{machineId}/status | Device | Backend |
| scentstation/{machineId}/event | Device | Backend |

Messages use QoS 1 and retain false.

QoS 1 provides at-least-once delivery. Business consumers and device simulators must implement idempotency.

## 4. Security and Validation

- Anonymous MQTT connections are disabled.
- Backend and device accounts use separate credentials.
- Device usernames correspond to numeric machine IDs.
- Broker ACL restricts device access to its own topics.
- Backend validates device identity against the database.
- Topic machine ID must match the payload machine ID.
- Timestamp skew must not exceed 60 seconds.
- Invalid JSON, invalid fields and unsupported message types are rejected.
- Retained inbound messages are discarded.
- MQTT credentials and runtime persistence files must not be committed.
- Valid event routing is logged at DEBUG level.
- Invalid messages are logged with validation reasons.

## 5. Connection Recovery

Automatic MQTT reconnection is enabled.

The subscriber restores status and event subscriptions after reconnecting.

Connection recovery was verified by stopping and restarting the Mosquitto container without restarting the Spring Boot application.

Physical commands must not be automatically retried by business logic after an uncertain execution.

## 6. Mosquitto Setup — Local Development

1. Install and start Docker Desktop.

2. Copy the ACL template:

```powershell
Copy-Item infra/mosquitto/config/aclfile.example infra/mosquitto/config/aclfile
```

3. Generate the password file for a new broker:

```powershell
docker run --rm -it -v "${PWD}/infra/mosquitto/config:/mosquitto/config" eclipse-mosquitto:2 mosquitto_passwd -c /mosquitto/config/passwordfile scentstation-backend

docker run --rm -it -v "${PWD}/infra/mosquitto/config:/mosquitto/config" eclipse-mosquitto:2 mosquitto_passwd /mosquitto/config/passwordfile 1
```

Use the `-c` option only when creating a new password file.

4. Ensure that the password and ACL files are readable by the Mosquitto service account and have restricted permissions.

5. Start the broker:

```powershell
docker compose -f compose.mqtt.yml up -d
```

6. Verify broker status:

```powershell
docker ps --filter "name=scentstation-mosquitto"

docker logs scentstation-mosquitto
```

The broker port is bound to 127.0.0.1 only. Do not expose this development broker to the public Internet.

Replace example machine ID 1 with an actual registered machine ID when testing another device.

## 7. Backend Configuration

| Environment variable | Development value |
|---|---|
| MQTT_ENABLED | true |
| MQTT_BROKER_URL | tcp://127.0.0.1:1883 |
| MQTT_CLIENT_ID | scentstation-backend |
| MQTT_USERNAME | scentstation-backend |
| MQTT_PASSWORD | Local broker password |
| MQTT_CONNECTION_TIMEOUT | 10 |
| MQTT_LOG_LEVEL | DEBUG for testing, INFO by default |

MQTT is disabled by default.

When MQTT is disabled, DisabledMqttGateway explicitly rejects command publishing.

## 8. Testing and Verification

### 8.1 Automated Tests

| Test suite | Result |
|---|---|
| MQTT unit tests before logging changes | 16 passed |
| Backend regression before logging changes | 436 passed |
| DatabaseIntegrationTest | 4 passed |
| MqttGatewayIntegrationTest | 1 passed |
| Final backend regression | 437 passed, 0 failures, 0 errors, 0 skipped |

Final regression completed on 2026-11-30 at 03:31:15 (UTC+7).

Execution time: 58.679 seconds.

Build result: BUILD SUCCESS.

### 8.2 Live Broker Verification

Test date: 2026-11-30.

Broker: Eclipse Mosquitto 2.1.4.

| Test ID | Scenario | Result |
|---|---|---|
| MQTT-01 | Broker startup | PASS |
| MQTT-02 | Backend authentication | PASS |
| MQTT-03 | Device authentication | PASS |
| MQTT-04 | Reject invalid credentials | PASS |
| MQTT-05 | Reject anonymous connection | PASS |
| MQTT-06 | Reject cross-device publishing | PASS |
| MQTT-07 | Spring Boot connects to broker | PASS |
| MQTT-08 | HEARTBEAT event routing | PASS |
| MQTT-09 | TELEMETRY event routing | PASS |
| MQTT-10 | DISPENSE_ACK event routing | PASS |
| MQTT-11 | DISPENSE_RESULT event routing | PASS |
| MQTT-12 | DEVICE_FAULT event routing | PASS |
| MQTT-13 | Reject incorrect device identity | PASS |
| MQTT-14 | Reject mismatched machine ID | PASS |
| MQTT-15 | Reject invalid result volume | PASS |
| MQTT-16 | Reject unsupported message type | PASS |
| MQTT-17 | Detect broker disconnection | PASS |
| MQTT-18 | Automatic reconnection | PASS |
| MQTT-19 | Restore subscriptions | PASS |
| MQTT-20 | Receive heartbeat after reconnection | PASS |
| MQTT-21 | Java gateway publishes command through real broker | PASS |

### 8.3 Real Broker Integration Test

Test class:

`com.scentstation.integration.MqttGatewayIntegrationTest`

The test creates authenticated backend and device MQTT clients, invokes the actual MqttGateway implementation and verifies the received command payload.

Enable the test only when a local broker is available:

```powershell
$env:MQTT_INTEGRATION_TEST = "true"
$env:MQTT_BROKER_URL = "tcp://127.0.0.1:1883"
$env:MQTT_PASSWORD = Read-Host "MQTT backend password"
$env:MQTT_DEVICE_PASSWORD = Read-Host "MQTT device password"

.\mvnw.cmd "-Dtest=MqttGatewayIntegrationTest" test
```

Run from the backend directory.

Do not run this test against a broker connected to physical dispensing hardware.

The test is disabled by default to avoid requiring a running broker for ordinary Maven test execution.

### 8.4 Regression Issues and Resolution

| Issue | Resolution |
|---|---|
| MySQL authentication failure | Corrected test database credentials |
| MQTT authentication failure | Corrected backend broker credentials |
| ApplicationContext startup failure | Configured contextLoads test to use the integration profile |
| MQTT runtime persistence directory | Added Git ignore rule |

The application context smoke test now uses the
integration database and is enabled through
RUN_INTEGRATION_TESTS.

Final regression: 437/437 tests passed.

## 9. Integration Boundaries

TASK-022 is responsible for MQTT transport, message validation and typed event publication.

The following business responsibilities belong to subsequent tasks:

| Task | Responsibility |
|---|---|
| TASK-023 | Dispense command lifecycle and execution |
| TASK-024 | Payment processing |
| TASK-025 | Order and dispense workflow |
| TASK-026 | Inventory deduction and refill |
| TASK-027 | Heartbeat monitoring, telemetry and alerts |
| TASK-037 | IoT device simulator |

Successful MQTT event publication does not independently prove successful business processing or database updates.

## 10. Limitations

- Local development uses an authenticated MQTT broker without TLS.
- QoS 1 does not guarantee exactly-once execution.
- Live verification uses simulated MQTT clients, not physical hardware.
- Cross-module business integration requires separate verification.

## 11. Definition of Done

- [x] MQTT gateway implemented.
- [x] MQTT subscriber implemented.
- [x] Message router implemented.
- [x] MQTT wire contract documented.
- [x] Authentication and ACL verified.
- [x] Inbound message routing verified.
- [x] Invalid message rejection verified.
- [x] Reconnection and resubscription verified.
- [x] Real broker gateway integration test passed.
- [ ] Credential rotation and final security review.
- [x] Final backend regression passed.
- [ ] Changes committed and pushed.