package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.request.AuditLogFilterRequest;
import com.scentstation.dto.response.AuditLogResponse;
import com.scentstation.entity.AuditAction;
import com.scentstation.entity.AuditLog;
import com.scentstation.entity.Role;
import com.scentstation.entity.User;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.AuditLogRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class AuditLogService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;
    private static final int MAX_JSON_LENGTH = 8192;

    private static final Set<String> READ_ROLES = Set.of(
            "PLATFORM_SUPER_ADMIN",
            "BRAND_ADMIN"
    );

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "id",
            "action",
            "entityType"
    );

    private static final Set<String> FORBIDDEN_KEYS = Set.of(
            "password",
            "passwordhash",
            "password_hash",
            "jwt",
            "token",
            "accesstoken",
            "refreshtoken",
            "secret",
            "apisecret",
            "authorization",
            "credentials",
            "mqttpassword",
            "dbpassword",
            "rawbody",
            "email"
    );

    private static final Map<AuditAction, Set<String>> OLD_SNAPSHOT_WHITELIST = Map.of(
            AuditAction.CREATE_USER, Set.of(),
            AuditAction.CHANGE_USER_STATUS, Set.of("status"),
            AuditAction.REFILL_SLOT, Set.of("volumeMl")
    );

    private static final Map<AuditAction, Set<String>> NEW_SNAPSHOT_WHITELIST = Map.of(
            AuditAction.CREATE_USER, Set.of("userId", "status", "roleIds"),
            AuditAction.CHANGE_USER_STATUS, Set.of("status"),
            AuditAction.REFILL_SLOT, Set.of("volumeMl", "addedMl", "machineId", "refillId")
    );

    private final AuditLogRepository auditLogRepository;
    private final CurrentUserService currentUserService;
    private final ObjectMapper objectMapper;

    public AuditLogService(
            AuditLogRepository auditLogRepository,
            CurrentUserService currentUserService
    ) {
        this.auditLogRepository = auditLogRepository;
        this.currentUserService = currentUserService;
        this.objectMapper = new ObjectMapper();
    }

    // ------------------------------------------------------------------
    // Internal write API (joins caller's business transaction)
    // ------------------------------------------------------------------

    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog recordUserCreated(User createdUser) {
        if (createdUser == null || createdUser.getId() == null) {
            throw new IllegalArgumentException("Created user with persisted ID is required for audit");
        }
        Long actorUserId = resolveTrustedActorUserId();
        Long tenantId = createdUser.getTenant() != null ? createdUser.getTenant().getId() : null;

        List<Long> roleIds = createdUser.getRoles() == null
                ? List.of()
                : createdUser.getRoles().stream()
                        .map(Role::getId)
                        .filter(Objects::nonNull)
                        .sorted()
                        .toList();

        Map<String, Object> newValues = new LinkedHashMap<>();
        newValues.put("userId", createdUser.getId());
        newValues.put("status", createdUser.getStatus());
        newValues.put("roleIds", roleIds);

        return recordInternal(
                AuditAction.CREATE_USER,
                AuditAction.ENTITY_USER,
                createdUser.getId(),
                tenantId,
                actorUserId,
                null,
                newValues
        );
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog recordUserStatusChanged(User targetUser, String oldStatus, String newStatus) {
        if (targetUser == null || targetUser.getId() == null) {
            throw new IllegalArgumentException("Target user with persisted ID is required for audit");
        }
        if (Objects.equals(oldStatus, newStatus)) {
            throw new IllegalArgumentException("Status must actually change before recording audit");
        }
        Long actorUserId = resolveTrustedActorUserId();
        Long tenantId = targetUser.getTenant() != null ? targetUser.getTenant().getId() : null;

        Map<String, Object> oldValues = Map.of("status", oldStatus);
        Map<String, Object> newValues = Map.of("status", newStatus);

        return recordInternal(
                AuditAction.CHANGE_USER_STATUS,
                AuditAction.ENTITY_USER,
                targetUser.getId(),
                tenantId,
                actorUserId,
                oldValues,
                newValues
        );
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog recordSlotRefilled(
            Long tenantId,
            Long machineId,
            Long slotId,
            Long refillId,
            BigDecimal previousVolumeMl,
            BigDecimal newVolumeMl,
            BigDecimal addedMl
    ) {
        if (slotId == null || machineId == null) {
            throw new IllegalArgumentException("slotId and machineId are required for refill audit");
        }
        Long actorUserId = resolveTrustedActorUserId();

        Map<String, Object> oldValues = new LinkedHashMap<>();
        oldValues.put("volumeMl", previousVolumeMl);

        Map<String, Object> newValues = new LinkedHashMap<>();
        newValues.put("volumeMl", newVolumeMl);
        newValues.put("addedMl", addedMl);
        newValues.put("machineId", machineId);
        if (refillId != null) {
            newValues.put("refillId", refillId);
        }

        return recordInternal(
                AuditAction.REFILL_SLOT,
                AuditAction.ENTITY_MACHINE_SLOT,
                slotId,
                tenantId,
                actorUserId,
                oldValues,
                newValues
        );
    }

    /**
     * Internal generic recorder enforcing per-action whitelists and transaction consistency.
     * Never pass raw entities, request bodies, credentials, or secrets.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog record(
            AuditAction action,
            String entityType,
            Long entityId,
            Long tenantId,
            Long actorUserId,
            Map<String, Object> oldValues,
            Map<String, Object> newValues
    ) {
        return recordInternal(action, entityType, entityId, tenantId, actorUserId, oldValues, newValues);
    }

    private AuditLog recordInternal(
            AuditAction action,
            String entityType,
            Long entityId,
            Long tenantId,
            Long actorUserId,
            Map<String, Object> oldValues,
            Map<String, Object> newValues
    ) {
        if (action == null) {
            throw new IllegalArgumentException("Audit action is required");
        }
        if (entityType == null || entityType.isBlank() || entityType.length() > 100) {
            throw new IllegalArgumentException("Valid entityType is required");
        }

        Map<String, Object> sanitizedOld = sanitizeSnapshot(
                oldValues,
                OLD_SNAPSHOT_WHITELIST.getOrDefault(action, Set.of())
        );
        Map<String, Object> sanitizedNew = sanitizeSnapshot(
                newValues,
                NEW_SNAPSHOT_WHITELIST.getOrDefault(action, Set.of())
        );

        AuditLog entry = new AuditLog();
        entry.setTenantId(tenantId);
        entry.setUserId(actorUserId);
        entry.setAction(action.name());
        entry.setEntityType(entityType.trim().toUpperCase(Locale.ROOT));
        entry.setEntityId(entityId);
        entry.setOldValues(serializeJson(sanitizedOld));
        entry.setNewValues(serializeJson(sanitizedNew));

        return auditLogRepository.saveAndFlush(entry);
    }

    // ------------------------------------------------------------------
    // Read API (RBAC + tenant isolation)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(AuditLogFilterRequest filter) {
        CurrentUserPrincipal current = requireReadRole();

        Long scopedTenantId = resolveScopedTenantIdForList(current, filter != null ? filter.tenantId() : null);
        String normalizedAction = normalizeAndValidateAction(filter != null ? filter.action() : null);
        String normalizedEntityType = normalizeEntityType(filter != null ? filter.entityType() : null);

        if (filter != null && filter.from() != null && filter.to() != null
                && !filter.from().isBefore(filter.to())) {
            throw new IllegalArgumentException("'from' must be strictly before 'to'");
        }

        Pageable pageable = buildPageable(
                filter != null ? filter.page() : null,
                filter != null ? filter.size() : null,
                filter != null ? filter.sort() : null
        );

        return auditLogRepository.search(
                scopedTenantId,
                filter != null ? filter.actorUserId() : null,
                normalizedAction,
                normalizedEntityType,
                filter != null ? filter.entityId() : null,
                filter != null ? filter.from() : null,
                filter != null ? filter.to() : null,
                pageable
        ).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public AuditLogResponse getAuditLogById(Long id) {
        CurrentUserPrincipal current = requireReadRole();
        AuditLog log = auditLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Audit log not found with ID: " + id));

        if (!current.isPlatformSuperAdmin()) {
            if (current.tenantId() == null
                    || log.getTenantId() == null
                    || !current.tenantId().equals(log.getTenantId())) {
                throw new AccessDeniedException("You do not have permission to access this audit log");
            }
        }

        return toResponse(log);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Long resolveTrustedActorUserId() {
        CurrentUserPrincipal principal = currentUserService.getCurrentUser();
        return principal != null ? principal.userId() : null;
    }

    private CurrentUserPrincipal requireReadRole() {
        CurrentUserPrincipal current = currentUserService.getCurrentUser();
        if (READ_ROLES.stream().noneMatch(current::hasRole)) {
            throw new AccessDeniedException("You do not have permission to view audit logs");
        }
        return current;
    }

    private Long resolveScopedTenantIdForList(CurrentUserPrincipal current, Long requestedTenantId) {
        if (current.isPlatformSuperAdmin()) {
            return requestedTenantId;
        }
        if (current.tenantId() == null) {
            throw new AccessDeniedException("Current user does not belong to a tenant");
        }
        if (requestedTenantId != null && !current.tenantId().equals(requestedTenantId)) {
            throw new AccessDeniedException("You cannot view audit logs of another tenant");
        }
        return current.tenantId();
    }

    private String normalizeAndValidateAction(String action) {
        if (action == null || action.isBlank()) {
            return null;
        }
        String normalized = action.trim().toUpperCase(Locale.ROOT);
        try {
            AuditAction.valueOf(normalized);
            return normalized;
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid audit action: " + action.trim());
        }
    }

    private String normalizeEntityType(String entityType) {
        if (entityType == null || entityType.isBlank()) {
            return null;
        }
        String normalized = entityType.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() > 100) {
            throw new IllegalArgumentException("entityType must not exceed 100 characters");
        }
        return normalized;
    }

    private Pageable buildPageable(Integer page, Integer size, String sortParam) {
        int pageNumber = page == null ? DEFAULT_PAGE : page;
        int pageSize = size == null ? DEFAULT_SIZE : size;

        if (pageNumber < 0) {
            throw new IllegalArgumentException("page must be greater than or equal to 0");
        }
        if (pageSize < 1 || pageSize > MAX_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_SIZE);
        }

        Sort sort = parseSort(sortParam);
        return PageRequest.of(pageNumber, pageSize, sort);
    }

    private Sort parseSort(String sortParam) {
        Sort defaultSort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        if (sortParam == null || sortParam.isBlank()) {
            return defaultSort;
        }

        String[] parts = sortParam.trim().split(",");
        String field = parts[0].trim();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new IllegalArgumentException("Unsupported sort field: " + field);
        }

        Sort.Direction direction = Sort.Direction.DESC;
        if (parts.length > 1 && !parts[1].isBlank()) {
            String dir = parts[1].trim().toUpperCase(Locale.ROOT);
            if ("ASC".equals(dir)) {
                direction = Sort.Direction.ASC;
            } else if (!"DESC".equals(dir)) {
                throw new IllegalArgumentException("Unsupported sort direction: " + parts[1].trim());
            }
        }

        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(direction, field));
        if (!"id".equals(field)) {
            orders.add(Sort.Order.desc("id"));
        }
        return Sort.by(orders);
    }

    private Map<String, Object> sanitizeSnapshot(
            Map<String, Object> raw,
            Set<String> allowedKeys
    ) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        Map<String, Object> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : raw.entrySet()) {
            String key = entry.getKey();
            if (key == null) {
                continue;
            }
            String lowerKey = key.toLowerCase(Locale.ROOT);
            if (FORBIDDEN_KEYS.contains(lowerKey) || !allowedKeys.contains(key)) {
                continue;
            }
            filtered.put(key, sanitizeValue(entry.getValue()));
        }
        return filtered.isEmpty() ? null : filtered;
    }

    private Object sanitizeValue(Object value) {
        if (value == null || value instanceof Number || value instanceof Boolean) {
            return value;
        }
        if (value instanceof String str) {
            return str;
        }
        if (value instanceof Enum<?> enumVal) {
            return enumVal.name();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(this::sanitizeValue).toList();
        }
        throw new IllegalArgumentException("Unsupported audit snapshot value type");
    }

    private String serializeJson(Map<String, Object> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(values);
            if (json.length() > MAX_JSON_LENGTH) {
                throw new IllegalArgumentException("Audit snapshot exceeds maximum allowed size");
            }
            return json;
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new IllegalStateException("Failed to serialize audit snapshot");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> deserializeJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return Collections.unmodifiableMap(objectMapper.readValue(json, LinkedHashMap.class));
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getTenantId(),
                log.getUserId(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                deserializeJson(log.getOldValues()),
                deserializeJson(log.getNewValues()),
                log.getCreatedAt()
        );
    }
}
