package com.aquaticmarket.repository;

import com.aquaticmarket.entity.RolesLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.lang.NonNull;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;


public interface RolesLogRepository extends JpaRepository<RolesLog, Long>  {
    @Query("SELECT r FROM RolesLog r WHERE r.id = :id")

    @NonNull
    Optional<RolesLog> findById(@Param("id") @NonNull long id);

    @Query("SELECT r FROM RolesLog r WHERE r.roleId = :roleId")
    List<RolesLog> findLogsByRoleId(@Param("roleId") @NonNull Long roleId);
}
