package com.aquaticmarket.service;

import com.aquaticmarket.repository.ProductDetailSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class SnapshotCleanupService {

    private final ProductDetailSnapshotRepository snapshotRepository;

    @Value("${snapshot.retention.days:730}")
    private int retentionDays;

    @Scheduled(cron = "${snapshot.cleanup.cron:0 0 3 * * *}")
    public void cleanupExpiredUnpinned() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        int deleted = snapshotRepository.deleteExpiredUnpinned(cutoff);
        if (deleted > 0) {
            log.info("Snapshot cleanup removed {} records older than {} days and unpinned", deleted, retentionDays);
        }
    }
}