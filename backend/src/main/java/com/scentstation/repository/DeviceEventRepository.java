package com.scentstation.repository;

import com.scentstation.entity.DeviceEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DeviceEventRepository
        extends JpaRepository<DeviceEvent, Long> {

    @Query("""
        SELECT e FROM DeviceEvent e
        WHERE e.machine.id = :machineId AND e.eventType = 'RESULT'
          AND (e.message = :successMessage OR e.message = :failedMessage)
        ORDER BY e.occurredAt DESC, e.id DESC
        """)
    Page<DeviceEvent> findReconciliationEvidence(@Param("machineId") Long machineId,
            @Param("successMessage") String successMessage, @Param("failedMessage") String failedMessage, Pageable pageable);

    @Query("""
        SELECT e FROM DeviceEvent e
        WHERE e.machine.tenantId = :tenantId
          AND e.machine.id = :machineId
        ORDER BY e.occurredAt DESC, e.id DESC
        """)
    Page<DeviceEvent> findByTenantIdAndMachineIdOrderByOccurredAtDesc(
            @Param("tenantId") Long tenantId,
            @Param("machineId") Long machineId,
            Pageable pageable
    );
}
