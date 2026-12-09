package com.scentstation.repository;

import com.scentstation.dto.request.ReportGroupBy;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class DashboardReportRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<Object[]> fetchMachineStatusCounts(Long tenantId, Long machineId, Long locationId) {
        StringBuilder sql = new StringBuilder(
                "SELECT connection_status, operational_status, COUNT(*) "
                        + "FROM machines WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND location_id = :locationId ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("GROUP BY connection_status, operational_status");
        return executeList(sql.toString(), params);
    }

    public List<Object[]> fetchOrderStatusCounts(
            Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc) {
        StringBuilder sql = new StringBuilder(
                "SELECT status, COUNT(*) FROM orders "
                        + "WHERE created_at >= :startUtc AND created_at < :endUtc ");
        Map<String, Object> params = new HashMap<>();
        params.put("startUtc", startUtc);
        params.put("endUtc", endUtc);
        if (tenantId != null) {
            sql.append("AND tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND machine_id IN (SELECT id FROM machines WHERE location_id = :locationId) ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("GROUP BY status");
        return executeList(sql.toString(), params);
    }

    public List<Object[]> fetchOrderTimeSeries(
            Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc, ReportGroupBy groupBy) {
        String bucketExpr = bucketExpression("created_at", groupBy);
        StringBuilder sql = new StringBuilder("SELECT ")
                .append(bucketExpr)
                .append(" AS bucket, status, COUNT(*) FROM orders "
                        + "WHERE created_at >= :startUtc AND created_at < :endUtc ");
        Map<String, Object> params = new HashMap<>();
        params.put("startUtc", startUtc);
        params.put("endUtc", endUtc);
        if (tenantId != null) {
            sql.append("AND tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND machine_id IN (SELECT id FROM machines WHERE location_id = :locationId) ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("GROUP BY bucket, status ORDER BY bucket ASC");
        return executeList(sql.toString(), params);
    }

    public List<Object[]> fetchPaymentSummary(
            Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc) {
        StringBuilder sql = new StringBuilder(
                "SELECT p.currency, p.status, COUNT(*), COALESCE(SUM(p.amount), 0), UPPER(p.provider) "
                        + "FROM payments p JOIN orders o ON o.id = p.order_id "
                        + "WHERE p.status IN ('SUCCESS', 'REFUNDED') "
                        + "AND p.paid_at >= :startUtc AND p.paid_at < :endUtc ");
        Map<String, Object> params = new HashMap<>();
        params.put("startUtc", startUtc);
        params.put("endUtc", endUtc);
        if (tenantId != null) {
            sql.append("AND o.tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND o.machine_id IN (SELECT id FROM machines WHERE location_id = :locationId) ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND o.machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("GROUP BY p.currency, p.status, UPPER(p.provider)");
        return executeList(sql.toString(), params);
    }

    public List<Object[]> fetchRevenueTimeSeries(
            Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc, ReportGroupBy groupBy) {
        String bucketExpr = bucketExpression("p.paid_at", groupBy);
        StringBuilder sql = new StringBuilder("SELECT ")
                .append(bucketExpr)
                .append(" AS bucket, p.currency, COUNT(*), COALESCE(SUM(p.amount), 0) "
                        + "FROM payments p JOIN orders o ON o.id = p.order_id "
                        + "WHERE p.status = 'SUCCESS' AND UPPER(p.provider) = 'PAYOS' "
                        + "AND p.paid_at >= :startUtc AND p.paid_at < :endUtc ");
        Map<String, Object> params = new HashMap<>();
        params.put("startUtc", startUtc);
        params.put("endUtc", endUtc);
        if (tenantId != null) {
            sql.append("AND o.tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND o.machine_id IN (SELECT id FROM machines WHERE location_id = :locationId) ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND o.machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("GROUP BY bucket, p.currency ORDER BY bucket ASC, p.currency ASC");
        return executeList(sql.toString(), params);
    }

    public List<Object[]> fetchDispenseStatusCounts(
            Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc) {
        StringBuilder sql = new StringBuilder(
                "SELECT dc.status, COUNT(*), dc.command_type "
                        + "FROM dispense_commands dc JOIN machines m ON m.id = dc.machine_id "
                        + "WHERE dc.created_at >= :startUtc AND dc.created_at < :endUtc ");
        Map<String, Object> params = new HashMap<>();
        params.put("startUtc", startUtc);
        params.put("endUtc", endUtc);
        if (tenantId != null) {
            sql.append("AND m.tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND m.location_id = :locationId ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND dc.machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("GROUP BY dc.status, dc.command_type");
        return executeList(sql.toString(), params);
    }

    public List<Object[]> fetchDispenseTimeSeries(
            Long tenantId, Long machineId, Long locationId, LocalDateTime startUtc, LocalDateTime endUtc, ReportGroupBy groupBy) {
        String bucketExpr = bucketExpression("dc.created_at", groupBy);
        StringBuilder sql = new StringBuilder("SELECT ")
                .append(bucketExpr)
                .append(" AS bucket, dc.status, COUNT(*), dc.command_type "
                        + "FROM dispense_commands dc JOIN machines m ON m.id = dc.machine_id "
                        + "WHERE dc.created_at >= :startUtc AND dc.created_at < :endUtc ");
        Map<String, Object> params = new HashMap<>();
        params.put("startUtc", startUtc);
        params.put("endUtc", endUtc);
        if (tenantId != null) {
            sql.append("AND m.tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND m.location_id = :locationId ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND dc.machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("GROUP BY bucket, dc.status, dc.command_type ORDER BY bucket ASC");
        return executeList(sql.toString(), params);
    }

    public Object[] fetchInventorySummary(Long tenantId, Long machineId, Long locationId) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total_slots, "
                        + "COALESCE(SUM(CASE WHEN ms.product_id IS NOT NULL AND ms.status NOT IN ('DISABLED', 'ERROR') AND ms.current_volume_ml = 0 THEN 1 ELSE 0 END), 0) AS empty_slots, "
                        + "COALESCE(SUM(CASE WHEN ms.product_id IS NOT NULL AND ms.status NOT IN ('DISABLED', 'ERROR') AND ms.current_volume_ml > 0 AND ms.current_volume_ml <= ms.low_stock_threshold_ml THEN 1 ELSE 0 END), 0) AS low_stock_slots, "
                        + "COALESCE(SUM(CASE WHEN ms.product_id IS NOT NULL AND ms.status NOT IN ('DISABLED', 'ERROR') AND ms.current_volume_ml > ms.low_stock_threshold_ml THEN 1 ELSE 0 END), 0) AS healthy_slots, "
                        + "COALESCE(SUM(CASE WHEN ms.product_id IS NULL OR ms.status IN ('DISABLED', 'ERROR') THEN 1 ELSE 0 END), 0) AS unassigned_or_inactive_slots "
                        + "FROM machine_slots ms JOIN machines m ON m.id = ms.machine_id WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND m.tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND m.location_id = :locationId ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND m.id = :machineId ");
            params.put("machineId", machineId);
        }
        List<Object[]> rows = executeList(sql.toString(), params);
        return rows.isEmpty() ? new Object[]{0L, 0L, 0L, 0L, 0L} : rows.get(0);
    }

    public List<Object[]> fetchRefillNeededSlots(Long tenantId, Long machineId, Long locationId) {
        StringBuilder sql = new StringBuilder(
                "SELECT m.id, m.machine_code, ms.id, ms.slot_number, p.id, p.name, "
                        + "ms.current_volume_ml, ms.capacity_ml, ms.low_stock_threshold_ml, "
                        + "CASE WHEN ms.current_volume_ml = 0 THEN 'EMPTY' ELSE 'LOW_STOCK' END AS stock_state "
                        + "FROM machine_slots ms "
                        + "JOIN machines m ON m.id = ms.machine_id "
                        + "JOIN products p ON p.id = ms.product_id "
                        + "WHERE ms.status NOT IN ('DISABLED', 'ERROR') "
                        + "AND ms.current_volume_ml <= ms.low_stock_threshold_ml ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND m.tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND m.location_id = :locationId ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND m.id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("ORDER BY (ms.current_volume_ml = 0) DESC, ms.current_volume_ml ASC, m.id ASC, ms.slot_number ASC");
        return executeList(sql.toString(), params);
    }

    public List<Object[]> fetchAlertCounts(Long tenantId, Long machineId, Long locationId) {
        StringBuilder sql = new StringBuilder(
                "SELECT status, severity, alert_type, COUNT(*) FROM alerts WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND machine_id IN (SELECT id FROM machines WHERE location_id = :locationId) ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("GROUP BY status, severity, alert_type");
        return executeList(sql.toString(), params);
    }

    public List<Object[]> fetchMaintenanceCounts(Long tenantId, Long machineId, Long locationId, Long assigneeUserId) {
        StringBuilder sql = new StringBuilder(
                "SELECT status, CASE WHEN assigned_to_user_id IS NULL THEN 0 ELSE 1 END AS is_assigned, COUNT(*) "
                        + "FROM maintenance_tickets WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND machine_id IN (SELECT id FROM machines WHERE location_id = :locationId) ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        if (assigneeUserId != null) {
            sql.append("AND assigned_to_user_id = :assigneeUserId ");
            params.put("assigneeUserId", assigneeUserId);
        }
        sql.append("GROUP BY status, is_assigned");
        return executeList(sql.toString(), params);
    }

    public long countActiveMaintenanceAssignedToUser(Long tenantId, Long machineId, Long locationId, Long userId) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM maintenance_tickets "
                        + "WHERE assigned_to_user_id = :userId "
                        + "AND status IN ('OPEN', 'IN_PROGRESS', 'ON_HOLD') ");
        Map<String, Object> params = new HashMap<>();
        params.put("userId", userId);
        if (tenantId != null) {
            sql.append("AND tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND machine_id IN (SELECT id FROM machines WHERE location_id = :locationId) ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND machine_id = :machineId ");
            params.put("machineId", machineId);
        }
        return executeSingleLong(sql.toString(), params);
    }

    public long countMachines(Long tenantId, Long machineId, Long locationId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM machines WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND location_id = :locationId ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND id = :machineId ");
            params.put("machineId", machineId);
        }
        return executeSingleLong(sql.toString(), params);
    }

    public List<Object[]> fetchMachinePage(Long tenantId, Long machineId, Long locationId, int page, int size, String sortCol, String sortDir) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, machine_code, tenant_id, connection_status, operational_status "
                        + "FROM machines WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND tenant_id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        if (locationId != null) {
            sql.append("AND location_id = :locationId ");
            params.put("locationId", locationId);
        }
        if (machineId != null) {
            sql.append("AND id = :machineId ");
            params.put("machineId", machineId);
        }
        sql.append("ORDER BY ").append(sortCol).append(" ").append(sortDir).append(", id ASC ");
        Query query = entityManager.createNativeQuery(sql.toString());
        params.forEach(query::setParameter);
        query.setFirstResult(page * size);
        query.setMaxResults(size);
        @SuppressWarnings("unchecked")
        List<Object[]> results = query.getResultList();
        return results;
    }

    public List<Object[]> fetchOrderCountsByMachine(List<Long> machineIds, LocalDateTime startUtc, LocalDateTime endUtc) {
        if (machineIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT machine_id, COUNT(*) FROM orders "
                + "WHERE machine_id IN (:machineIds) "
                + "AND created_at >= :startUtc AND created_at < :endUtc "
                + "GROUP BY machine_id";
        return executeList(sql, Map.of("machineIds", machineIds, "startUtc", startUtc, "endUtc", endUtc));
    }

    public List<Object[]> fetchPaymentTotalsByMachine(List<Long> machineIds, LocalDateTime startUtc, LocalDateTime endUtc) {
        if (machineIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT o.machine_id, p.currency, COUNT(*), COALESCE(SUM(p.amount), 0) "
                + "FROM payments p JOIN orders o ON o.id = p.order_id "
                + "WHERE o.machine_id IN (:machineIds) "
                + "AND p.status = 'SUCCESS' AND UPPER(p.provider) = 'PAYOS' "
                + "AND p.paid_at >= :startUtc AND p.paid_at < :endUtc "
                + "GROUP BY o.machine_id, p.currency";
        return executeList(sql, Map.of("machineIds", machineIds, "startUtc", startUtc, "endUtc", endUtc));
    }

    public List<Object[]> fetchDispenseCountsByMachine(List<Long> machineIds, LocalDateTime startUtc, LocalDateTime endUtc) {
        if (machineIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT machine_id, status, COUNT(*), command_type FROM dispense_commands "
                + "WHERE machine_id IN (:machineIds) "
                + "AND created_at >= :startUtc AND created_at < :endUtc "
                + "GROUP BY machine_id, status, command_type";
        return executeList(sql, Map.of("machineIds", machineIds, "startUtc", startUtc, "endUtc", endUtc));
    }

    public List<Object[]> fetchPeriodAlertCountsByMachine(List<Long> machineIds, LocalDateTime startUtc, LocalDateTime endUtc) {
        if (machineIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT machine_id, COUNT(*) FROM alerts "
                + "WHERE machine_id IN (:machineIds) "
                + "AND triggered_at >= :startUtc AND triggered_at < :endUtc "
                + "GROUP BY machine_id";
        return executeList(sql, Map.of("machineIds", machineIds, "startUtc", startUtc, "endUtc", endUtc));
    }

    public List<Object[]> fetchOpenAlertCountsByMachine(List<Long> machineIds) {
        if (machineIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT machine_id, COUNT(*) FROM alerts "
                + "WHERE machine_id IN (:machineIds) "
                + "AND status IN ('OPEN', 'ACKNOWLEDGED') "
                + "GROUP BY machine_id";
        return executeList(sql, Map.of("machineIds", machineIds));
    }

    public long countTenants(Long tenantId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM tenants WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        return executeSingleLong(sql.toString(), params);
    }

    public List<Object[]> fetchTenantPage(Long tenantId, int page, int size) {
        StringBuilder sql = new StringBuilder("SELECT id, code, name, status FROM tenants WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();
        if (tenantId != null) {
            sql.append("AND id = :tenantId ");
            params.put("tenantId", tenantId);
        }
        sql.append("ORDER BY id ASC");
        Query query = entityManager.createNativeQuery(sql.toString());
        params.forEach(query::setParameter);
        query.setFirstResult(page * size);
        query.setMaxResults(size);
        @SuppressWarnings("unchecked")
        List<Object[]> results = query.getResultList();
        return results;
    }

    public List<Object[]> fetchMachineTotalsByTenant(List<Long> tenantIds) {
        if (tenantIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT tenant_id, COUNT(*), "
                + "COALESCE(SUM(CASE WHEN connection_status = 'ONLINE' THEN 1 ELSE 0 END), 0) "
                + "FROM machines WHERE tenant_id IN (:tenantIds) GROUP BY tenant_id";
        return executeList(sql, Map.of("tenantIds", tenantIds));
    }

    public List<Object[]> fetchOrderCountsByTenant(List<Long> tenantIds, LocalDateTime startUtc, LocalDateTime endUtc) {
        if (tenantIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT tenant_id, COUNT(*) FROM orders "
                + "WHERE tenant_id IN (:tenantIds) "
                + "AND created_at >= :startUtc AND created_at < :endUtc "
                + "GROUP BY tenant_id";
        return executeList(sql, Map.of("tenantIds", tenantIds, "startUtc", startUtc, "endUtc", endUtc));
    }

    public List<Object[]> fetchPaymentTotalsByTenant(List<Long> tenantIds, LocalDateTime startUtc, LocalDateTime endUtc) {
        if (tenantIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT o.tenant_id, p.currency, COUNT(*), COALESCE(SUM(p.amount), 0) "
                + "FROM payments p JOIN orders o ON o.id = p.order_id "
                + "WHERE o.tenant_id IN (:tenantIds) "
                + "AND p.status = 'SUCCESS' AND UPPER(p.provider) = 'PAYOS' "
                + "AND p.paid_at >= :startUtc AND p.paid_at < :endUtc "
                + "GROUP BY o.tenant_id, p.currency";
        return executeList(sql, Map.of("tenantIds", tenantIds, "startUtc", startUtc, "endUtc", endUtc));
    }

    private String bucketExpression(String column, ReportGroupBy groupBy) {
        if (groupBy == ReportGroupBy.MONTH) {
            return "DATE_FORMAT(DATE_ADD(" + column + ", INTERVAL 7 HOUR), '%Y-%m')";
        }
        return "DATE_FORMAT(DATE_ADD(" + column + ", INTERVAL 7 HOUR), '%Y-%m-%d')";
    }

    private List<Object[]> executeList(String sql, Map<String, Object> params) {
        Query query = entityManager.createNativeQuery(sql);
        params.forEach(query::setParameter);
        @SuppressWarnings("unchecked")
        List<Object[]> results = query.getResultList();
        return results;
    }

    private long executeSingleLong(String sql, Map<String, Object> params) {
        Query query = entityManager.createNativeQuery(sql);
        params.forEach(query::setParameter);
        Object result = query.getSingleResult();
        return toLong(result);
    }

    public static long toLong(Object val) {
        if (val == null) {
            return 0L;
        }
        if (val instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(val.toString());
    }

    public static BigDecimal toBigDecimal(Object val) {
        if (val == null) {
            return BigDecimal.ZERO;
        }
        if (val instanceof BigDecimal bd) {
            return bd;
        }
        if (val instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        return new BigDecimal(val.toString());
    }
}
