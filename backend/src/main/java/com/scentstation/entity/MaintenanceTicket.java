package com.scentstation.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;

@Entity
@Table(name = "maintenance_tickets")
@Getter @Setter
public class MaintenanceTicket {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name="tenant_id", nullable=false) private Long tenantId;
    @Column(name="machine_id", nullable=false) private Long machineId;
    @Column(name="alert_id") private Long alertId;
    @Column(name="reported_by_user_id") private Long reportedByUserId;
    @Column(name="assigned_to_user_id") private Long assignedToUserId;
    @Column(nullable=false, length=200) private String title;
    @Column(columnDefinition="TEXT") private String description;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=20) private MaintenancePriority priority;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=30) private MaintenanceTicketStatus status;
    @Column(name="opened_at", nullable=false) private LocalDateTime openedAt;
    @Column(name="started_at") private LocalDateTime startedAt;
    @Column(name="resolved_at") private LocalDateTime resolvedAt;
    @Column(name="created_at", nullable=false, updatable=false) private LocalDateTime createdAt;
    @Column(name="updated_at", nullable=false) private LocalDateTime updatedAt;
}
