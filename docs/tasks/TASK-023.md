# TASK-023 — Kiosk Dispense Control

## 1. Overview

Implement the backend dispense control module responsible for creating, dispatching, tracking and recording fragrance dispensing commands.

The module integrates with TASK-022 MQTT Communication and provides the foundation for subsequent payment, order and inventory workflows.

## 2. Implementation Scope

### Dispense Command Management

- Persist dispense commands before MQTT publication.
- Generate a unique command token for each dispense command.
- Enforce a maximum of one command per customer order.
- Validate order, machine, slot, product and tenant relationships.
- Validate machine connectivity and operational status.
- Validate product availability and requested dispensing volume.
- Prevent conflicting active commands for the same slot.

### Command Dispatch

- Dispatch pending commands only when the associated order is in DISPENSING status.
- Revalidate business conditions before dispatch.
- Claim commands transactionally before MQTT publication.
- Persist SENT status and sent timestamp before publishing.
- Prevent multiple workers from claiming the same command.
- Avoid automatic retransmission of previously sent physical dispensing commands.

### MQTT Integration

- Integrate DispenseMqttPublisher with the existing MqttPort contract.
- Convert persisted dispense commands into DeviceCommand messages.
- Publish commands through the TASK-022 MQTT gateway.
- Process DeviceAck and DeviceResult events through DispenseEventHandler.
- Validate incoming result information before recording execution outcomes.

### Command Lifecycle

Supported command statuses:

- PENDING
- SENT
- ACKNOWLEDGED
- SUCCESS
- FAILED
- UNCERTAIN
- CANCELLED

The module supports acknowledgement processing, execution recording, timeout detection and pending command expiration.

### Idempotency and Concurrency

- Prevent duplicate commands for the same order.
- Prevent conflicting commands for the same slot.
- Prevent duplicate execution records.
- Handle repeated device acknowledgements and results.
- Use transactional pessimistic locking for critical operations.
- Acquire dispatch locks in machine, slot, order and command sequence.
- Use a scalar dispatch candidate projection to avoid loading stale managed command entities before acquiring locks.
- Recheck command status after acquiring locks.
- Verify transaction rollback behavior.

### Timeout Handling

- Detect timed-out SENT and ACKNOWLEDGED commands.
- Transition unresolved commands to UNCERTAIN.
- Cancel expired PENDING commands.
- Avoid treating an unknown physical outcome as a confirmed failure.
- Do not automatically resend timed-out commands.

### Security

- Protect dispense management endpoints with authentication and role-based authorization.
- Support authorized access by PLATFORM_SUPER_ADMIN, BRAND_ADMIN, OPERATIONS_MANAGER and TECHNICIAN.
- Enforce tenant isolation.
- Do not expose a public endpoint for directly creating arbitrary dispense commands.

## 3. API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/v1/dispense-commands | List dispense commands |
| GET | /api/v1/dispense-commands/{id} | Retrieve command details |
| GET | /api/v1/dispense-commands/{id}/execution | Retrieve execution information |

## 4. Integration Components

- DispenseService
- DispenseDispatchWorker
- DispenseTimeoutJob
- DispenseEventHandler
- DispenseMqttPublisher
- DispenseCommandRepository
- DispenseExecutionRepository
- DispenseController
- DispensePort
- DispensePublisher
- DispenseNotice

## 5. Scheduling Configuration

| Property | Default value |
|---|---|
| dispense.dispatch-interval-ms | 1000 |
| dispense.timeout-scan-interval-ms | 5000 |
| dispense.pending-scan-interval-ms | 5000 |

Pending commands older than five minutes are eligible for expiration processing.

Background dispense scheduling is disabled in the integration test profile to allow deterministic execution of test scenarios.

## 6. Testing

### Automated Test Classes

- DispenseServiceTest
- DispenseDispatchWorkerTest
- DispenseTimeoutJobTest
- DispenseControllerSecurityTest
- DispenseIntegrationTest
- DispenseMqttIntegrationTest

### Verified Scenarios

- Valid dispense command creation.
- Invalid order and dispensing request rejection.
- Duplicate command prevention.
- Duplicate result handling.
- Command dispatch eligibility.
- Timeout and pending expiration handling.
- Role-based access control.
- Database transaction rollback.
- Concurrent command creation for the same order.
- Concurrent command creation for the same slot.
- Concurrent worker claim protection.
- Real MQTT command publication and device response processing.

## 7. Final Verification Results

| Verification | Result |
|---|---|
| Targeted dispense test suite | PASS — 66/66 |
| Real MQTT dispense integration | PASS — 3/3 |
| Final backend regression | PASS — 506/506 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

Final regression completed on December 1, 2026, at 01:40:52 UTC+7.

Total execution time: 49.064 seconds.

## 8. Scope Limitations

- Payment processing belongs to TASK-024.
- Complete order lifecycle orchestration belongs to TASK-025.
- Inventory deduction and refill management belong to TASK-026.
- Monitoring and alert processing belong to TASK-027.
- Full IoT simulator integration belongs to TASK-037.
- Physical dispensing hardware has not been tested.
- Real MQTT tests use authenticated Paho clients to simulate device responses.
- End-to-end payment, order, dispense and inventory consistency requires subsequent cross-module verification.
- MQTT QoS 1 does not guarantee exactly-once physical execution.

## 9. Definition of Done

- [x] Dispense command management implemented.
- [x] Command dispatch and timeout handling implemented.
- [x] MQTT publisher and event handler integrated.
- [x] Idempotency and concurrency protection verified.
- [x] Security tests passed.
- [x] MySQL integration tests passed.
- [x] Real MQTT integration tests passed.
- [x] Final backend regression passed.
- [x] Implementation documentation updated.

## 10. Conclusion

TASK-023 has passed its module-level implementation and verification requirements.

The dispense control module is ready for integration with the payment, order and inventory modules on the Sprint 5 backend integration branch.

See the [Test Plan](../test-reports/test-plan.md), [Test Report](../test-reports/test-report.md) and [MQTT Message Contract](../../iot/protocol/mqtt-message-contract.md) for additional information.