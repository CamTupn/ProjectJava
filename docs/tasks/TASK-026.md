# TASK-026 — Inventory & Refill Management

Status: implementation integration candidate; verification pending.

Inventory deductions use persisted successful dispense execution IDs. The slot lock serializes deductions; the ledger lookup prevents duplicate deductions. Refill is blocked while the slot has unreconciled commands. Negative stock and capacity overflow are rejected. ERROR and DISABLED slot states are preserved during stock changes.

Management roles: all five roles may read inventory; PLATFORM_SUPER_ADMIN, BRAND_ADMIN, OPERATIONS_MANAGER and INVENTORY_STAFF may create refills within tenant scope. No real hardware verification is claimed.

Run the targeted suites and full regression against scentstation_test, not the shared cloud database. End-to-end payment, dispensing and inventory reconciliation must be verified before closing the task.
