package com.aquaticmarket.repository;

import com.aquaticmarket.entity.Role;
import com.aquaticmarket.dto.RoleSimpleDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;


public interface RoleRepository extends JpaRepository<Role, Long> {
    @Query("SELECT r FROM Role r WHERE r.id = :id")
    
    @NonNull
    Optional<Role> findById(@Param("id") @NonNull long id);

    @Query("SELECT count(*) FROM Role r  WHERE r.id = :id")
    public int countById(@Param("id") @NonNull long id);

    @Query("SELECT r FROM Role r JOIN RUCorrelation ur ON r.id = ur.roleId WHERE ur.userId = :userId")
    List<Role> findAllByUserId(@Param("userId") @NonNull Long userId);

    @Query("SELECT r FROM Role r  WHERE r.id in :id")
    List<Role> findByIdList(@Param("id") List idList);

    @Query("SELECT count(*) FROM Role r WHERE r.nickName = :nickName")
    public int contByNickName(@Param("nickName") String nickName);
    
    // 查询特定状态和类型的企业角色，限制数量
    // 优化：使用投影只返回需要的字段，提高查询性能
    @Query("SELECT new com.aquaticmarket.dto.RoleSimpleDTO(r.id, r.roleType, r.nickName, r.avatarUrl) FROM Role r WHERE r.roleStatus = :status AND r.roleType IN :roleType ORDER BY r.createdAt DESC")
    List<RoleSimpleDTO> findByRoleStatusAndRoleTypesWithLimit(@Param("status") int status, @Param("roleType") String roleType, org.springframework.data.domain.Pageable pageable);
    
    // 查询特定状态和类型的企业角色，不限制数量
    // 优化：使用投影只返回需要的字段，提高查询性能
    @Query("SELECT new com.aquaticmarket.dto.RoleSimpleDTO(r.id, r.roleType, r.nickName, r.avatarUrl) FROM Role r WHERE r.roleStatus = :status AND r.roleType = :roleType ORDER BY r.createdAt DESC")
    List<RoleSimpleDTO> findByRoleStatusAndRoleType(@Param("status") int status, @Param("roleType") String roleType);
    
    // 统计状态为0（营业中）的角色数量
    @Query("SELECT count(*) FROM Role r WHERE r.roleStatus = 0")
    int countByRoleStatus0();
    
    // 统计状态为1（审核中）的角色数量
    @Query("SELECT count(*) FROM Role r WHERE r.roleStatus = 1")
    int countByRoleStatus1();
    
    // 统计状态为2（未正常营业）的角色数量
    @Query("SELECT count(*) FROM Role r WHERE r.roleStatus = 2")
    int countByRoleStatus2();
}
