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
    @Query("SELECT c FROM DispenseCommand c WHERE c.order.id = :orderId")
    Optional<DispenseCommand> findByOrderIdForUpdate(@Param("orderId") Long orderId);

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

    @Query("""
            SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END
            FROM DispenseCommand c WHERE c.slot.id = :slotId AND c.status IN :statuses
              AND NOT (c.status = com.scentstation.entity.DispenseCommandStatus.UNCERTAIN AND EXISTS (
                SELECT a.id FROM AuditLog a WHERE a.entityType = 'DISPENSE_COMMAND'
                  AND a.entityId = c.id AND a.tenantId = c.machine.tenantId
                  AND a.action = 'RECOVER_UNCERTAIN_SLOT'))
            """)
    boolean existsBySlot_IdAndStatusIn(
            @Param("slotId") Long slotId,
            @Param("statuses") Collection<DispenseCommandStatus> statuses
    );

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM AuditLog a WHERE a.entityType = 'DISPENSE_COMMAND'
              AND a.entityId = :commandId AND a.tenantId = :tenantId
              AND a.action = 'RECOVER_UNCERTAIN_SLOT'
            """)
    boolean isSlotRecoveryRecorded(@Param("commandId") Long commandId, @Param("tenantId") Long tenantId);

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
    /** Scalar lookup avoids loading a stale command before acquiring its write lock. */
    @Query("""
            SELECT c.machine.id AS machineId, c.slot.id AS slotId, o.id AS orderId
            FROM DispenseCommand c LEFT JOIN c.order o WHERE c.id = :id
            """)
    Optional<DispatchCandidate> findReconciliationCandidate(@Param("id") Long id);

    /** Read only IDs before acquiring locks in the common machine/slot/order/command order. */
    @Query("""
            SELECT c.machine.id AS machineId, c.slot.id AS slotId, o.id AS orderId
            FROM DispenseCommand c LEFT JOIN c.order o WHERE c.commandToken = :token
            """)
    Optional<DispatchCandidate> findResultCandidate(@Param("token") String token);

    @Query(value = """
            SELECT COUNT(*) FROM dispense_commands c
            LEFT JOIN dispense_executions e ON e.command_id = c.id
            WHERE c.slot_id = :slotId AND c.status = 'SUCCESS'
              AND NOT EXISTS (SELECT 1 FROM inventory_transactions t WHERE t.execution_id = e.id)
            """, nativeQuery = true)
    long countSuccessfulWithoutInventory(@Param("slotId") Long slotId);
}
