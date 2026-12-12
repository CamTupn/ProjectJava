package com.scentstation.integration;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.dto.request.ReportGroupBy;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.service.DashboardService;
import com.scentstation.service.ReportService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"dispense.scheduler.enabled=false", "monitoring.scheduler.enabled=false", "scentstation.mqtt.enabled=false"})
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named="RUN_INTEGRATION_TESTS", matches="true")
@Transactional
class DashboardReportingIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {
    @Autowired JdbcTemplate jdbc;
    @Autowired DashboardService dashboard;
    @Autowired ReportService reports;
    static final LocalDate DAY = LocalDate.of(2026, 2, 1);
    static final LocalDateTime START = DAY.atStartOfDay().minusHours(7);
    static final LocalDateTime END = START.plusDays(1);
    long tenant, other, location, secondLocation, foreignLocation, machine, secondMachine, foreignMachine;
    long product, slot, secondSlot, foreignSlot, technician, anotherTechnician;
    String suffix;

    long insert(String table, Object... pairs) {
        Map<String,Object> values = new LinkedHashMap<>();
        for (int i=0; i<pairs.length; i+=2) values.put((String)pairs[i], pairs[i+1]);
        values.putIfAbsent("created_at", START);
        if (!table.equals("dispense_commands")) values.putIfAbsent("updated_at", START);
        return new SimpleJdbcInsert(jdbc).withTableName(table)
                .usingColumns(values.keySet().toArray(String[]::new)).usingGeneratedKeyColumns("id")
                .executeAndReturnKey(values).longValue();
    }
    String key() { return UUID.randomUUID().toString(); }
    long tenant() { return insert("tenants", "code", key(), "name", "Analytics test"); }
    long location(long t) { return insert("locations", "tenant_id", t, "name", "Analytics location"); }
    long machine(long t, long l, String connection) {
        return insert("machines", "tenant_id", t, "location_id", l, "machine_code", key(),
                "serial_number", key(), "device_identity", key(), "connection_status", connection, "operational_status", "ACTIVE");
    }
    long product(long t) { return insert("products", "tenant_id", t, "sku", key(), "name", "Analytics fragrance", "price", 5000, "volume_per_spray_ml", new BigDecimal("0.12")); }
    long slot(long m, Long p, int number, int volume, String status) {
        return insert("machine_slots", "machine_id", m, "product_id", p, "slot_number", number,
                "capacity_ml", 100, "current_volume_ml", volume, "low_stock_threshold_ml", 10, "status", status);
    }
    long user(long t) { return insert("users", "tenant_id", t, "username", key(), "email", key()+"@example.test", "password_hash", "fixture-not-a-login-hash", "full_name", "Analytics technician"); }
    long order(long t, long m, long s, long p, String status, LocalDateTime time) {
        return insert("orders", "tenant_id", t, "machine_id", m, "slot_id", s, "product_id", p,
                "product_name_snapshot", "Analytics fragrance", "unit_price", 5000, "currency", "VND", "status", status, "created_at", time);
    }
    void payment(long order, String provider, String currency, int amount, String status, LocalDateTime time) {
        insert("payments", "order_id", order, "payment_ref", key(), "provider", provider, "currency", currency,
                "amount", amount, "status", status, "paid_at", time);
    }
    void command(Long order, String type, String status) {
        insert("dispense_commands", "order_id", order, "machine_id", machine, "slot_id", slot,
                "command_token", key(), "command_type", type, "status", status, "volume_ml", new BigDecimal("0.12"));
    }
    void login(String role, Long t, long user) {
        var principal = new CurrentUserPrincipal(user, "analytics-test", t, "TEST", Set.of(role));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_"+role))));
    }
    @BeforeEach void setup() {
        assertEquals("scentstation_test", jdbc.queryForObject("SELECT DATABASE()", String.class), "Use only local test database");
        tenant=tenant(); other=tenant(); location=location(tenant); secondLocation=location(tenant); foreignLocation=location(other);
        machine=machine(tenant,location,"ONLINE"); secondMachine=machine(tenant,secondLocation,"OFFLINE"); foreignMachine=machine(other,foreignLocation,"ONLINE");
        product=product(tenant); long foreignProduct=product(other);
        slot=slot(machine,product,1,50,"AVAILABLE"); secondSlot=slot(secondMachine,product,1,50,"AVAILABLE"); foreignSlot=slot(foreignMachine,foreignProduct,1,50,"AVAILABLE");
        technician=user(tenant); anotherTechnician=user(tenant);
        login("BRAND_ADMIN",tenant,technician);
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    long ownOrder(String status, LocalDateTime time) { return order(tenant,machine,slot,product,status,time); }
    void paid(String provider,String currency,int amount,String status,LocalDateTime time) {
        payment(ownOrder("DISPENSED", time),provider,currency,amount,status,time);
    }
    static void money(int expected, BigDecimal actual) { assertNotNull(actual); assertEquals(0, BigDecimal.valueOf(expected).compareTo(actual)); }

    @Test void machineOverviewAndTenantScope() {
        var r=dashboard.getMachines(null,null,null);
        assertEquals(2,r.total()); assertEquals(1,r.online()); assertEquals(1,r.offline());
    }
    @Test void orderStatusCounts() {
        ownOrder("DISPENSED",START); ownOrder("FAILED",START); ownOrder("REVIEW",START);
        var r=dashboard.getOrders(null,null,DAY,DAY,null);
        assertEquals(3,r.total()); assertEquals(1L,r.byStatus().get("DISPENSED")); assertEquals(1L,r.byStatus().get("REVIEW"));
    }
    @Test void revenueExcludesMockDemoAndUnknown() {
        paid("MOCK","VND",5000,"SUCCESS",START); paid("DEMO_GATEWAY","VND",6000,"SUCCESS",START);
        paid("UNKNOWN","VND",7000,"SUCCESS",START); paid("PAYOS","VND",8000,"SUCCESS",START);
        var r=dashboard.getRevenue(null,null,DAY,DAY,null);
        money(8000,r.successfulPaymentAmount()); assertEquals(1,r.successfulPaymentCount()); assertEquals(4,r.byProvider().size());
        var report=reports.getRevenueReport(DAY,DAY,ReportGroupBy.DAY,null,null,null);
        money(8000,report.successfulPaymentAmount()); assertEquals(1,report.successfulPaymentCount());
    }
    @Test void separatesCurrenciesAndRefunds() {
        paid("PAYOS","VND",5000,"SUCCESS",START); paid("PAYOS","USD",10,"SUCCESS",START);
        paid("PAYOS","VND",3000,"REFUNDED",START); paid("PAYOS","USD",5,"REFUNDED",START);
        var r=dashboard.getRevenue(null,null,DAY,DAY,null);
        money(5000,r.successfulPaymentAmount()); money(3000,r.refundedPaymentAmount());
        assertEquals(2,r.byCurrency().size()); assertEquals(2,r.refundedByCurrency().size());
        money(5,r.refundedByCurrency().stream().filter(x->x.currency().equals("USD")).findFirst().orElseThrow().amount());
    }
    @Test void revenueBucketsUseVietnamDate() {
        paid("PAYOS","VND",5000,"SUCCESS",START); paid("PAYOS","VND",6000,"SUCCESS",END);
        var daily=reports.getRevenueReport(DAY,DAY.plusDays(1),ReportGroupBy.DAY,null,null,null);
        assertEquals(2,daily.items().size()); assertEquals("2026-02-01",daily.items().get(0).date());
        var monthly=reports.getRevenueReport(DAY,DAY.plusDays(1),ReportGroupBy.MONTH,null,null,null);
        assertEquals(1,monthly.items().size()); assertEquals("2026-02",monthly.items().get(0).date()); money(11000,monthly.items().get(0).amount());
    }
    @Test void dispenseTypesAndUncertain() {
        command(ownOrder("DISPENSED",START),"CUSTOMER_ORDER","SUCCESS");
        command(null,"DIAGNOSTIC","FAILED"); command(null,"DIAGNOSTIC","UNCERTAIN");
        var r=dashboard.getDispense(null,null,DAY,DAY,null);
        assertEquals(3,r.total()); assertEquals(1,r.byCommandType().get("CUSTOMER_ORDER").success());
        assertEquals(1,r.byCommandType().get("DIAGNOSTIC").uncertain());
        var report=reports.getDispenseReport(DAY,DAY,ReportGroupBy.DAY,null,null,null);
        assertEquals(2,report.byCommandType().get("DIAGNOSTIC").total());
    }
    @Test void machinePerformanceDoesNotMultiplyPaymentByCommands() {
        long o=ownOrder("DISPENSED",START); payment(o,"PAYOS","VND",5000,"SUCCESS",START);
        command(o,"CUSTOMER_ORDER","SUCCESS"); command(null,"DIAGNOSTIC","SUCCESS");
        var r=reports.getMachinePerformanceReport(DAY,DAY,machine,null,0,20,null,null,location);
        assertEquals(1,r.totalElements()); var item=r.items().get(0);
        assertEquals(1,item.orderCount()); money(5000,item.successfulPaymentAmount()); assertEquals(2,item.dispenseTotal());
    }
    @Test void platformTenantReport() {
        paid("PAYOS","VND",5000,"SUCCESS",START); paid("MOCK","VND",7000,"SUCCESS",START);
        login("PLATFORM_SUPER_ADMIN",null,technician);
        var r=reports.getTenantReport(DAY,DAY,tenant,0,20);
        assertEquals(1,r.totalElements()); assertEquals(2,r.items().get(0).machineTotal()); money(5000,r.items().get(0).successfulPaymentAmount());
    }
    @Test void locationFilter() {
        ownOrder("DISPENSED",START); order(tenant,secondMachine,secondSlot,product,"FAILED",START);
        assertEquals(1,dashboard.getOrders(null,null,DAY,DAY,location).total());
        assertEquals(1,reports.getOrderReport(DAY,DAY,ReportGroupBy.DAY,null,null,secondLocation).total());
    }
    @Test void machineFilterAndMismatch() {
        assertEquals(1,dashboard.getMachines(null,machine,location).total());
        assertThrows(ResourceNotFoundException.class,()->dashboard.getMachines(null,machine,secondLocation));
    }
    @Test void rejectsCrossTenantScope() {
        assertThrows(AccessDeniedException.class,()->dashboard.getMachines(other,null,null));
        assertThrows(AccessDeniedException.class,()->dashboard.getMachines(null,foreignMachine,null));
        assertThrows(AccessDeniedException.class,()->dashboard.getMachines(null,null,foreignLocation));
    }
    @Test void halfOpenTimeRange() {
        ownOrder("FAILED",START.minusSeconds(1)); ownOrder("DISPENSED",START);
        ownOrder("DISPENSED",END.minusSeconds(1)); ownOrder("FAILED",END);
        var r=reports.getOrderReport(DAY,DAY,ReportGroupBy.DAY,null,null,null);
        assertEquals(2,r.total()); assertEquals("2026-02-01",r.items().get(0).date());
    }
    @Test void inventoryClassification() {
        slot(machine,product,2,0,"EMPTY"); slot(machine,product,3,10,"LOW_STOCK"); slot(machine,null,4,0,"DISABLED");
        var r=dashboard.getInventory(null,machine,location);
        assertEquals(4,r.totalSlots()); assertEquals(1,r.healthySlots()); assertEquals(1,r.emptySlots());
        assertEquals(1,r.lowStockSlots()); assertEquals(1,r.unassignedOrInactiveSlots()); assertEquals(2,r.refillNeeded().size());
    }
    @Test void alertCounts() {
        insert("alerts","tenant_id",tenant,"machine_id",machine,"alert_type","LOW_STOCK","title","fixture","severity","WARNING","status","OPEN","triggered_at",START);
        insert("alerts","tenant_id",tenant,"machine_id",secondMachine,"alert_type","LOW_STOCK","title","fixture","severity","WARNING","status","RESOLVED","triggered_at",START);
        var r=dashboard.getAlerts(null,null,location); assertEquals(1,r.total()); assertEquals(1,r.open());
    }
    @Test void technicianOnlyOwnMaintenanceAndNoReporting() {
        insert("maintenance_tickets","tenant_id",tenant,"machine_id",machine,"assigned_to_user_id",technician,"title","own","status","OPEN","opened_at",START);
        insert("maintenance_tickets","tenant_id",tenant,"machine_id",machine,"assigned_to_user_id",anotherTechnician,"title","other","status","OPEN","opened_at",START);
        login("TECHNICIAN",tenant,technician);
        var r=dashboard.getOverview(null,null,DAY,DAY,null);
        assertNotNull(r.machines()); assertNotNull(r.dispense()); assertNull(r.revenue()); assertNull(r.orders());
        assertEquals(1,r.maintenance().total()); assertEquals(1,r.maintenance().assignedToCurrentTechnician());
        assertThrows(AccessDeniedException.class,()->reports.getDispenseReport(DAY,DAY,ReportGroupBy.DAY,null,null,null));
    }
}
