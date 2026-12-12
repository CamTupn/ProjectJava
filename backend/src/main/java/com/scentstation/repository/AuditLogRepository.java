package com.scentstation.repository;

import com.scentstation.entity.AuditLog;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    boolean existsByTenantIdAndEntityTypeAndEntityIdAndActionIn(
            Long tenantId, String entityType, Long entityId, java.util.Collection<String> actions);

    @Query(value = """
            SELECT COUNT(*) FROM audit_logs
            WHERE tenant_id = :tenantId AND entity_type = 'DISPENSE_COMMAND'
              AND entity_id = :commandId AND action = 'SUBMIT_TECHNICAL_VERIFICATION'
              AND JSON_UNQUOTE(JSON_EXTRACT(new_values, '$.evidenceId')) = CAST(:logId AS CHAR)
            """, nativeQuery = true)
    long countTechnicalReportsForLog(@Param("tenantId") Long tenantId,
            @Param("commandId") Long commandId, @Param("logId") Long logId);

    java.util.List<AuditLog> findByTenantIdAndEntityTypeAndEntityIdAndActionInOrderByIdDesc(
            Long tenantId, String entityType, Long entityId, java.util.Collection<String> actions);

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:tenantId IS NULL OR a.tenantId = :tenantId)
              AND (:actorUserId IS NULL OR a.userId = :actorUserId)
              AND (:action IS NULL OR a.action = :action)
              AND (:entityType IS NULL OR a.entityType = :entityType)
              AND (:entityId IS NULL OR a.entityId = :entityId)
              AND (:fromTime IS NULL OR a.createdAt >= :fromTime)
              AND (:toTime IS NULL OR a.createdAt < :toTime)
            """)
    Page<AuditLog> search(
            @Param("tenantId") Long tenantId,
            @Param("actorUserId") Long actorUserId,
            @Param("action") String action,
            @Param("entityType") String entityType,
            @Param("entityId") Long entityId,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTime") LocalDateTime toTime,
            Pageable pageable
    );
}
