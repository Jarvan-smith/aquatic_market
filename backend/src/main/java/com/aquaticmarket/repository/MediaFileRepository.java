package com.aquaticmarket.repository;

import com.aquaticmarket.entity.MediaFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Transactional(propagation = Propagation.MANDATORY)
@Repository
public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {
    
    // 根据角色ID查找媒体文件
    List<MediaFile> findByRoleIdOrderByCreatedAtDesc(Long roleId);
    
    // 查找公开的媒体文件
    List<MediaFile> findByIsPublicTrueOrderByCreatedAtDesc();

    List<MediaFile> findByRoleIdAndPurpose(Long roleId, String purpose);
    
    // 根据文件类型查找
    List<MediaFile> findByFileTypeOrderByCreatedAtDesc(String fileType);

    // 过滤已软删除的媒体文件的查询（推荐使用）
    List<MediaFile> findByRoleIdAndMarkAsDeletedFalseOrderByCreatedAtDesc(Long roleId);
    List<MediaFile> findByIsPublicTrueAndMarkAsDeletedFalseOrderByCreatedAtDesc();
    List<MediaFile> findByRoleIdAndPurposeAndMarkAsDeletedFalse(Long roleId, String purpose);
    List<MediaFile> findByFileTypeAndMarkAsDeletedFalseOrderByCreatedAtDesc(String fileType);

    @Query("SELECT mf.id, mf.fullUrl FROM MediaFile mf WHERE mf.productId = :productId AND mf.purpose = :purpose AND mf.markAsDeleted = false ORDER BY mf.id")
    List<Object[]> findIdAndFullUrlByProductIdAndPurpose(@Param("productId") long productId, @Param("purpose") String purpose);

    // 统计角色关联的文件数量
    long countByRoleId(Long roleId);
    long countByRoleIdAndMarkAsDeletedFalse(Long roleId);
    
    // 根据角色ID和用途查找最新的媒体文件
    Optional<MediaFile> findTopByRoleIdAndPurposeOrderByCreatedAtDesc(Long roleId, String purpose);
    Optional<MediaFile> findByfullUrl( String fullUrl);
    Optional<MediaFile> findTopByRoleIdAndPurposeAndMarkAsDeletedFalseOrderByCreatedAtDesc(Long roleId, String purpose);
}