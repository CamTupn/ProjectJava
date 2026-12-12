package com.scentstation.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scentstation.common.security.*;
import com.scentstation.dto.request.*;
import com.scentstation.dto.response.*;
import com.scentstation.entity.*;
import com.scentstation.exception.*;
import com.scentstation.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import static com.scentstation.entity.MaintenanceTicketStatus.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class MaintenanceTicketService {
    private final MaintenanceTicketRepository tickets;
    private final MaintenanceLogRepository logs;
    private final MachineRepository machines;
    private final AlertRepository alerts;
    private final UserRepository users;
    private final CurrentUserService current;
    private final AuditLogService auditLogService;
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Set<String> SORT_FIELDS = Set.of("id", "openedAt", "createdAt", "updatedAt", "priority", "status", "machineId", "assignedToUserId", "startedAt", "resolvedAt", "title");

    private LocalDateTime now() { return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS); }
    private CurrentUserPrincipal actor() {
        CurrentUserPrincipal p = current.getCurrentUser();
        if (p.tenantId()==null || p.userId()==null || p.isPlatformSuperAdmin()) throw new AccessDeniedException("Tenant role required");
        return p;
    }
    private CurrentUserPrincipal require(String role) {
        CurrentUserPrincipal p = actor();
        if (!p.hasRole(role)) throw new AccessDeniedException("Role required: " + role);
        return p;
    }
    private CurrentUserPrincipal reader() {
        CurrentUserPrincipal p = current.getCurrentUser();
        if (p.userId()==null) throw new AccessDeniedException("User required");
        if (p.isPlatformSuperAdmin()) return p;
        if (p.tenantId()==null) throw new AccessDeniedException("Tenant role required");
        if (!p.hasRole("BRAND_ADMIN") && !p.hasRole("OPERATIONS_MANAGER") && !p.hasRole("TECHNICIAN"))
            throw new AccessDeniedException("Maintenance read permission required");
        return p;
    }
    private boolean restricted(CurrentUserPrincipal p) {
        return !p.isPlatformSuperAdmin() && !p.hasRole("BRAND_ADMIN") && !p.hasRole("OPERATIONS_MANAGER");
    }
    private ResourceNotFoundException missing() { return new ResourceNotFoundException("Maintenance ticket not found"); }
    private MaintenanceTicket read(Long id, CurrentUserPrincipal p) {
        if (p.isPlatformSuperAdmin()) return tickets.findById(id).orElseThrow(this::missing);
        return (restricted(p) ? tickets.findByIdAndTenantIdAndAssignedToUserId(id,p.tenantId(),p.userId())
                : tickets.findByIdAndTenantId(id,p.tenantId())).orElseThrow(this::missing);
    }
    private MaintenanceTicket lock(Long id, CurrentUserPrincipal p, boolean technician) {
        return (technician ? tickets.lockForTechnician(id,p.tenantId(),p.userId())
                : tickets.lockForManager(id,p.tenantId())).orElseThrow(this::missing);
    }
    private void expect(MaintenanceTicket t, MaintenanceTicketStatus status) {
        if (t.getStatus()!=status) throw new ResourceConflictException("Action requires status " + status);
    }
    private String required(String value, int limit) {
        if (value==null || value.isBlank() || value.length()>limit) throw new IllegalArgumentException("Required text must contain 1 to " + limit + " characters");
        return value.trim();
    }
    private MaintenanceLog append(MaintenanceTicket t, CurrentUserPrincipal p, String action, Map<String,?> content) {
        MaintenanceLog l = new MaintenanceLog();
        l.setTicketId(t.getId()); l.setPerformedByUserId(p.userId()); l.setAction(action); l.setCreatedAt(now());
        try { l.setDescription(JSON.writeValueAsString(content)); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Cannot encode maintenance log",ex); }
        MaintenanceLog saved = logs.save(l);
        AuditAction auditAction = switch (action) {
            case "CREATE" -> AuditAction.CREATE_MAINTENANCE_TICKET;
            case "ASSIGN" -> AuditAction.ASSIGN_MAINTENANCE_TICKET;
            case "START" -> AuditAction.START_MAINTENANCE;
            case "WORK_LOG" -> AuditAction.ADD_MAINTENANCE_LOG;
            case "RESOLVE" -> AuditAction.RESOLVE_MAINTENANCE;
            case "CLOSE" -> AuditAction.CLOSE_MAINTENANCE_TICKET;
            case "CANCEL" -> AuditAction.CANCEL_MAINTENANCE_TICKET;
            default -> throw new IllegalArgumentException("Unsupported maintenance audit action");
        };
        Map<String,Object> before = new LinkedHashMap<>();
        Map<String,Object> after = new LinkedHashMap<>();
        if (!"ASSIGN".equals(action) && content.get("fromStatus") != null)
            before.put("maintenanceStatus", content.get("fromStatus"));
        after.put("maintenanceStatus", t.getStatus().name());
        if ("ASSIGN".equals(action)) {
            if (content.get("previousTechnicianId") != null)
                before.put("technicianId", content.get("previousTechnicianId"));
            after.put("technicianId", t.getAssignedToUserId());
        }
        auditLogService.record(auditAction, AuditAction.ENTITY_MAINTENANCE_TICKET,
                t.getId(), t.getTenantId(), p.userId(), before, after);
        return saved;
    }
    private Map<String,Object> transition(MaintenanceTicket t, MaintenanceTicketStatus target) {
        Map<String,Object> data = new LinkedHashMap<>();
        data.put("fromStatus",t.getStatus().name()); data.put("toStatus",target.name());
        t.setStatus(target); t.setUpdatedAt(now());
        return data;
    }
    @Transactional
    public MaintenanceTicketResponse create(CreateMaintenanceTicketRequest req) {
        return createForActor(req, require("OPERATIONS_MANAGER"));
    }
    MaintenanceTicketResponse requestVerification(Long commandId, Long machineId) {
        var p = actor();
        if (!p.hasRole("BRAND_ADMIN") && !p.hasRole("OPERATIONS_MANAGER")) throw new AccessDeniedException("Tenant manager required");
        String title = "[DISPENSE #" + commandId + "] Verification";
        return tickets.findFirstByTenantIdAndMachineIdAndTitleAndStatusNotOrderByIdDesc(p.tenantId(), machineId, title, CANCELLED)
                .map(t -> response(t,false)).orElseGet(() -> createForActor(new CreateMaintenanceTicketRequest(machineId, null, title,
                    "Investigate recorded dispense outcome. Record evidence in a WORK_LOG starting with [DISPENSE #" + commandId + "]. Do not repeat dispensing.", "HIGH"), p));
    }
    private MaintenanceTicketResponse createForActor(CreateMaintenanceTicketRequest req, CurrentUserPrincipal p) {
        if (req.machineId()==null || req.machineId()<=0) throw new IllegalArgumentException("machineId is required");
        var machine = machines.findById(req.machineId()).filter(m -> Objects.equals(m.getTenantId(),p.tenantId()))
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found"));
        if (req.alertId()!=null) {
            var a = alerts.findById(req.alertId()).filter(v -> Objects.equals(v.getTenantId(),p.tenantId()))
                    .orElseThrow(() -> new ResourceNotFoundException("Alert not found"));
            if (a.getMachine()==null || !Objects.equals(a.getMachine().getId(),machine.getId()))
                throw new IllegalArgumentException("Alert does not belong to machine");
        }
        var t = new MaintenanceTicket();
        t.setTenantId(p.tenantId()); t.setMachineId(machine.getId()); t.setAlertId(req.alertId()); t.setReportedByUserId(p.userId());
        t.setTitle(required(req.title(),200)); t.setDescription(required(req.description(),4000));
        t.setPriority(req.priority()==null ? MaintenancePriority.MEDIUM : MaintenancePriority.valueOf(req.priority()));
        t.setStatus(OPEN); var time=now(); t.setOpenedAt(time); t.setCreatedAt(time); t.setUpdatedAt(time);
        t=tickets.save(t);
        append(t,p,"CREATE",Map.of("toStatus","OPEN"));
        return response(t,false);
    }
    public Page<MaintenanceTicketResponse> list(Long machineId, MaintenanceTicketStatus status, Long technicianId,
            MaintenancePriority priority, LocalDateTime from, LocalDateTime to, Pageable pageable) {
        return list(null,machineId,status,technicianId,priority,from,to,pageable);
    }
    public Page<MaintenanceTicketResponse> list(Long tenantId, Long machineId, MaintenanceTicketStatus status,
            Long technicianId, MaintenancePriority priority, LocalDateTime from, LocalDateTime to, Pageable pageable) {
        var p=reader();
        if (tenantId!=null && !p.isPlatformSuperAdmin()) throw new AccessDeniedException("Only platform administrators can filter by tenant");
        if (tenantId!=null && tenantId<=0) throw new IllegalArgumentException("Invalid tenantId");
        if (from!=null && to!=null && from.isAfter(to)) throw new IllegalArgumentException("from must be <= to");
        Specification<MaintenanceTicket> scope = (root,q,cb) -> {
            List<Predicate> conditions=new ArrayList<>();
            if (!p.isPlatformSuperAdmin()) conditions.add(cb.equal(root.get("tenantId"),p.tenantId()));
            else if (tenantId!=null) conditions.add(cb.equal(root.get("tenantId"),tenantId));
            if (restricted(p)) conditions.add(cb.equal(root.get("assignedToUserId"),p.userId()));
            if (machineId!=null) conditions.add(cb.equal(root.get("machineId"),machineId));
            if (status!=null) conditions.add(cb.equal(root.get("status"),status));
            if (technicianId!=null) conditions.add(cb.equal(root.get("assignedToUserId"),technicianId));
            if (priority!=null) conditions.add(cb.equal(root.get("priority"),priority));
            if (from!=null) conditions.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("openedAt"),from));
            if (to!=null) conditions.add(cb.lessThanOrEqualTo(root.<LocalDateTime>get("openedAt"),to));
            return cb.and(conditions.toArray(Predicate[]::new));
        };
        return tickets.findAll(scope,stablePage(pageable)).map(t -> response(t,false));
    }
    public List<MaintenanceTicketResponse.UserSummary> technicianOptions() {
        var p=require("OPERATIONS_MANAGER");
        return users.findActiveTechniciansByTenantId(p.tenantId()).stream()
                .map(u -> new MaintenanceTicketResponse.UserSummary(u.getId(),u.getFullName())).toList();
    }
    private Pageable stablePage(Pageable page) {
        if (page.isUnpaged()) page=PageRequest.of(0,20);
        Sort sort=page.getSort().isSorted()?page.getSort():Sort.by(Sort.Direction.DESC,"openedAt");
        for (Sort.Order o:sort) if (!SORT_FIELDS.contains(o.getProperty())) throw new IllegalArgumentException("Unsupported sort field: "+o.getProperty());
        if (sort.getOrderFor("id")==null) sort=sort.and(Sort.by(Sort.Direction.DESC,"id"));
        return PageRequest.of(page.getPageNumber(),Math.min(page.getPageSize(),100),sort);
    }
    public MaintenanceTicketResponse detail(Long id) { return response(read(id,reader()),true); }
    @Transactional
    public MaintenanceTicketResponse assign(Long id, AssignMaintenanceRequest req) {
        var p=require("OPERATIONS_MANAGER"); var t=lock(id,p,false); expect(t,OPEN);
        if (req.technicianId()==null || req.technicianId()<=0) throw new IllegalArgumentException("technicianId required");
        var tech=users.findByIdAndTenant_Id(req.technicianId(),p.tenantId())
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found"));
        if (!"ACTIVE".equals(tech.getStatus()) || tech.getRoles().stream().noneMatch(role -> "TECHNICIAN".equals(role.getCode())))
            throw new IllegalArgumentException("Assignee must be an active technician");
        if (Objects.equals(t.getAssignedToUserId(),tech.getId())) throw new ResourceConflictException("Already assigned to this technician");
        var data=transition(t,OPEN); data.put("previousTechnicianId",t.getAssignedToUserId()); data.put("technicianId",tech.getId());
        t.setAssignedToUserId(tech.getId()); append(t,p,"ASSIGN",data); return response(t,false);
    }
    @Transactional
    public MaintenanceTicketResponse start(Long id) {
        var p=require("TECHNICIAN"); var t=lock(id,p,true); expect(t,OPEN);
        var data=transition(t,IN_PROGRESS); t.setStartedAt(now()); append(t,p,"START",data); return response(t,false);
    }
    @Transactional
    public MaintenanceLogResponse addLog(Long id, MaintenanceLogRequest req) {
        var p=require("TECHNICIAN"); var t=lock(id,p,true); expect(t,IN_PROGRESS);
        return logResponse(append(t,p,"WORK_LOG",Map.of("description",required(req.description(),4000),"status",IN_PROGRESS.name())),t.getTenantId());
    }
    @Transactional
    public MaintenanceTicketResponse resolve(Long id, ResolveMaintenanceRequest req) {
        var p=require("TECHNICIAN"); var t=lock(id,p,true); expect(t,IN_PROGRESS);
        String description=required(req.description(),4000), result=required(req.result(),4000);
        var data=transition(t,RESOLVED); t.setResolvedAt(now()); data.put("description",description); data.put("result",result);
        append(t,p,"RESOLVE",data); return response(t,true);
    }
    @Transactional
    public MaintenanceTicketResponse close(Long id, CloseMaintenanceRequest req) {
        var p=require("OPERATIONS_MANAGER"); var t=lock(id,p,false); expect(t,RESOLVED);
        String note=req==null?null:req.note();
        if (note!=null && note.length()>4000) throw new IllegalArgumentException("note too long");
        var data=transition(t,CLOSED); if (note!=null) data.put("note",note.trim());
        append(t,p,"CLOSE",data); return response(t,true);
    }
    @Transactional
    public MaintenanceTicketResponse cancel(Long id, CancelMaintenanceRequest req) {
        var p=require("OPERATIONS_MANAGER"); var t=lock(id,p,false); expect(t,OPEN);
        String reason=required(req.reason(),4000); var data=transition(t,CANCELLED); data.put("reason",reason);
        append(t,p,"CANCEL",data); return response(t,false);
    }
    public Page<MaintenanceLogResponse> history(Long id, Pageable pageable) {
        var p=reader(); var t=read(id,p);
        if (pageable.isUnpaged()) pageable=PageRequest.of(0,20);
        return logs.findScopedHistory(t.getId(),t.getTenantId(),restricted(p)?p.userId():null,PageRequest.of(pageable.getPageNumber(),Math.min(pageable.getPageSize(),100),Sort.by("createdAt","id"))).map(l -> logResponse(l,t.getTenantId()));
    }
    private MaintenanceLogResponse logResponse(MaintenanceLog l, Long tenantId) {
        var actor = userSummary(l.getPerformedByUserId(),tenantId);
        return new MaintenanceLogResponse(l.getId(),l.getTicketId(),l.getPerformedByUserId(),l.getAction(),l.getDescription(),l.getCreatedAt(),actor == null ? null : actor.fullName());
    }
    private MaintenanceTicketResponse.UserSummary userSummary(Long id, Long tenant) {
        return id==null?null:users.findByIdAndTenant_Id(id,tenant).map(u -> new MaintenanceTicketResponse.UserSummary(u.getId(),u.getFullName())).orElse(null);
    }
    private MaintenanceTicketResponse response(MaintenanceTicket t, boolean detail) {
        MaintenanceTicketResponse.MachineSummary machine=null;
        MaintenanceTicketResponse.AlertSummary alert=null;
        MaintenanceTicketResponse.UserSummary reporter=null,assignee=null;
        String description=null,result=null;
        if (detail) {
            machine=machines.findById(t.getMachineId()).filter(m -> Objects.equals(m.getTenantId(),t.getTenantId()))
                .map(m -> new MaintenanceTicketResponse.MachineSummary(m.getId(),m.getMachineCode())).orElse(null);
            if (t.getAlertId()!=null) alert=alerts.findMaintenanceAlert(t.getAlertId(),t.getTenantId()).filter(a -> Objects.equals(a.getMachineId(),t.getMachineId()))
                .map(a -> new MaintenanceTicketResponse.AlertSummary(a.getId(),a.getTitle(),a.getStatus())).orElse(null);
            reporter=userSummary(t.getReportedByUserId(),t.getTenantId()); assignee=userSummary(t.getAssignedToUserId(),t.getTenantId());
            var resolution=logs.findFirstByTicketIdAndActionOrderByCreatedAtDescIdDesc(t.getId(),"RESOLVE");
            if (resolution.isPresent() && resolution.get().getDescription()!=null) {
                try { var json=JSON.readTree(resolution.get().getDescription()); description=json.path("description").asText(null); result=json.path("result").asText(null); }
                catch (JsonProcessingException ex) { description=resolution.get().getDescription(); }
            }
        }
        return new MaintenanceTicketResponse(t.getId(),t.getTenantId(),t.getMachineId(),t.getAlertId(),t.getReportedByUserId(),t.getAssignedToUserId(),t.getTitle(),t.getDescription(),t.getPriority(),t.getStatus(),t.getOpenedAt(),t.getStartedAt(),t.getResolvedAt(),t.getCreatedAt(),t.getUpdatedAt(),machine,alert,reporter,assignee,description,result);
    }
}
