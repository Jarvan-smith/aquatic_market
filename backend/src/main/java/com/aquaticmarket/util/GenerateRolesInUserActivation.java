package com.aquaticmarket.util;

import com.aquaticmarket.dto.RoleDTO;
import com.aquaticmarket.repository.RUCorrelationRepository;
import com.aquaticmarket.entity.RUCorrelation;
import com.aquaticmarket.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

@Component
public class GenerateRolesInUserActivation {
    @Autowired
    private RUCorrelationRepository rUCorrelationRepository;
    @Autowired
    private RoleService roleService;

    private Map<String, String> roleData(RoleDTO role) {
        Map<String, String> roleData = new HashMap<>();
        roleData.put("nickName", role.getNickName());
        roleData.put("roleType", role.getRoleType());
        roleData.put("avatarUrl", role.getAvatarUrl()); 
        roleData.put("status", role.getRoleStatus()); 
        return roleData;
    }

    public Map<String, Object> UserActivationRoles(long userId){
        List<RUCorrelation> correlations = rUCorrelationRepository.findEnableByUserId(userId);
        Map<String, Object> UserActivationRoles = new HashMap<>();
        correlations.forEach(correlation ->{
            UserActivationRoles.put(AESUtil.encRoleId(Long.toString(correlation.getRoleId())),roleData( roleService.DTOfindById(correlation.getRoleId())));
        });
        return UserActivationRoles;

    }
}
