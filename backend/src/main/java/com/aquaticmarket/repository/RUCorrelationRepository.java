package com.aquaticmarket.repository;

import com.aquaticmarket.entity.RUCorrelation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;
import java.util.List;

public interface RUCorrelationRepository extends JpaRepository<RUCorrelation, Long> {
    @Query("SELECT r FROM RUCorrelation r WHERE r.id = :id")
    
    @NonNull
    Optional<RUCorrelation> findById(@Param("id") @NonNull long id);

    @Query("SELECT r FROM RUCorrelation r WHERE r.userId = :userId and r.associationStatus = 1")
    List<RUCorrelation> findEnableByUserId(@Param("userId") @NonNull Long userId);
    
    @Query("SELECT r FROM RUCorrelation r WHERE r.roleId = :roleId")
    RUCorrelation findByRoleId(@Param("roleId") @NonNull Long roleId);
}
