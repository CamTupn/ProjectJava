package com.scentstation.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name="maintenance_logs")
@Getter @Setter
public class MaintenanceLog {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="ticket_id", nullable=false) private Long ticketId;
    @Column(name="performed_by_user_id") private Long performedByUserId;
    @Column(nullable=false,length=100) private String action;
    @Column(columnDefinition="TEXT") private String description;
    @Column(name="created_at", nullable=false, updatable=false) private LocalDateTime createdAt;
}
