# TASK-038 — Maintenance Management

Issue: https://github.com/CamTupn/ProjectJava/issues/73. Implementation against the user-supplied ProjectJava-main(4).zip, not a fresh Git checkout. No schema migration: existing `maintenance_tickets` and `maintenance_logs` are mapped as-is. No changes to shared modules, frontend, inventory, alert state, dispense, or machine state.

## Deliverables

- [API contract and Vietnamese run/demo guide](TASK-038/HUONG-DAN.md)
- [Postman Collection v2.1](TASK-038/TASK-038.postman_collection.json)
- [Read-only SQL verification](TASK-038/verify.sql)
- [Test and handover notes](TASK-038/TEST-REPORT.md)

## Contract for TASK-039A

Ticket table: `tenant_id`, `machine_id`, `assigned_to_user_id`, `priority`, `status`, `opened_at`, `started_at`, `resolved_at`; all date/time values UTC. Valid statuses: OPEN, IN_PROGRESS, ON_HOLD, RESOLVED, CLOSED, CANCELLED. OPEN includes both assigned and unassigned (`assigned_to_user_id IS NULL` distinguishes them). RESOLVED means technician finished; CLOSED means manager confirmed; CANCELLED is terminal. ON_HOLD is valid historical data only, no new workflow actions. Priority: LOW, MEDIUM, HIGH, CRITICAL. For completion metrics, count RESOLVED and CLOSED as technical completion; count only CLOSED as managerial closure. Exclude CANCELLED from successful completion. Confirm reporting definitions with lead before final integration. No schema change. Send this contract to TASK-039A owner before merge.

## Permission decisions pending lead approval

Operations Manager manages within tenant; Technician works only on own assigned ticket; Brand Admin reads tenant only. No default global Super Admin access or Brand Admin write permission. Multi-role principals combine allowed tenant read permissions; technician write still requires assignee match. No reopening, arbitrary status updates or physical deletion. Duplicate identical assignment rejected 409; reassignment before start to another active technician allowed. API envelope follows existing ApiResponse, page returned inside data; work log creation returns 201. Text limits of 4,000 chars for TEXT inputs bound serialized log size. All changes require integration lead review; no claim of approved contract.
