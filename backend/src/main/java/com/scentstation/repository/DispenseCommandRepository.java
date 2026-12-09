package com.scentstation.repository;

import com.scentstation.entity.DispenseCommand;
import com.scentstation.entity.DispenseCommandStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DispenseCommandRepository
        extends JpaRepository<DispenseCommand, Long> {

    @Override
    @EntityGraph(attributePaths = {"order", "machine", "slot"})
    Optional<DispenseCommand> findById(Long id);

    @Query("""
            SELECT MIN(e.occurredAt) FROM DeviceEvent e
            WHERE e.machine.id = :machineId AND e.eventType = 'ACK'
              AND e.message = :message
            """)
    java.time.LocalDateTime findFirstAckTime(@Param("machineId") Long machineId,
                                            @Param("message") String message);

    Optional<DispenseCommand> findByCommandToken(
            String commandToken
    );

    Optional<DispenseCommand> findByOrder_Id(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM DispenseCommand c
            WHERE c.id = :id
            """)
    Optional<DispenseCommand> findByIdForUpdate(
            @Param("id") Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM DispenseCommand c
            WHERE c.commandToken = :token
            """)
    Optional<DispenseCommand> findByTokenForUpdate(
            @Param("token") String token
    );

    boolean existsBySlot_IdAndStatusIn(
            Long slotId,
            Collection<DispenseCommandStatus> statuses
    );

    @EntityGraph(attributePaths = {
            "order", "machine", "slot"
    })
    List<DispenseCommand> findByStatusIn(
            Collection<DispenseCommandStatus> statuses
    );

    @EntityGraph(attributePaths = {
            "order", "machine", "slot"
    })
    List<DispenseCommand> findByMachine_IdAndStatus(
            Long machineId,
            DispenseCommandStatus status
    );

    @EntityGraph(attributePaths = {
            "order", "machine", "slot"
    })
    List<DispenseCommand> findByMachine_Id(
            Long machineId
    );

    @EntityGraph(attributePaths = {
            "order", "machine", "slot"
    })
    List<DispenseCommand> findByStatus(
            DispenseCommandStatus status
    );

    @EntityGraph(attributePaths = {
            "order", "machine", "slot"
    })
    List<DispenseCommand> findAllByOrderByCreatedAtDesc();

        interface DispatchCandidate {

        Long getMachineId();

        Long getSlotId();

        Long getOrderId();
        }

        @Query("""
                SELECT c.machine.id AS machineId,
                c.slot.id AS slotId,
                c.order.id AS orderId
                FROM DispenseCommand c
                WHERE c.id = :id
                AND c.status = :status
                AND c.order IS NOT NULL
                """)
        Optional<DispatchCandidate> findDispatchCandidate(
                @Param("id") Long id,
                @Param("status") DispenseCommandStatus status
        );
    @Query(value = """
            SELECT COUNT(*) FROM dispense_commands c
            LEFT JOIN dispense_executions e ON e.command_id = c.id
            WHERE c.slot_id = :slotId AND c.status = 'SUCCESS'
              AND NOT EXISTS (SELECT 1 FROM inventory_transactions t WHERE t.execution_id = e.id)
            """, nativeQuery = true)
    long countSuccessfulWithoutInventory(@Param("slotId") Long slotId);
}
