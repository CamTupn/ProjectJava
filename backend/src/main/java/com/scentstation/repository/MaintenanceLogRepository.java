package com.scentstation.repository;

import com.scentstation.entity.MaintenanceLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface MaintenanceLogRepository extends JpaRepository<MaintenanceLog,Long> {
    @Query("""
            select l from MaintenanceLog l where l.ticketId=:ticketId and exists
            (select t.id from MaintenanceTicket t where t.id=l.ticketId and t.tenantId=:tenantId
            and (:actor is null or t.assignedToUserId=:actor))
            """)
    Page<MaintenanceLog> findScopedHistory(@Param("ticketId") Long ticketId, @Param("tenantId") Long tenantId,
            @Param("actor") Long actor, Pageable pageable);
    Optional<MaintenanceLog> findFirstByTicketIdAndActionOrderByCreatedAtDescIdDesc(Long ticketId, String action);
}
