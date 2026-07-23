package com.aquaticmarket.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "product_detail_snapshots")
public class ProductDetailSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "operator", nullable = false)
    private String operator;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "event_action", nullable = false, length = 32)
    private String eventAction;

    @Column(name = "snapshot_hash", length = 64)
    private String snapshotHash;

    @Lob
    @Column(name = "snapshot_json", nullable = false)
    private String snapshotJson;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "pinned", nullable = false)
    private Boolean pinned = false;

    @Column(name = "usage_count", nullable = false)
    private Integer usageCount = 0;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (pinned == null) pinned = false;
        if (usageCount == null) usageCount = 0;
    }
}