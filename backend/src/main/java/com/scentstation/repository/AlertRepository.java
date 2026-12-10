package com.scentstation.repository;

import com.scentstation.entity.Alert;
import com.scentstation.entity.AlertStatus;
import com.scentstation.entity.AlertType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {

    interface MaintenanceAlertView {
        Long getId();
        Long getMachineId();
        String getTitle();
        String getStatus();
    }

    // Only read fields needed by maintenance; legacy alert types need not be hydrated.
    @Query(value = """
            SELECT id AS id, machine_id AS machineId, title AS title, status AS status
            FROM alerts WHERE id = :id AND tenant_id = :tenantId
            """, nativeQuery = true)
    Optional<MaintenanceAlertView> findMaintenanceAlert(
            @Param("id") Long id, @Param("tenantId") Long tenantId);


        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        SELECT a FROM Alert a
                        WHERE a.machine.id = :machineId
                          AND a.type = :type
                          AND (
                              (:slotId IS NULL AND a.slot IS NULL)
                              OR a.slot.id = :slotId
                          )
                          AND a.status IN :statuses
                        """)
        List<Alert> findActiveAlertsForUpdate(
                        @Param("machineId") Long machineId,
                        @Param("slotId") Long slotId,
                        @Param("type") AlertType type,
                        @Param("statuses") Collection<AlertStatus> statuses);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        SELECT a FROM Alert a
                        WHERE a.id = :id
                          AND a.tenantId = :tenantId
                        """)
        Optional<Alert> findByIdAndTenantIdForUpdate(
                        @Param("id") Long id,
                        @Param("tenantId") Long tenantId);

    boolean existsByMachineIdAndTypeAndSlotIdAndStatusIn(
            Long machineId,
            AlertType type,
            Long slotId,
            Collection<AlertStatus> statuses
    );

    List<Alert> findByMachineIdAndTypeAndStatusIn(
            Long machineId,
            AlertType type,
            Collection<AlertStatus> statuses
    );

    Optional<Alert> findByIdAndTenantId(
            Long id,
            Long tenantId
    );

    Page<Alert> findByTenantIdOrderByCreatedAtDesc(
            Long tenantId,
            Pageable pageable
    );

    Page<Alert> findByTenantIdAndStatusOrderByCreatedAtDesc(
            Long tenantId,
            AlertStatus status,
            Pageable pageable
    );

    Page<Alert> findByTenantIdAndMachineIdOrderByCreatedAtDesc(
            Long tenantId,
            Long machineId,
            Pageable pageable
    );

    Page<Alert> findByTenantIdAndMachineIdAndStatusOrderByCreatedAtDesc(
            Long tenantId,
            Long machineId,
            AlertStatus status,
            Pageable pageable
    );

    @Query("""
        SELECT a FROM Alert a LEFT JOIN a.machine m LEFT JOIN m.location l
        WHERE a.tenantId = :tenantId
          AND (:machineId IS NULL OR m.id = :machineId)
          AND (:locationId IS NULL OR l.id = :locationId)
          AND (:status IS NULL OR a.status = :status)
          AND (:type IS NULL OR a.type = :type)
          AND (:severity IS NULL OR a.severity = :severity)
          AND (:search IS NULL OR LOWER(a.title) LIKE :search OR LOWER(a.message) LIKE :search
               OR LOWER(m.machineCode) LIKE :search OR LOWER(l.name) LIKE :search OR a.id = :searchId)
        ORDER BY a.createdAt DESC, a.id DESC
        """)
    Page<Alert> searchAlerts(@Param("tenantId") Long tenantId, @Param("status") AlertStatus status,
        @Param("machineId") Long machineId, @Param("locationId") Long locationId,
        @Param("type") AlertType type, @Param("severity") String severity,
        @Param("search") String search, @Param("searchId") Long searchId, Pageable pageable);

    @Query("""
        SELECT new com.scentstation.dto.response.AlertMachineOption(m.id, m.machineCode, l.id, l.name)
        FROM Machine m LEFT JOIN m.location l WHERE m.tenantId = :tenantId ORDER BY m.machineCode
        """)
    List<com.scentstation.dto.response.AlertMachineOption> alertMachineOptions(@Param("tenantId") Long tenantId);

    long countByTenantIdAndStatusIn(
            Long tenantId,
            Collection<AlertStatus> statuses
    );
}
