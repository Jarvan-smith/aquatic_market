package com.aquaticmarket.repository;

import com.aquaticmarket.entity.RoleQualification;
import com.aquaticmarket.dto.RoleQualificationDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.lang.NonNull;
import org.springframework.data.jpa.repository.Modifying;

import java.util.List;

@Transactional(propagation = Propagation.MANDATORY)
@Repository
public interface RoleQualificationRepository extends JpaRepository<RoleQualification, Long> {
    long countByRoleId(Long roleId);

    @Modifying
    @Query("DELETE FROM RoleQualification rq WHERE rq.roleId = :roleId")
    int dedeleteByRoleId(@Param("roleId")Long roleId);

    @Modifying
    @Query("DELETE FROM RoleQualification rq WHERE rq.roleId = :roleId AND rq.id NOT IN (:idList)")
    int deleteByRoLeIdAndNotInIdList(@Param("roleId") long roleId, @Param("idList") List<Long> idList);

    List<RoleQualification> findByRoleId(@NonNull Long roleId);
    
    @Query("SELECT new com.aquaticmarket.dto.RoleQualificationDTO(rq.id, rq.title, rq.qualificationUrl, rq.expirationTime, rq.createdAt) FROM RoleQualification rq WHERE rq.roleId = :roleId")
    List<RoleQualificationDTO> findDtoByRoleId(@NonNull @Param("roleId") Long roleId);

}
