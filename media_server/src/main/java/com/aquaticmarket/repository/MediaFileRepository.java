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

@Repository
public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {
    
    // 根据文件类型查找
    List<MediaFile> findByFileTypeOrderByCreatedAtDesc(String fileType);
    
    // 根据文件名模糊搜索
    @Query("SELECT m FROM MediaFile m WHERE m.fileName LIKE %:keyword%")
    List<MediaFile> searchByFileName(@Param("keyword") String keyword);
    
    // 根据文件名精确查找
    Optional<MediaFile> findByFileName(String fileName);
    
    // 根据userId查询该用户所有文件的大小总和
    @Query("SELECT SUM(m.fileSize) FROM MediaFile m WHERE m.userId = :userId")
    Long sumFileSizeByUserId(@Param("userId") long userId);

}