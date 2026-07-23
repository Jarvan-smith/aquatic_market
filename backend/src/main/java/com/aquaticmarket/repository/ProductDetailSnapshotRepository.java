package com.aquaticmarket.repository;

import com.aquaticmarket.entity.ProductDetailSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductDetailSnapshotRepository extends JpaRepository<ProductDetailSnapshot, Long> {
    // 最新快照按自增ID倒序
    List<ProductDetailSnapshot> findByProductIdOrderByIdDesc(Long productId);
    Optional<ProductDetailSnapshot> findTopByProductIdOrderByIdDesc(Long productId);

    // 引用计数与 pinned 维护
    @Transactional
    @Modifying
    @Query("update ProductDetailSnapshot s set s.usageCount = s.usageCount + 1 where s.id = ?1")
    int incrementUsage(Long snapshotId);

    @Transactional
    @Modifying
    @Query("update ProductDetailSnapshot s set s.usageCount = CASE WHEN s.usageCount > 0 THEN s.usageCount - 1 ELSE 0 END where s.id = ?1")
    int decrementUsage(Long snapshotId);

    @Transactional
    @Modifying
    @Query("update ProductDetailSnapshot s set s.pinned = true where s.id = ?1")
    int pin(Long snapshotId);

    @Transactional
    @Modifying
    @Query("update ProductDetailSnapshot s set s.pinned = false where s.id = ?1")
    int unpin(Long snapshotId);

    @Transactional
    @Modifying
    @Query("delete from ProductDetailSnapshot s where s.pinned = false and s.usageCount = 0 and s.createdAt < ?1")
    int deleteExpiredUnpinned(LocalDateTime cutoff);

    // 根据ID查询快照
    Optional<ProductDetailSnapshot> findById(Long id);
    
}