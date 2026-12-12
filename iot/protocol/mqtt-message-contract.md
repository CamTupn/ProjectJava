# MQTT wire contract — Sprint 5 integration

MQTT 3.1.1, QoS 1, retain false. Numeric positive database IDs, UTC ISO-8601 timestamp (maximum skew 60 seconds). Device username equals machine ID; backend username scentstation-backend. Broker ACL and database identity checks are both required.

Topics: `scentstation/{machineId}/command`, `/status`, `/event`. All payloads contain `type`, `machineId`, `deviceIdentity`, `timestamp`.

| Topic suffix | type | Additional fields |
|---|---|---|
| command | DISPENSE_COMMAND | commandId, slotId, volumeMl |
| status | HEARTBEAT | none |
| status | TELEMETRY | slotId (optional), sensorType, sensorValue, unit |
| event | DISPENSE_ACK | commandId |
| event | DISPENSE_RESULT | commandId, status (SUCCESS/FAILED/UNCERTAIN), volumeDispensedMl, errorCode (optional) |
| event | DEVICE_FAULT | eventCode, severity, message |

MQTT is disabled by default. MqttPort throws on publish when disabled.

## Verification Status

Live MQTT transport verification was completed on 2026-11-30 using Eclipse Mosquitto 2.1.4 and Eclipse Paho 1.2.5.

Verified scenarios include authenticated bidirectional communication, device topic isolation, inbound message validation, typed Spring event publication, automatic reconnection, resubscription and Java gateway command publishing through a real broker.

See [architecture](../../docs/architecture-design.md) and [testing](../../docs/testing-document.md) for implementation context and test evidence.

Cross-module business processing, physical dispensing and inventory updates require separate integration verification.
