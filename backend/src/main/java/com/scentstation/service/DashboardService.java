package com.scentstation.service;

import com.scentstation.dto.response.*;
import com.scentstation.entity.AlertStatus;
import com.scentstation.entity.AlertType;
import com.scentstation.entity.DispenseCommandStatus;
import com.scentstation.entity.Order;
import com.scentstation.repository.DashboardReportRepository;
import com.scentstation.service.AnalyticsScopeService.DateRange;
import com.scentstation.service.AnalyticsScopeService.ResolvedScope;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final List<String> MACHINE_OPERATIONAL_STATUSES =
            List.of("ACTIVE", "MAINTENANCE", "DISABLED", "ERROR");

    private static final List<String> ORDER_STATUSES = List.of(
            Order.STATUS_PENDING_PAYMENT,
            Order.STATUS_PAID,
            Order.STATUS_DISPENSING,
            Order.STATUS_DISPENSED,
            Order.STATUS_FAILED,
            Order.STATUS_EXPIRED,
            Order.STATUS_REFUNDED,
            Order.STATUS_REVIEW
    );

    private static final List<String> ALERT_SEVERITIES =
            List.of("INFO", "WARNING", "ERROR", "CRITICAL");

    private static final List<String> MAINTENANCE_STATUSES =
            List.of("OPEN", "IN_PROGRESS", "ON_HOLD", "RESOLVED", "CLOSED", "CANCELLED");

    private final AnalyticsScopeService scopeService;
    private final DashboardReportRepository reportRepository;

    public DashboardService(
            AnalyticsScopeService scopeService,
            DashboardReportRepository reportRepository) {
        this.scopeService = scopeService;
        this.reportRepository = reportRepository;
    }

    public DashboardOverviewResponse getOverview(
            Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        DateRange range = scopeService.resolveDateRange(from, to, 0);

        return new DashboardOverviewResponse(
                range.from(),
                range.to(),
                AnalyticsScopeService.TIMEZONE_ID,
                scope.canViewMachineDashboard() ? buildMachines(scope) : null,
                scope.canViewOrders() ? buildOrders(scope, range) : null,
                scope.canViewFinancial() ? buildRevenue(scope, range) : null,
                scope.canViewDispenseDashboard() ? buildDispense(scope, range) : null,
                scope.canViewInventory() ? buildInventory(scope) : null,
                scope.canViewAlerts() ? buildAlerts(scope) : null,
                scope.canViewMaintenance() ? buildMaintenance(scope) : null
        );
    }

    public MachineDashboardResponse getMachines(Long tenantId, Long machineId, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewMachineDashboard()) {
            throw new AccessDeniedException("You do not have permission to view machine dashboard");
        }
        return buildMachines(scope);
    }

    public OrderDashboardResponse getOrders(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewOrders()) {
            throw new AccessDeniedException("You do not have permission to view order dashboard");
        }
        DateRange range = scopeService.resolveDateRange(from, to, 0);
        return buildOrders(scope, range);
    }

    public RevenueDashboardResponse getRevenue(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewFinancial()) {
            throw new AccessDeniedException("You do not have permission to view financial dashboard");
        }
        DateRange range = scopeService.resolveDateRange(from, to, 0);
        return buildRevenue(scope, range);
    }

    public DispenseDashboardResponse getDispense(Long tenantId, Long machineId, LocalDate from, LocalDate to, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewDispenseDashboard()) {
            throw new AccessDeniedException("You do not have permission to view dispense dashboard");
        }
        DateRange range = scopeService.resolveDateRange(from, to, 0);
        return buildDispense(scope, range);
    }

    public InventoryDashboardResponse getInventory(Long tenantId, Long machineId, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewInventory()) {
            throw new AccessDeniedException("You do not have permission to view inventory dashboard");
        }
        return buildInventory(scope);
    }

    public AlertDashboardResponse getAlerts(Long tenantId, Long machineId, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewAlerts()) {
            throw new AccessDeniedException("You do not have permission to view alert dashboard");
        }
        return buildAlerts(scope);
    }

    public MaintenanceDashboardResponse getMaintenance(Long tenantId, Long machineId, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewMaintenance()) {
            throw new AccessDeniedException("You do not have permission to view maintenance dashboard");
        }
        return buildMaintenance(scope);
    }

    private MachineDashboardResponse buildMachines(ResolvedScope scope) {
        List<Object[]> rows = reportRepository.fetchMachineStatusCounts(scope.tenantId(), scope.machineId(), scope.locationId());
        long total = 0;
        long online = 0;
        long offline = 0;
        Map<String, Long> byOperational = new LinkedHashMap<>();
        for (String status : MACHINE_OPERATIONAL_STATUSES) {
            byOperational.put(status, 0L);
        }

        for (Object[] row : rows) {
            String conn = String.valueOf(row[0]);
            String op = String.valueOf(row[1]);
            long count = DashboardReportRepository.toLong(row[2]);
            total += count;
            if ("ONLINE".equalsIgnoreCase(conn)) {
                online += count;
            } else if ("OFFLINE".equalsIgnoreCase(conn)) {
                offline += count;
            }
            byOperational.merge(op, count, Long::sum);
        }

        return new MachineDashboardResponse(total, online, offline, byOperational);
    }

    private OrderDashboardResponse buildOrders(ResolvedScope scope, DateRange range) {
        List<Object[]> rows = reportRepository.fetchOrderStatusCounts(
                scope.tenantId(), scope.machineId(), scope.locationId(), range.startUtc(), range.endUtc());
        Map<String, Long> byStatus = initOrderStatusMap();
        long total = 0;
        for (Object[] row : rows) {
            String status = String.valueOf(row[0]);
            long count = DashboardReportRepository.toLong(row[1]);
            total += count;
            byStatus.merge(status, count, Long::sum);
        }

        return new OrderDashboardResponse(
                range.from(),
                range.to(),
                AnalyticsScopeService.TIMEZONE_ID,
                "created_at",
                total,
                byStatus
        );
    }

    private RevenueDashboardResponse buildRevenue(ResolvedScope scope, DateRange range) {
        List<Object[]> rows = reportRepository.fetchPaymentSummary(
                scope.tenantId(), scope.machineId(), scope.locationId(), range.startUtc(), range.endUtc());

        Map<String, RevenueDashboardResponse.CurrencyTotal> successByCurrency = new LinkedHashMap<>();
        long refundedCount = 0;
        Map<String, RevenueDashboardResponse.CurrencyTotal> refundedByCurrency = new LinkedHashMap<>();
        List<RevenueDashboardResponse.ProviderTotal> byProvider = new ArrayList<>();

        for (Object[] row : rows) {
            String currency = String.valueOf(row[0]);
            String status = String.valueOf(row[1]);
            long count = DashboardReportRepository.toLong(row[2]);
            BigDecimal amount = DashboardReportRepository.toBigDecimal(row[3]);

            String provider = String.valueOf(row[4]);
            String classification = switch (provider) {
                case "PAYOS" -> "PAYOS";
                case "MOCK", "DEMO_GATEWAY" -> "SIMULATED";
                default -> "UNVERIFIED";
            };
            byProvider.add(new RevenueDashboardResponse.ProviderTotal(provider, classification, status, currency, count, amount));
            // Only the explicitly allowed provider contributes to financial totals.
            if (!"PAYOS".equals(classification)) continue;
            if ("SUCCESS".equalsIgnoreCase(status)) {
                successByCurrency.put(currency, new RevenueDashboardResponse.CurrencyTotal(currency, count, amount));
            } else if ("REFUNDED".equalsIgnoreCase(status)) {
                refundedCount += count;
                refundedByCurrency.put(currency, new RevenueDashboardResponse.CurrencyTotal(currency, count, amount));
            }
        }

        List<RevenueDashboardResponse.CurrencyTotal> currencyList = new ArrayList<>(successByCurrency.values());
        String primaryCurrency = "VND";
        long primaryCount = 0;
        BigDecimal primaryAmount = BigDecimal.ZERO;

        if (currencyList.size() == 1) {
            RevenueDashboardResponse.CurrencyTotal only = currencyList.get(0);
            primaryCurrency = only.currency();
            primaryCount = only.count();
            primaryAmount = only.amount();
        } else if (successByCurrency.containsKey("VND")) {
            RevenueDashboardResponse.CurrencyTotal vnd = successByCurrency.get("VND");
            primaryCurrency = "VND";
            primaryCount = vnd.count();
            primaryAmount = vnd.amount();
        } else if (currencyList.size() > 1) {
            primaryCurrency = "MULTI";
            primaryCount = currencyList.stream().mapToLong(RevenueDashboardResponse.CurrencyTotal::count).sum();
            primaryAmount = null;
        }

        return new RevenueDashboardResponse(
                range.from(),
                range.to(),
                AnalyticsScopeService.TIMEZONE_ID,
                "paid_at",
                primaryCurrency,
                primaryCount,
                primaryAmount,
                currencyList,
                refundedCount,
                refundedByCurrency.isEmpty() ? BigDecimal.ZERO
                        : refundedByCurrency.containsKey(primaryCurrency) ? refundedByCurrency.get(primaryCurrency).amount()
                        : null,
                new ArrayList<>(refundedByCurrency.values()),
                byProvider
        );
    }

    private DispenseDashboardResponse buildDispense(ResolvedScope scope, DateRange range) {
        List<Object[]> rows = reportRepository.fetchDispenseStatusCounts(
                scope.tenantId(), scope.machineId(), scope.locationId(), range.startUtc(), range.endUtc());

        DispenseTypeSummary.Counter types = new DispenseTypeSummary.Counter();
        long total = 0;
        long success = 0;
        long failed = 0;
        long uncertain = 0;
        long processing = 0;
        long cancelled = 0;

        for (Object[] row : rows) {
            String status = String.valueOf(row[0]);
            long count = DashboardReportRepository.toLong(row[1]);
            total += count;
            types.add(String.valueOf(row[2]), status, count);

            if (DispenseCommandStatus.SUCCESS.name().equals(status)) {
                success += count;
            } else if (DispenseCommandStatus.FAILED.name().equals(status)) {
                failed += count;
            } else if (DispenseCommandStatus.UNCERTAIN.name().equals(status)) {
                uncertain += count;
            } else if (DispenseCommandStatus.PENDING.name().equals(status)
                    || DispenseCommandStatus.SENT.name().equals(status)
                    || DispenseCommandStatus.ACKNOWLEDGED.name().equals(status)) {
                processing += count;
            } else if (DispenseCommandStatus.CANCELLED.name().equals(status)) {
                cancelled += count;
            }
        }

        return new DispenseDashboardResponse(
                range.from(),
                range.to(),
                AnalyticsScopeService.TIMEZONE_ID,
                "created_at",
                "PERCENT",
                total,
                success,
                failed,
                uncertain,
                processing,
                cancelled,
                calculateSuccessRate(success, failed),
                types.snapshot()
        );
    }

    private InventoryDashboardResponse buildInventory(ResolvedScope scope) {
        Object[] summary = reportRepository.fetchInventorySummary(scope.tenantId(), scope.machineId(), scope.locationId());
        long totalSlots = DashboardReportRepository.toLong(summary[0]);
        long emptySlots = DashboardReportRepository.toLong(summary[1]);
        long lowStockSlots = DashboardReportRepository.toLong(summary[2]);
        long healthySlots = DashboardReportRepository.toLong(summary[3]);
        long unassignedOrInactive = DashboardReportRepository.toLong(summary[4]);

        List<Object[]> refillRows = reportRepository.fetchRefillNeededSlots(scope.tenantId(), scope.machineId(), scope.locationId());
        List<InventoryDashboardResponse.RefillNeededSlot> refillNeeded = new ArrayList<>(refillRows.size());
        for (Object[] r : refillRows) {
            refillNeeded.add(new InventoryDashboardResponse.RefillNeededSlot(
                    DashboardReportRepository.toLong(r[0]),
                    String.valueOf(r[1]),
                    DashboardReportRepository.toLong(r[2]),
                    ((Number) r[3]).intValue(),
                    DashboardReportRepository.toLong(r[4]),
                    String.valueOf(r[5]),
                    DashboardReportRepository.toBigDecimal(r[6]),
                    DashboardReportRepository.toBigDecimal(r[7]),
                    DashboardReportRepository.toBigDecimal(r[8]),
                    String.valueOf(r[9])
            ));
        }

        return new InventoryDashboardResponse(
                totalSlots,
                healthySlots,
                lowStockSlots,
                emptySlots,
                unassignedOrInactive,
                refillNeeded
        );
    }

    private AlertDashboardResponse buildAlerts(ResolvedScope scope) {
        List<Object[]> rows = reportRepository.fetchAlertCounts(scope.tenantId(), scope.machineId(), scope.locationId());
        long total = 0;
        long open = 0;
        long acknowledged = 0;
        long resolved = 0;
        long dismissed = 0;

        Map<String, Long> bySeverity = new LinkedHashMap<>();
        for (String sev : ALERT_SEVERITIES) {
            bySeverity.put(sev, 0L);
        }
        Map<String, Long> byType = new LinkedHashMap<>();
        for (AlertType t : AlertType.values()) {
            byType.put(t.name(), 0L);
        }

        for (Object[] row : rows) {
            String status = String.valueOf(row[0]);
            String severity = String.valueOf(row[1]);
            String type = String.valueOf(row[2]);
            long count = DashboardReportRepository.toLong(row[3]);

            total += count;
            if (AlertStatus.OPEN.name().equals(status)) {
                open += count;
            } else if (AlertStatus.ACKNOWLEDGED.name().equals(status)) {
                acknowledged += count;
            } else if (AlertStatus.RESOLVED.name().equals(status)) {
                resolved += count;
            } else if (AlertStatus.DISMISSED.name().equals(status)) {
                dismissed += count;
            }

            bySeverity.merge(severity, count, Long::sum);
            byType.merge(type, count, Long::sum);
        }

        return new AlertDashboardResponse(
                total,
                open,
                acknowledged,
                resolved,
                dismissed,
                bySeverity,
                byType
        );
    }

    private MaintenanceDashboardResponse buildMaintenance(ResolvedScope scope) {
        Long assigneeFilter = scope.maintenanceOwnOnly() ? scope.currentUserId() : null;
        List<Object[]> rows = reportRepository.fetchMaintenanceCounts(
                scope.tenantId(), scope.machineId(), scope.locationId(), assigneeFilter);

        long total = 0;
        long openUnassigned = 0;
        long openAssigned = 0;
        long inProgress = 0;
        long onHold = 0;
        long resolved = 0;
        long closed = 0;
        long cancelled = 0;

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (String s : MAINTENANCE_STATUSES) {
            byStatus.put(s, 0L);
        }

        for (Object[] row : rows) {
            String status = String.valueOf(row[0]);
            boolean isAssigned = DashboardReportRepository.toLong(row[1]) > 0;
            long count = DashboardReportRepository.toLong(row[2]);

            total += count;
            byStatus.merge(status, count, Long::sum);

            if ("OPEN".equals(status)) {
                if (isAssigned) {
                    openAssigned += count;
                } else {
                    openUnassigned += count;
                }
            } else if ("IN_PROGRESS".equals(status)) {
                inProgress += count;
            } else if ("ON_HOLD".equals(status)) {
                onHold += count;
            } else if ("RESOLVED".equals(status)) {
                resolved += count;
            } else if ("CLOSED".equals(status)) {
                closed += count;
            } else if ("CANCELLED".equals(status)) {
                cancelled += count;
            }
        }

        long assignedToCurrentTechnician = reportRepository.countActiveMaintenanceAssignedToUser(
                scope.tenantId(), scope.machineId(), scope.locationId(), scope.currentUserId());

        return new MaintenanceDashboardResponse(
                scope.maintenanceOwnOnly() ? "OWN_ASSIGNED" : "TENANT",
                total,
                openUnassigned,
                openAssigned,
                inProgress,
                onHold,
                resolved,
                closed,
                cancelled,
                assignedToCurrentTechnician,
                byStatus
        );
    }

    public static BigDecimal calculateSuccessRate(long success, long failed) {
        long denominator = success + failed;
        if (denominator <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(success)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    public static Map<String, Long> initOrderStatusMap() {
        Map<String, Long> map = new LinkedHashMap<>();
        for (String status : ORDER_STATUSES) {
            map.put(status, 0L);
        }
        return map;
    }
}
