package com.scentstation.repository;

import com.scentstation.entity.Payment;
import com.scentstation.entity.PaymentStatus;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    @Override
    @EntityGraph(attributePaths = "order")
    Optional<Payment> findById(Long id);

    Optional<Payment> findByPaymentRef(String paymentRef);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Payment p
            WHERE p.paymentRef = :paymentRef
            """)
    Optional<Payment> findByPaymentRefForUpdate( @Param("paymentRef") String paymentRef);

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    Optional<Payment> findFirstByOrder_IdAndStatusOrderByCreatedAtDesc( Long orderId,PaymentStatus status);

    @EntityGraph(attributePaths = "order")
    List<Payment> findByOrder_IdOrderByCreatedAtDesc(
            Long orderId
    );

    @EntityGraph(attributePaths = "order")
    List<Payment> findAllByOrder_TenantIdOrderByCreatedAtDesc(
            Long tenantId
    );

    @EntityGraph(attributePaths = "order")
    List<Payment> findAllByOrderByCreatedAtDesc();
}