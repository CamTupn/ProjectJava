package com.scentstation.repository;

import com.scentstation.entity.SensorReading;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SensorReadingRepository
        extends JpaRepository<SensorReading, Long> {

    @Query("""
        SELECT s FROM SensorReading s
        WHERE s.machine.tenantId = :tenantId
          AND s.machine.id = :machineId
        ORDER BY s.recordedAt DESC, s.id DESC
        """)
    Page<SensorReading> findByTenantIdAndMachineIdOrderByRecordedAtDesc(
            @Param("tenantId") Long tenantId,
            @Param("machineId") Long machineId,
            Pageable pageable
    );
}