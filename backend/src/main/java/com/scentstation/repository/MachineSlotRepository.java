package com.scentstation.repository;

import com.scentstation.entity.MachineSlot;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface MachineSlotRepository extends JpaRepository<MachineSlot, Long> {

    @EntityGraph(attributePaths = {"machine", "product"})
    List<MachineSlot> findAllByMachine_IdOrderBySlotNumber(Long machineId);

    @Override
    @EntityGraph(attributePaths = {"machine", "product"})
    Optional<MachineSlot> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM MachineSlot s WHERE s.id = :id")
    Optional<MachineSlot> findByIdForUpdate(
                    @Param("id") Long id);

    @Query("""
                    SELECT s.machine.id, s.id
                    FROM MachineSlot s
                    ORDER BY s.machine.id ASC, s.id ASC
                    """)
    List<Object[]> findStockAlertCandidates();

    boolean existsByMachine_IdAndSlotNumber(
            Long machineId,
            Integer slotNumber
    );

    boolean existsByMachine_IdAndSlotNumberAndIdNot(
            Long machineId,
            Integer slotNumber,
            Long id
    );
}
