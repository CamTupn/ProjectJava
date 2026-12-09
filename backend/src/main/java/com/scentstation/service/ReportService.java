package com.scentstation.service;

import com.scentstation.dto.request.ReportGroupBy;
import com.scentstation.dto.response.*;
import com.scentstation.entity.DispenseCommandStatus;
import com.scentstation.repository.DashboardReportRepository;
import com.scentstation.service.AnalyticsScopeService.DateRange;
import com.scentstation.service.AnalyticsScopeService.ResolvedScope;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final int DEFAULT_REPORT_DAYS_BACK = 29;
    private static final Set<String> VALID_MACHINE_SORT_FIELDS = Set.of("id", "machineCode", "connectionStatus", "operationalStatus");

    private final AnalyticsScopeService scopeService;
    private final DashboardReportRepository reportRepository;

    public ReportService(
            AnalyticsScopeService scopeService,
            DashboardReportRepository reportRepository) {
        this.scopeService = scopeService;
        this.reportRepository = reportRepository;
    }

    public RevenueReportResponse getRevenueReport(
            LocalDate from,
            LocalDate to,
            ReportGroupBy groupBy,
            Long machineId,
            Long tenantId, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewFinancial()) {
            throw new AccessDeniedException("You do not have permission to view revenue reports");
        }
        DateRange range = scopeService.resolveDateRange(from, to, DEFAULT_REPORT_DAYS_BACK);
        ReportGroupBy effectiveGroupBy = groupBy != null ? groupBy : ReportGroupBy.DAY;

        List<Object[]> rows = reportRepository.fetchRevenueTimeSeries(
                scope.tenantId(), scope.machineId(), scope.locationId(), range.startUtc(), range.endUtc(), effectiveGroupBy);

        Map<String, RevenueDashboardResponse.CurrencyTotal> totalsByCurrency = new LinkedHashMap<>();
        List<RevenueReportResponse.RevenueBucketItem> items = new ArrayList<>(rows.size());

        for (Object[] row : rows) {
            String bucket = String.valueOf(row[0]);
            String currency = String.valueOf(row[1]);
            long count = DashboardReportRepository.toLong(row[2]);
            BigDecimal amount = DashboardReportRepository.toBigDecimal(row[3]);

            items.add(new RevenueReportResponse.RevenueBucketItem(bucket, currency, amount, count));
            totalsByCurrency.merge(
                    currency,
                    new RevenueDashboardResponse.CurrencyTotal(currency, count, amount),
                    (a, b) -> new RevenueDashboardResponse.CurrencyTotal(
                            currency, a.count() + b.count(), a.amount().add(b.amount()))
            );
        }

        List<RevenueDashboardResponse.CurrencyTotal> currencyList = new ArrayList<>(totalsByCurrency.values());
        String primaryCurrency = "VND";
        long totalCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        if (currencyList.size() == 1) {
            RevenueDashboardResponse.CurrencyTotal only = currencyList.get(0);
            primaryCurrency = only.currency();
            totalCount = only.count();
            totalAmount = only.amount();
        } else if (totalsByCurrency.containsKey("VND")) {
            RevenueDashboardResponse.CurrencyTotal vnd = totalsByCurrency.get("VND");
            primaryCurrency = "VND";
            totalCount = vnd.count();
            totalAmount = vnd.amount();
        } else if (currencyList.size() > 1) {
            primaryCurrency = "MULTI";
            totalCount = currencyList.stream().mapToLong(RevenueDashboardResponse.CurrencyTotal::count).sum();
            totalAmount = null;
        }

        return new RevenueReportResponse(
                range.from(),
                range.to(),
                effectiveGroupBy,
                AnalyticsScopeService.TIMEZONE_ID,
                "paid_at",
                primaryCurrency,
                totalAmount,
                totalCount,
                currencyList,
                items
        );
    }

    public OrderReportResponse getOrderReport(
            LocalDate from,
            LocalDate to,
            ReportGroupBy groupBy,
            Long machineId,
            Long tenantId, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewOrders()) {
            throw new AccessDeniedException("You do not have permission to view order reports");
        }
        DateRange range = scopeService.resolveDateRange(from, to, DEFAULT_REPORT_DAYS_BACK);
        ReportGroupBy effectiveGroupBy = groupBy != null ? groupBy : ReportGroupBy.DAY;

        List<Object[]> rows = reportRepository.fetchOrderTimeSeries(
                scope.tenantId(), scope.machineId(), scope.locationId(), range.startUtc(), range.endUtc(), effectiveGroupBy);

        Map<String, Long> totalByStatus = DashboardService.initOrderStatusMap();
        long grandTotal = 0;

        Map<String, Long> bucketTotals = new LinkedHashMap<>();
        Map<String, Map<String, Long>> bucketStatuses = new LinkedHashMap<>();

        for (Object[] row : rows) {
            String bucket = String.valueOf(row[0]);
            String status = String.valueOf(row[1]);
            long count = DashboardReportRepository.toLong(row[2]);

            grandTotal += count;
            totalByStatus.merge(status, count, Long::sum);

            bucketTotals.merge(bucket, count, Long::sum);
            bucketStatuses.computeIfAbsent(bucket, k -> DashboardService.initOrderStatusMap())
                    .merge(status, count, Long::sum);
        }

        List<OrderReportResponse.OrderBucketItem> items = new ArrayList<>(bucketTotals.size());
        for (String bucket : bucketTotals.keySet()) {
            items.add(new OrderReportResponse.OrderBucketItem(
                    bucket,
                    bucketTotals.get(bucket),
                    bucketStatuses.get(bucket)
            ));
        }

        return new OrderReportResponse(
                range.from(),
                range.to(),
                effectiveGroupBy,
                AnalyticsScopeService.TIMEZONE_ID,
                "created_at",
                grandTotal,
                totalByStatus,
                items
        );
    }

    public DispenseReportResponse getDispenseReport(
            LocalDate from,
            LocalDate to,
            ReportGroupBy groupBy,
            Long machineId,
            Long tenantId, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewDispense()) {
            throw new AccessDeniedException("You do not have permission to view dispense reports");
        }
        DateRange range = scopeService.resolveDateRange(from, to, DEFAULT_REPORT_DAYS_BACK);
        ReportGroupBy effectiveGroupBy = groupBy != null ? groupBy : ReportGroupBy.DAY;

        List<Object[]> rows = reportRepository.fetchDispenseTimeSeries(
                scope.tenantId(), scope.machineId(), scope.locationId(), range.startUtc(), range.endUtc(), effectiveGroupBy);

        long totalAll = 0;
        long successAll = 0;
        long failedAll = 0;
        long uncertainAll = 0;
        long processingAll = 0;
        long cancelledAll = 0;

        DispenseTypeSummary.Counter types = new DispenseTypeSummary.Counter();
        Map<String, DispenseTypeSummary.Counter> bucketTypes = new HashMap<>();
        Map<String, long[]> bucketCounters = new LinkedHashMap<>();

        for (Object[] row : rows) {
            String bucket = String.valueOf(row[0]);
            String status = String.valueOf(row[1]);
            long count = DashboardReportRepository.toLong(row[2]);

            // [0]=total, [1]=success, [2]=failed, [3]=uncertain, [4]=processing, [5]=cancelled
            long[] c = bucketCounters.computeIfAbsent(bucket, k -> new long[6]);
            c[0] += count;
            totalAll += count;
            String type = String.valueOf(row[3]);
            types.add(type, status, count);
            bucketTypes.computeIfAbsent(bucket, k -> new DispenseTypeSummary.Counter()).add(type, status, count);

            if (DispenseCommandStatus.SUCCESS.name().equals(status)) {
                c[1] += count;
                successAll += count;
            } else if (DispenseCommandStatus.FAILED.name().equals(status)) {
                c[2] += count;
                failedAll += count;
            } else if (DispenseCommandStatus.UNCERTAIN.name().equals(status)) {
                c[3] += count;
                uncertainAll += count;
            } else if (DispenseCommandStatus.PENDING.name().equals(status)
                    || DispenseCommandStatus.SENT.name().equals(status)
                    || DispenseCommandStatus.ACKNOWLEDGED.name().equals(status)) {
                c[4] += count;
                processingAll += count;
            } else if (DispenseCommandStatus.CANCELLED.name().equals(status)) {
                c[5] += count;
                cancelledAll += count;
            }
        }

        List<DispenseReportResponse.DispenseBucketItem> items = new ArrayList<>(bucketCounters.size());
        for (Map.Entry<String, long[]> entry : bucketCounters.entrySet()) {
            long[] c = entry.getValue();
            items.add(new DispenseReportResponse.DispenseBucketItem(
                    entry.getKey(),
                    c[0],
                    c[1],
                    c[2],
                    c[3],
                    c[4],
                    c[5],
                    DashboardService.calculateSuccessRate(c[1], c[2]),
                    bucketTypes.get(entry.getKey()).snapshot()
            ));
        }

        return new DispenseReportResponse(
                range.from(),
                range.to(),
                effectiveGroupBy,
                AnalyticsScopeService.TIMEZONE_ID,
                "created_at",
                "PERCENT",
                totalAll,
                successAll,
                failedAll,
                uncertainAll,
                processingAll,
                cancelledAll,
                DashboardService.calculateSuccessRate(successAll, failedAll),
                items,
                types.snapshot()
        );
    }

    public PageResponse<MachinePerformanceItemResponse> getMachinePerformanceReport(
            LocalDate from,
            LocalDate to,
            Long machineId,
            Long tenantId,
            int page,
            int size,
            String sortBy,
            String sortDir, Long locationId) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, machineId, locationId);
        if (!scope.canViewMachines()) {
            throw new AccessDeniedException("You do not have permission to view machine performance reports");
        }
        scopeService.validatePagination(page, size);
        DateRange range = scopeService.resolveDateRange(from, to, DEFAULT_REPORT_DAYS_BACK);

        String sortCol = resolveMachineSortColumn(sortBy);
        String dir = resolveSortDirection(sortDir);

        long totalElements = reportRepository.countMachines(scope.tenantId(), scope.machineId(), scope.locationId());
        if (totalElements == 0) {
            return PageResponse.of(List.of(), page, size, 0);
        }

        List<Object[]> machineRows = reportRepository.fetchMachinePage(
                scope.tenantId(), scope.machineId(), scope.locationId(), page, size, sortCol, dir);
        if (machineRows.isEmpty()) {
            return PageResponse.of(List.of(), page, size, totalElements);
        }

        List<Long> machineIds = machineRows.stream()
                .map(r -> DashboardReportRepository.toLong(r[0]))
                .toList();

        Map<Long, Long> orderCounts = new HashMap<>();
        for (Object[] r : reportRepository.fetchOrderCountsByMachine(machineIds, range.startUtc(), range.endUtc())) {
            orderCounts.put(DashboardReportRepository.toLong(r[0]), DashboardReportRepository.toLong(r[1]));
        }

        Map<Long, Long> paymentCounts = new HashMap<>();
        Map<Long, BigDecimal> paymentAmounts = new HashMap<>();
        Map<Long, String> paymentCurrencies = new HashMap<>();
        if (scope.canViewFinancial()) {
            for (Object[] r : reportRepository.fetchPaymentTotalsByMachine(machineIds, range.startUtc(), range.endUtc())) {
                Long mId = DashboardReportRepository.toLong(r[0]);
                String curr = String.valueOf(r[1]);
                long cnt = DashboardReportRepository.toLong(r[2]);
                BigDecimal amt = DashboardReportRepository.toBigDecimal(r[3]);
                paymentCounts.merge(mId, cnt, Long::sum);
                if (!paymentCurrencies.containsKey(mId)) {
                    paymentCurrencies.put(mId, curr);
                    paymentAmounts.put(mId, amt);
                } else {
                    paymentCurrencies.put(mId, "MULTI");
                    paymentAmounts.put(mId, null);
                }
            }
        }

        // [0]=total, [1]=success, [2]=failed, [3]=uncertain, [4]=processing
        Map<Long, DispenseTypeSummary.Counter> machineTypes = new HashMap<>();
        Map<Long, long[]> dispenseStats = new HashMap<>();
        for (Object[] r : reportRepository.fetchDispenseCountsByMachine(machineIds, range.startUtc(), range.endUtc())) {
            Long mId = DashboardReportRepository.toLong(r[0]);
            String status = String.valueOf(r[1]);
            long cnt = DashboardReportRepository.toLong(r[2]);
            long[] c = dispenseStats.computeIfAbsent(mId, k -> new long[5]);
            c[0] += cnt;
            machineTypes.computeIfAbsent(mId, k -> new DispenseTypeSummary.Counter()).add(String.valueOf(r[3]), status, cnt);
            if (DispenseCommandStatus.SUCCESS.name().equals(status)) {
                c[1] += cnt;
            } else if (DispenseCommandStatus.FAILED.name().equals(status)) {
                c[2] += cnt;
            } else if (DispenseCommandStatus.UNCERTAIN.name().equals(status)) {
                c[3] += cnt;
            } else if (DispenseCommandStatus.PENDING.name().equals(status)
                    || DispenseCommandStatus.SENT.name().equals(status)
                    || DispenseCommandStatus.ACKNOWLEDGED.name().equals(status)) {
                c[4] += cnt;
            }
        }

        Map<Long, Long> periodAlerts = new HashMap<>();
        for (Object[] r : reportRepository.fetchPeriodAlertCountsByMachine(machineIds, range.startUtc(), range.endUtc())) {
            periodAlerts.put(DashboardReportRepository.toLong(r[0]), DashboardReportRepository.toLong(r[1]));
        }

        Map<Long, Long> openAlerts = new HashMap<>();
        for (Object[] r : reportRepository.fetchOpenAlertCountsByMachine(machineIds)) {
            openAlerts.put(DashboardReportRepository.toLong(r[0]), DashboardReportRepository.toLong(r[1]));
        }

        List<MachinePerformanceItemResponse> items = new ArrayList<>(machineRows.size());
        for (Object[] m : machineRows) {
            Long mId = DashboardReportRepository.toLong(m[0]);
            long[] disp = dispenseStats.getOrDefault(mId, new long[5]);

            Long payCnt = scope.canViewFinancial() ? paymentCounts.getOrDefault(mId, 0L) : null;
            BigDecimal payAmt = scope.canViewFinancial() ? paymentAmounts.getOrDefault(mId, BigDecimal.ZERO) : null;
            String payCurr = scope.canViewFinancial() ? paymentCurrencies.getOrDefault(mId, "VND") : null;

            items.add(new MachinePerformanceItemResponse(
                    mId,
                    String.valueOf(m[1]),
                    DashboardReportRepository.toLong(m[2]),
                    String.valueOf(m[3]),
                    String.valueOf(m[4]),
                    orderCounts.getOrDefault(mId, 0L),
                    payCnt,
                    payAmt,
                    payCurr,
                    disp[0],
                    disp[1],
                    disp[2],
                    disp[3],
                    disp[4],
                    DashboardService.calculateSuccessRate(disp[1], disp[2]),
                    periodAlerts.getOrDefault(mId, 0L),
                    openAlerts.getOrDefault(mId, 0L),
                    machineTypes.getOrDefault(mId, new DispenseTypeSummary.Counter()).snapshot()
            ));
        }

        return PageResponse.of(items, page, size, totalElements);
    }

    public PageResponse<TenantReportItemResponse> getTenantReport(
            LocalDate from,
            LocalDate to,
            Long tenantId,
            int page,
            int size) {
        ResolvedScope scope = scopeService.resolveScope(tenantId, null, null);
        if (!scope.platformSuperAdmin()) {
            throw new AccessDeniedException("Only PLATFORM_SUPER_ADMIN can access tenant reports");
        }
        scopeService.validatePagination(page, size);
        DateRange range = scopeService.resolveDateRange(from, to, DEFAULT_REPORT_DAYS_BACK);

        long totalElements = reportRepository.countTenants(scope.tenantId());
        if (totalElements == 0) {
            return PageResponse.of(List.of(), page, size, 0);
        }

        List<Object[]> tenantRows = reportRepository.fetchTenantPage(scope.tenantId(), page, size);
        if (tenantRows.isEmpty()) {
            return PageResponse.of(List.of(), page, size, totalElements);
        }

        List<Long> tenantIds = tenantRows.stream()
                .map(r -> DashboardReportRepository.toLong(r[0]))
                .toList();

        Map<Long, long[]> machineStats = new HashMap<>();
        for (Object[] r : reportRepository.fetchMachineTotalsByTenant(tenantIds)) {
            machineStats.put(
                    DashboardReportRepository.toLong(r[0]),
                    new long[]{DashboardReportRepository.toLong(r[1]), DashboardReportRepository.toLong(r[2])}
            );
        }

        Map<Long, Long> orderCounts = new HashMap<>();
        for (Object[] r : reportRepository.fetchOrderCountsByTenant(tenantIds, range.startUtc(), range.endUtc())) {
            orderCounts.put(DashboardReportRepository.toLong(r[0]), DashboardReportRepository.toLong(r[1]));
        }

        Map<Long, Long> paymentCounts = new HashMap<>();
        Map<Long, BigDecimal> paymentAmounts = new HashMap<>();
        Map<Long, String> paymentCurrencies = new HashMap<>();
        for (Object[] r : reportRepository.fetchPaymentTotalsByTenant(tenantIds, range.startUtc(), range.endUtc())) {
            Long tId = DashboardReportRepository.toLong(r[0]);
            String curr = String.valueOf(r[1]);
            long cnt = DashboardReportRepository.toLong(r[2]);
            BigDecimal amt = DashboardReportRepository.toBigDecimal(r[3]);
            paymentCounts.merge(tId, cnt, Long::sum);
            if (!paymentCurrencies.containsKey(tId)) {
                paymentCurrencies.put(tId, curr);
                paymentAmounts.put(tId, amt);
            } else {
                paymentCurrencies.put(tId, "MULTI");
                paymentAmounts.put(tId, null);
            }
        }

        List<TenantReportItemResponse> items = new ArrayList<>(tenantRows.size());
        for (Object[] t : tenantRows) {
            Long tId = DashboardReportRepository.toLong(t[0]);
            long[] m = machineStats.getOrDefault(tId, new long[]{0L, 0L});
            items.add(new TenantReportItemResponse(
                    tId,
                    String.valueOf(t[1]),
                    String.valueOf(t[2]),
                    String.valueOf(t[3]),
                    m[0],
                    m[1],
                    orderCounts.getOrDefault(tId, 0L),
                    paymentCounts.getOrDefault(tId, 0L),
                    paymentAmounts.getOrDefault(tId, BigDecimal.ZERO),
                    paymentCurrencies.getOrDefault(tId, "VND")
            ));
        }

        return PageResponse.of(items, page, size, totalElements);
    }

    private String resolveMachineSortColumn(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "id";
        }
        if (!VALID_MACHINE_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sortBy value. Allowed: " + VALID_MACHINE_SORT_FIELDS);
        }
        return switch (sortBy) {
            case "machineCode" -> "machine_code";
            case "connectionStatus" -> "connection_status";
            case "operationalStatus" -> "operational_status";
            default -> "id";
        };
    }

    private String resolveSortDirection(String sortDir) {
        if (sortDir == null || sortDir.isBlank() || "ASC".equalsIgnoreCase(sortDir)) {
            return "ASC";
        }
        if ("DESC".equalsIgnoreCase(sortDir)) {
            return "DESC";
        }
        throw new IllegalArgumentException("Invalid sortDir value. Allowed: ASC, DESC");
    }
}
