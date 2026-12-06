# TASK-038 — Test and handover report

## Verification status

| Check | Result |
|---|---|
| Compare source against supplied ZIP | 424 original files unchanged byte-for-byte; no original files removed |
| Java 21 syntax parsing (JavacTask.parse, no dependency resolution) | 19 new Java files parsed without syntax errors |
| Postman JSON syntax | Valid JSON |
| Maven Wrapper `bash mvnw -v` | Blocked: wget could not fetch Maven 3.10.0 distribution from repo.maven.apache.org; no installed Maven or dependency cache |
| Compile, unit/controller test, MySQL integration, MQTT regression | NOT RUN — not verified; no pass count claimed |
| Postman runtime and SQL against MySQL | NOT RUN — needs local backend/DB/accounts |

Java syntax parsing is not compilation/type checking. Database mapping, Spring context, JPQL, actual HTTP serialization, transaction behavior and test assertions require execution locally. Baseline pass counts in Issue #73 are group evidence, not results of this delivery. Do not mark issue complete or merge until build, new tests, regression, Postman and lead review succeed.

## Tests supplied

- `MaintenanceTicketServiceTest`: default priority and reporter, role denied, other assignee denied, repeated START, cancel reason and state, invalid resolve, close before resolve.
- `MaintenanceTicketControllerSecurityTest`: authentication 401, allowed/denied reader roles, unauthorized writes, invalid create/resolve, malformed JSON.
- `MaintenanceIntegrationTest`: live MySQL test-only fixtures, both create variants, alert/machine/tenant validation, assignee validation, reassign before start, end-to-end workflow, list scope, log actor/order, unchanged machine/alert, rollback, concurrent START. Uses RUN_INTEGRATION_TESTS=true; requires roles seeded. Cleanup restricted to inserted test tenants.
- Postman Main and Negative folders: login, create/assign/start/log/resolve/close/cancel, repeated START, detail/history, role/tenant/validation checks. SQL verification in verify.sql.

Additional acceptance evidence to collect: full regression and simulator tests, HTTP requests with actual JWTs, all filter/sort/page combinations, stock/dispense invariants, concurrent assignment/close and real DB schema validation. Do not run destructive tests on the cloud DB. Capture output and failures honestly.

## Changed files (additions only)

Under `backend/src/main/java/com/scentstation/`:
- `entity/MaintenanceTicket.java`, `entity/MaintenanceLog.java`, `entity/MaintenanceTicketStatus.java`, `entity/MaintenancePriority.java`
- `repository/MaintenanceTicketRepository.java`, `repository/MaintenanceLogRepository.java`
- `dto/request/CreateMaintenanceTicketRequest.java`, `AssignMaintenanceRequest.java`, `MaintenanceLogRequest.java`, `ResolveMaintenanceRequest.java`, `CloseMaintenanceRequest.java`, `CancelMaintenanceRequest.java` (all in dto/request)
- `dto/response/MaintenanceTicketResponse.java`, `dto/response/MaintenanceLogResponse.java`
- `service/MaintenanceTicketService.java`, `controller/MaintenanceTicketController.java`

Under `backend/src/test/java/com/scentstation/`:
- `service/MaintenanceTicketServiceTest.java`, `controller/MaintenanceTicketControllerSecurityTest.java`, `integration/MaintenanceIntegrationTest.java`

Documentation:
- `docs/tasks/TASK-038.md`
- `docs/tasks/TASK-038/HUONG-DAN.md`, `TASK-038.postman_collection.json`, `verify.sql`, `TEST-REPORT.md`

No shared file modifications or new migration. API contract and role decisions are documented separately, pending lead confirmation. ZIP is based on supplied snapshot, not verified against current main. PR/push not performed; follow guide and copy additions into latest branch.
