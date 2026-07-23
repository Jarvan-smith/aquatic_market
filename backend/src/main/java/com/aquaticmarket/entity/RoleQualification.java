package com.aquaticmarket.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Data;

@Entity
@Table(name = "role_qualification")
@Data
public class RoleQualification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "role_id", nullable = false)
    private Long roleId;
    
    @Column(name = "title", nullable = false)
    private String title;
    
    @Column(name = "quarantine_report_media_url", nullable = false)
    private String qualificationUrl;
    
    @Column(name = "expiration_time", nullable = false)
    private String expirationTime;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
