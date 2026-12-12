package com.scentstation.controller;

import com.scentstation.common.response.ApiResponse;
import com.scentstation.common.security.CurrentUserService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.ArrayList;

/** Read-only work queue; derives actionable items from committed domain state. */
@RestController
@RequestMapping("/api/v1/work-inbox")
public class WorkInboxController {
    private final JdbcTemplate jdbc;
    private final CurrentUserService users;
    public WorkInboxController(JdbcTemplate jdbc, CurrentUserService users) {
        this.jdbc = jdbc; this.users = users;
    }
    public record Item(String kind, long referenceId, String subject, String machineCode) {}
    @GetMapping
    @PreAuthorize("hasAnyRole('BRAND_ADMIN','OPERATIONS_MANAGER','TECHNICIAN','INVENTORY_STAFF')")
    public ApiResponse<List<Item>> list() {
        var actor = users.getCurrentUser();
        if (actor.tenantId() == null || actor.userId() == null || actor.isPlatformSuperAdmin())
            throw new AccessDeniedException("Tenant staff required");
        Long tenant = actor.tenantId();
        List<Item> items = new ArrayList<>();
        if (actor.hasRole("BRAND_ADMIN") || actor.hasRole("OPERATIONS_MANAGER")) {
            boolean ops = actor.hasRole("OPERATIONS_MANAGER") && !actor.hasRole("BRAND_ADMIN");
            items.addAll(query("""
                SELECT CASE WHEN o.status = 'FAILED' THEN 'REFUND_REVIEW'
                    WHEN EXISTS (SELECT 1 FROM audit_logs a
                        JOIN dispense_commands c ON c.id = a.entity_id AND c.order_id = o.id
                          AND c.machine_id = o.machine_id AND c.status = 'UNCERTAIN'
                        WHERE a.tenant_id = o.tenant_id AND a.entity_type = 'DISPENSE_COMMAND'
                          AND a.action = 'SUBMIT_TECHNICAL_VERIFICATION'
                          AND NOT EXISTS (SELECT 1 FROM audit_logs d WHERE d.tenant_id = a.tenant_id
                            AND d.entity_type = 'TECHNICAL_VERIFICATION' AND d.entity_id = a.id
                            AND d.action IN ('APPROVE_TECHNICAL_VERIFICATION','REJECT_TECHNICAL_VERIFICATION')))
                    THEN 'VERIFICATION_READY'
                    WHEN EXISTS (SELECT 1 FROM dispense_commands c JOIN maintenance_tickets t
                        ON t.tenant_id = o.tenant_id AND t.machine_id = c.machine_id
                        AND t.title = CONCAT('[DISPENSE #', c.id, '] Verification')
                        AND t.status IN ('OPEN','IN_PROGRESS','ON_HOLD','RESOLVED')
                        WHERE c.order_id = o.id AND c.machine_id = o.machine_id AND c.status = 'UNCERTAIN')
                    THEN 'ORDER_TRACKING' ELSE 'ORDER_REVIEW' END AS kind,
                    o.id AS reference_id, o.product_name_snapshot AS subject, m.machine_code
                FROM orders o JOIN machines m ON m.id = o.machine_id AND m.tenant_id = o.tenant_id
                WHERE o.tenant_id = ? AND (o.status = 'REVIEW' OR
                  (o.status = 'FAILED' AND EXISTS (SELECT 1 FROM payments p WHERE p.order_id = o.id AND p.status = 'SUCCESS')))
                ORDER BY o.updated_at DESC, o.id DESC LIMIT 51
                """, tenant));
                    if (ops) {
                items.removeIf(i -> i.kind().equals("ORDER_TRACKING"));
            } else {
                items.replaceAll(i -> i.kind().equals("ORDER_TRACKING") ? i : new Item("WATCH_" + i.kind(), i.referenceId(), i.subject(), i.machineCode()));
            }
        }
        if (actor.hasRole("OPERATIONS_MANAGER")) {
            items.addAll(query("""
                SELECT CASE WHEN t.status = 'RESOLVED' THEN 'TICKET_CLOSE' ELSE 'TICKET_ASSIGN' END AS kind,
                    t.id AS reference_id, t.title AS subject, m.machine_code
                FROM maintenance_tickets t JOIN machines m ON m.id = t.machine_id AND m.tenant_id = t.tenant_id
                WHERE t.tenant_id = ? AND (t.status = 'RESOLVED' OR (t.status = 'OPEN' AND t.assigned_to_user_id IS NULL))
                ORDER BY t.updated_at DESC, t.id DESC LIMIT 51
                """, tenant));
        } else if (actor.hasRole("TECHNICIAN")) {
            items.addAll(query("""
                SELECT CASE WHEN t.status = 'OPEN' THEN 'TICKET_ASSIGNED' ELSE 'TICKET_WORK' END AS kind,
                    t.id AS reference_id, t.title AS subject, m.machine_code
                FROM maintenance_tickets t JOIN machines m ON m.id = t.machine_id AND m.tenant_id = t.tenant_id
                WHERE t.tenant_id = ? AND t.assigned_to_user_id = ? AND t.status IN ('OPEN','IN_PROGRESS')
                ORDER BY t.updated_at DESC, t.id DESC LIMIT 51
                """, tenant, actor.userId()));
        }
        if (actor.hasRole("BRAND_ADMIN") || actor.hasRole("OPERATIONS_MANAGER") || actor.hasRole("INVENTORY_STAFF")) {
            boolean inventoryOnly = !actor.hasRole("BRAND_ADMIN") && !actor.hasRole("OPERATIONS_MANAGER");
            String stock = inventoryOnly ? " AND a.alert_type IN ('LOW_STOCK','EMPTY_SLOT','INVENTORY_MISMATCH')" : "";
            items.addAll(query("""
                SELECT 'ALERT' AS kind, a.id AS reference_id, a.title AS subject,
                    COALESCE(m.machine_code, '') AS machine_code
                FROM alerts a LEFT JOIN machines m ON m.id = a.machine_id AND m.tenant_id = a.tenant_id
                WHERE a.tenant_id = ? AND a.status IN ('OPEN','ACKNOWLEDGED')
                """ + stock + " ORDER BY a.updated_at DESC, a.id DESC LIMIT 51", tenant));
        }
        return ApiResponse.success("Work inbox", items);
    }
    private List<Item> query(String sql, Object... args) {
        return jdbc.query(sql, (rs, row) -> new Item(rs.getString("kind"), rs.getLong("reference_id"),
                rs.getString("subject"), rs.getString("machine_code")), args);
    }
}
