package com.scentstation.integration;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.dto.request.*;
import com.scentstation.entity.*;
import com.scentstation.exception.*;
import com.scentstation.service.MaintenanceTicketService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.scentstation.entity.MaintenanceTicketStatus.*;

@SpringBootTest(properties={"dispense.scheduler.enabled=false","monitoring.scheduler.enabled=false","scentstation.mqtt.enabled=false"})
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named="RUN_INTEGRATION_TESTS",matches="true")
class MaintenanceIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {
    @Autowired JdbcTemplate jdbc;
    @Autowired MaintenanceTicketService service;
    @Autowired PlatformTransactionManager tx;
    long tenant,other,machine,secondMachine,foreignMachine,manager,tech,otherTech,foreignTech,inactive,alert,wrongAlert,foreignAlert;
    String suffix;
    long insert(String table,Object... pairs) {
        Map<String,Object> values=new LinkedHashMap<>(); for(int i=0;i<pairs.length;i+=2) values.put((String)pairs[i],pairs[i+1]);
        return new SimpleJdbcInsert(jdbc).withTableName(table).usingColumns(values.keySet().toArray(new String[0])).usingGeneratedKeyColumns("id").executeAndReturnKey(values).longValue();
    }
    long user(long tenantId,String label,String role,String state) {
        long id=insert("users","tenant_id",tenantId,"username",label+suffix,"email",label+suffix+"@example.test","password_hash","not-a-login-hash","full_name",label,"status",state);
        jdbc.update("INSERT INTO user_roles(user_id,role_id) SELECT ?,id FROM roles WHERE code=?",id,role);
        return id;
    }
    long machine(long tenantId,String label) { return insert("machines","tenant_id",tenantId,"machine_code",label+suffix,"serial_number","S"+label+suffix,"device_identity","D"+label+suffix,"connection_status","OFFLINE","operational_status","ACTIVE"); }
    long alert(long tenantId,long m) { return insert("alerts","tenant_id",tenantId,"machine_id",m,"alert_type","MACHINE_OFFLINE","title","Offline","status","OPEN"); }
    void login(long id,long tenantId,String role) {
        var p=new CurrentUserPrincipal(id,"test",tenantId,"IT",Set.of(role));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(p,null,List.of(new SimpleGrantedAuthority("ROLE_"+role))));
    }
    void manager() { login(manager,tenant,"OPERATIONS_MANAGER"); }
    void tech() { login(tech,tenant,"TECHNICIAN"); }
    @BeforeEach void setup() {
        assertEquals("scentstation_test",jdbc.queryForObject("SELECT DATABASE()",String.class));
        suffix=UUID.randomUUID().toString().substring(0,12);
        tenant=insert("tenants","code","MT"+suffix,"name","Maintenance IT","status","ACTIVE");
        other=insert("tenants","code","MO"+suffix,"name","Other IT","status","ACTIVE");
        machine=machine(tenant,"A"); secondMachine=machine(tenant,"B"); foreignMachine=machine(other,"C");
        manager=user(tenant,"mgr","OPERATIONS_MANAGER","ACTIVE"); tech=user(tenant,"tech","TECHNICIAN","ACTIVE"); otherTech=user(tenant,"tech2","TECHNICIAN","ACTIVE");
        foreignTech=user(other,"tech3","TECHNICIAN","ACTIVE"); inactive=user(tenant,"inactive","TECHNICIAN","INACTIVE");
        alert=alert(tenant,machine); wrongAlert=alert(tenant,secondMachine); foreignAlert=alert(other,foreignMachine); manager();
    }
    @AfterEach void cleanup() {
        SecurityContextHolder.clearContext();
        if(tenant==0) return;
        jdbc.update("DELETE FROM audit_logs WHERE tenant_id IN (?,?)",tenant,other);
        jdbc.update("DELETE l FROM maintenance_logs l JOIN maintenance_tickets t ON t.id=l.ticket_id WHERE t.tenant_id IN (?,?)",tenant,other);
        jdbc.update("DELETE FROM maintenance_tickets WHERE tenant_id IN (?,?)",tenant,other);
        jdbc.update("DELETE FROM alerts WHERE tenant_id IN (?,?)",tenant,other);
        jdbc.update("DELETE FROM machines WHERE tenant_id IN (?,?)",tenant,other);
        jdbc.update("DELETE FROM users WHERE tenant_id IN (?,?)",tenant,other);
        jdbc.update("DELETE FROM tenants WHERE id IN (?,?)",tenant,other);
    }
    long create(Long a) { return service.create(new CreateMaintenanceTicketRequest(machine,a,"Pump","Inspect pump","HIGH")).id(); }
    long assigned() { long id=create(null); service.assign(id,new AssignMaintenanceRequest(tech)); return id; }
    @Test void technicianOptionsOnlyReturnActiveTechniciansInOwnTenant() {
        manager();
        var ids=service.technicianOptions().stream().map(option -> option.id()).toList();
        assertEquals(2,ids.size());
        assertTrue(ids.contains(tech)); assertTrue(ids.contains(otherTech));
        assertFalse(ids.contains(foreignTech)); assertFalse(ids.contains(inactive)); assertFalse(ids.contains(manager));
    }
    @Test void technicianCannotLoadAssignmentOptions() {
        tech();
        assertThrows(org.springframework.security.access.AccessDeniedException.class,service::technicianOptions);
    }
    @Test void tenantFilterIsRestrictedToPlatformAdmin() {
        manager(); long first=create(null);
        long foreignManager=user(other,"mgr2","OPERATIONS_MANAGER","ACTIVE");
        login(foreignManager,other,"OPERATIONS_MANAGER");
        long second=service.create(new CreateMaintenanceTicketRequest(foreignMachine,null,"Foreign ticket","Inspect machine","HIGH")).id();
        var p=new CurrentUserPrincipal(manager,"test",null,null,Set.of("PLATFORM_SUPER_ADMIN"));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(p,null,List.of(new SimpleGrantedAuthority("ROLE_PLATFORM_SUPER_ADMIN"))));
        var firstTenant=service.list(tenant,null,null,null,null,null,null,Pageable.unpaged());
        assertEquals(1,firstTenant.getTotalElements()); assertEquals(first,firstTenant.getContent().get(0).id());
        var secondTenant=service.list(other,null,null,null,null,null,null,Pageable.unpaged());
        assertEquals(1,secondTenant.getTotalElements()); assertEquals(second,secondTenant.getContent().get(0).id());
        manager();
        assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.list(other,null,null,null,null,null,null,Pageable.unpaged()));
    }
    @Test void detailSupportsLegacyAlertTypes() {
        for (String legacyType : List.of("MACHINE_CONNECTION", "HARDWARE_ERROR")) {
            long linkedAlert = alert(tenant,machine);
            long id = create(linkedAlert);
            jdbc.update("UPDATE alerts SET alert_type=? WHERE id=?",legacyType,linkedAlert);
            var detail = service.detail(id);
            assertNotNull(detail.alert());
            assertEquals(linkedAlert,detail.alert().id());
            assertEquals("Offline",detail.alert().title());
            assertEquals("OPEN",detail.alert().status());
            assertEquals(1,service.history(id,Pageable.unpaged()).getTotalElements());
        }
    }
    @Test void workflowAndIsolation() {
        long id=create(alert); assertEquals(OPEN,service.detail(id).status());
        service.assign(id,new AssignMaintenanceRequest(otherTech)); service.assign(id,new AssignMaintenanceRequest(tech));
        login(otherTech,tenant,"TECHNICIAN"); assertThrows(ResourceNotFoundException.class,()->service.detail(id)); assertThrows(ResourceNotFoundException.class,()->service.history(id,Pageable.unpaged())); assertThrows(ResourceNotFoundException.class,()->service.start(id));
        tech(); assertEquals(0,service.list(null,null,otherTech,null,null,null,Pageable.unpaged()).getTotalElements());
        assertEquals(1,service.list(machine,OPEN,tech,MaintenancePriority.HIGH,null,null,PageRequest.of(0,1)).getTotalElements());
        service.start(id); service.addLog(id,new MaintenanceLogRequest("Inspect")); service.addLog(id,new MaintenanceLogRequest("Repair"));
        assertEquals(RESOLVED,service.resolve(id,new ResolveMaintenanceRequest("Repaired","Working")).status());
        assertEquals("Working",service.detail(id).result()); assertThrows(ResourceConflictException.class,()->service.start(id));
        manager(); assertEquals(CLOSED,service.close(id,new CloseMaintenanceRequest("Verified")).status());
        var history=service.history(id,Pageable.unpaged()).getContent(); assertEquals(List.of("CREATE","ASSIGN","ASSIGN","START","WORK_LOG","WORK_LOG","RESOLVE","CLOSE"),history.stream().map(l->l.action()).toList());
        assertEquals(tech,history.get(3).performedByUserId()); assertEquals(manager,history.get(7).performedByUserId());
        assertEquals(8L,jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs WHERE tenant_id=? AND entity_type='MAINTENANCE_TICKET' AND entity_id=?",Long.class,tenant,id));
        assertEquals("OPEN",jdbc.queryForObject("SELECT status FROM alerts WHERE id=?",String.class,alert));
        assertEquals("OFFLINE",jdbc.queryForObject("SELECT connection_status FROM machines WHERE id=?",String.class,machine));
        login(foreignTech,other,"TECHNICIAN"); assertThrows(ResourceNotFoundException.class,()->service.detail(id)); assertEquals(0,service.list(null,null,null,null,null,null,Pageable.unpaged()).getTotalElements());
    }
    @Test void platformReadAcrossTenantsWithoutWritePermission() {
        long first=create(null);
        login(manager,other,"OPERATIONS_MANAGER");
        long second=service.create(new CreateMaintenanceTicketRequest(foreignMachine,null,"Pump","Inspect","HIGH")).id();
        var p=new CurrentUserPrincipal(manager,"test",null,null,Set.of("PLATFORM_SUPER_ADMIN"));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(p,null,List.of(new SimpleGrantedAuthority("ROLE_PLATFORM_SUPER_ADMIN"))));
        assertEquals(tenant,service.detail(first).tenantId());
        assertEquals(other,service.detail(second).tenantId());
        assertEquals(1,service.history(first,Pageable.unpaged()).getTotalElements());
        assertEquals(1,service.history(second,Pageable.unpaged()).getTotalElements());
        assertEquals(1,service.list(machine,null,null,null,null,null,Pageable.unpaged()).getTotalElements());
        assertEquals(1,service.list(foreignMachine,null,null,null,null,null,Pageable.unpaged()).getTotalElements());
        assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.cancel(first,new CancelMaintenanceRequest("Denied")));
        manager();
        assertThrows(ResourceNotFoundException.class,()->service.detail(second));
        assertThrows(ResourceNotFoundException.class,()->service.history(second,Pageable.unpaged()));
        assertEquals(0,service.list(foreignMachine,null,null,null,null,null,Pageable.unpaged()).getTotalElements());
    }
    @Test void invalidReferencesAndAssign() {
        assertThrows(ResourceNotFoundException.class,()->service.create(new CreateMaintenanceTicketRequest(Long.MAX_VALUE,null,"X","Y",null)));
        assertThrows(ResourceNotFoundException.class,()->service.create(new CreateMaintenanceTicketRequest(foreignMachine,null,"X","Y",null)));
        assertThrows(ResourceNotFoundException.class,()->create(Long.MAX_VALUE)); assertThrows(ResourceNotFoundException.class,()->create(foreignAlert));
        assertThrows(IllegalArgumentException.class,()->create(wrongAlert));
        long id=create(null); assertThrows(IllegalArgumentException.class,()->service.assign(id,new AssignMaintenanceRequest(manager)));
        assertThrows(IllegalArgumentException.class,()->service.assign(id,new AssignMaintenanceRequest(inactive)));
        assertThrows(ResourceNotFoundException.class,()->service.assign(id,new AssignMaintenanceRequest(foreignTech)));
        service.cancel(id,new CancelMaintenanceRequest("Duplicate")); assertThrows(ResourceConflictException.class,()->service.assign(id,new AssignMaintenanceRequest(tech)));
        assertEquals(2,service.history(id,Pageable.unpaged()).getTotalElements());
    }
    @Test void rollbackRemovesTicketAndLog() {
        long id=assigned(); tech();
        new TransactionTemplate(tx).executeWithoutResult(s->{ service.start(id); s.setRollbackOnly(); });
        assertEquals(OPEN,service.detail(id).status()); assertEquals(2,service.history(id,Pageable.unpaged()).getTotalElements());
        assertEquals(0L,jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs WHERE tenant_id=? AND entity_type='MAINTENANCE_TICKET' AND entity_id=? AND action='START_MAINTENANCE'",Long.class,tenant,id));
    }
    @Test void concurrentStartOnlyOneSucceeds() throws Exception {
        long id=assigned(); CountDownLatch gate=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            Callable<Boolean> action=()->{tech(); try {gate.await(5,TimeUnit.SECONDS); service.start(id); return true;} catch(ResourceConflictException ex){return false;} finally {SecurityContextHolder.clearContext();}};
            var a=pool.submit(action); var b=pool.submit(action); gate.countDown(); assertNotEquals(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));
        }
        manager(); assertEquals(1L,jdbc.queryForObject("SELECT COUNT(*) FROM maintenance_logs WHERE ticket_id=? AND action='START'",Long.class,id));
    }
}
