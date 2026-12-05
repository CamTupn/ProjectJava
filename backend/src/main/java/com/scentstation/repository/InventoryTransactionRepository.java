package com.scentstation.repository;

import com.scentstation.entity.InventoryTransaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryTransactionRepository
        extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findBySlot_IdOrderByCreatedAtDescIdDesc(
            Long slotId,
            Pageable pageable
    );
}