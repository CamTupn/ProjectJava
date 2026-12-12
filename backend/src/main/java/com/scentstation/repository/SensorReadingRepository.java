package com.scentstation.repository;

import com.scentstation.entity.SensorReading;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SensorReadingRepository
        extends JpaRepository<SensorReading, Long> {

    @Query("""
        SELECT s FROM SensorReading s
        WHERE s.machine.id = :machineId AND s.slot.id = :slotId
          AND UPPER(TRIM(s.sensorType)) IN ('VOLUME','VOLUME_ML','LIQUID_LEVEL','LIQUID_VOLUME','MEASURED_VOLUME_ML','REMAINING_VOLUME_ML')
          AND LOWER(s.unit) = 'ml'
        ORDER BY s.recordedAt DESC, s.id DESC
        """)
    List<SensorReading> findLatestVolume(@Param("machineId") Long machineId,
            @Param("slotId") Long slotId, Pageable pageable);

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