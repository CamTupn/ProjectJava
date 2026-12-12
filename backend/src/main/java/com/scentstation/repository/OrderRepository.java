package com.scentstation.repository;

import com.scentstation.entity.Order;
import com.scentstation.dto.response.OrderResponse;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;

public interface OrderRepository extends JpaRepository<Order, Long> {

    interface ReconciliationCandidate {
        Long getTenantId();
        Long getMachineId();
        Long getSlotId();
    }

    @Query("""
            SELECT o.tenantId AS tenantId, o.machineId AS machineId, o.slotId AS slotId
            FROM Order o WHERE o.id = :id
            """)
    Optional<ReconciliationCandidate> findReconciliationCandidate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT o FROM Order o
            WHERE (:tenantId IS NULL OR o.tenantId = :tenantId)
              AND (:machineId IS NULL OR o.machineId = :machineId)
              AND (:status IS NULL OR o.status = :status)
            ORDER BY o.id DESC
            """)
    List<Order> search(
            @Param("tenantId") Long tenantId,
            @Param("machineId") Long machineId,
            @Param("status") String status
    );

    Optional<Order> findByIdAndTenantId(
            Long id,
            Long tenantId
    );

    List<Order> findByStatusAndExpiresAtBefore(
            String status,
            LocalDateTime now
    );

    // CONCURRENCY & STOCK PROTECTION
    @Query("""
            SELECT COUNT(o)
            FROM Order o
            WHERE o.slotId = :slotId
              AND (
                    o.status IN ('PAID', 'DISPENSING')
                    OR (
                        o.status = 'PENDING_PAYMENT'
                        AND (
                            o.expiresAt IS NULL
                            OR o.expiresAt > :now
                        )
                    )
              )
            """)
    long countActiveOrdersBySlotId(
            @Param("slotId") Long slotId,
            @Param("now") LocalDateTime now
    );


    // RECOVERY & RECONCILIATION
    @Query("""
                    SELECT o
                    FROM Order o
                    WHERE o.status IN ('PAID', 'DISPENSING')
                      AND o.updatedAt <= :cutoff
                      AND NOT EXISTS (
                          SELECT c.id
                          FROM DispenseCommand c
                          WHERE c.order.id = o.id
                      )
                    ORDER BY o.updatedAt ASC, o.id ASC
                    """)
    List<Order> findStalledOrdersWithoutCommand(
                    @Param("cutoff") LocalDateTime cutoff,
                    Pageable pageable);

    @Query("""
            SELECT new com.scentstation.dto.response.OrderResponse(
                o.id,
                o.tenantId,
                o.machineId,
                o.slotId,
                o.productId,
                o.productNameSnapshot,
                o.unitPrice,
                o.currency,
                o.status,
                o.expiresAt,
                o.createdAt,
                o.updatedAt,
                t.name,
                t.code,
                m.machineCode,
                l.name,
                s.slotNumber
            )
            FROM Order o
            LEFT JOIN Tenant t
                ON t.id = o.tenantId
            LEFT JOIN Machine m
                ON m.id = o.machineId
                AND m.tenantId = o.tenantId
            LEFT JOIN m.location l
                ON l.tenantId = o.tenantId
            LEFT JOIN MachineSlot s
                ON s.id = o.slotId
                AND s.machine.id = o.machineId
                AND s.machine.tenantId = o.tenantId
            WHERE (:tenantId IS NULL
                   OR o.tenantId = :tenantId)
              AND (:machineId IS NULL
                   OR o.machineId = :machineId)
              AND (:status IS NULL
                   OR o.status = :status)
              AND (:orderId IS NULL
                   OR o.id = :orderId)
            ORDER BY o.id DESC
            """)
    List<OrderResponse> searchEnrichedOrders(
            @Param("tenantId") Long tenantId,
            @Param("machineId") Long machineId,
            @Param("status") String status,
            @Param("orderId") Long orderId
    );
}
