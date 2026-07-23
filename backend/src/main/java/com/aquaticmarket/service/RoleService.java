package com.aquaticmarket.service;

import com.aquaticmarket.entity.Role;
import com.aquaticmarket.entity.RoleQualification;
import com.aquaticmarket.entity.RUCorrelation;
import com.aquaticmarket.dto.RoleDTO;
import com.aquaticmarket.dto.RoleSimpleDTO;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Transactional(propagation = Propagation.MANDATORY)
public interface RoleService {
    Role createByRoleDTO(RoleDTO RoleProfile);
    Role findById(long roleId);
    RoleQualification findQualificationById(long id);
    RoleDTO DTOfindById(long roleId);
    Role updateByRoleDTOAndId(long id, RoleDTO DTO);
    Role updateByRole(Role Role);
    List<RUCorrelation> findEnableByUserId(long userId);
    boolean isExistRole(long roleId);
    boolean isExistNickName (String nickName);
    
    // 更新角色信息并记录操作人ID
    public boolean updateEnterpriseByoperations(long roleId, RoleDTO roleDTO, String operaterId);
    
    // 查询不同状态的企业角色信息
    Map<String,  List<RoleSimpleDTO>> findEnterprisesExceptOpen();
}
