package com.scentstation.repository;

import com.scentstation.entity.MaintenanceTicket;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface MaintenanceTicketRepository extends JpaRepository<MaintenanceTicket,Long>, JpaSpecificationExecutor<MaintenanceTicket> {
    Optional<MaintenanceTicket> findFirstByTenantIdAndMachineIdAndTitleAndStatusNotOrderByIdDesc(Long tenantId, Long machineId, String title, com.scentstation.entity.MaintenanceTicketStatus status);
    Optional<MaintenanceTicket> findByIdAndTenantId(Long id, Long tenantId);
    Optional<MaintenanceTicket> findByIdAndTenantIdAndAssignedToUserId(Long id, Long tenantId, Long assignedToUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from MaintenanceTicket t where t.id=:id and t.tenantId=:tenantId")
    Optional<MaintenanceTicket> lockForManager(@Param("id") Long id, @Param("tenantId") Long tenantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from MaintenanceTicket t where t.id=:id and t.tenantId=:tenantId and t.assignedToUserId=:actor")
    Optional<MaintenanceTicket> lockForTechnician(@Param("id") Long id, @Param("tenantId") Long tenantId, @Param("actor") Long actor);
}
