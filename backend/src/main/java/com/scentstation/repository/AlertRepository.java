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

    long countByTenantIdAndStatusIn(
            Long tenantId,
            Collection<AlertStatus> statuses
    );
}
