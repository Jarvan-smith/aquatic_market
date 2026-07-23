package com.aquaticmarket.service.impl;

import com.aquaticmarket.entity.Role;
import com.aquaticmarket.entity.RoleQualification;
import com.aquaticmarket.entity.RUCorrelation;
import com.aquaticmarket.entity.RolesLog;
import com.aquaticmarket.dto.RoleDTO;
import com.aquaticmarket.dto.RoleSimpleDTO;
import com.aquaticmarket.repository.RoleRepository;
import com.aquaticmarket.repository.RolesLogRepository;
import com.aquaticmarket.repository.RUCorrelationRepository;
import com.aquaticmarket.repository.RoleQualificationRepository;
import com.aquaticmarket.exception.*;
import com.aquaticmarket.service.RoleService;
import com.aquaticmarket.converter.RoleConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;


@Service
@Slf4j
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {
    private final RoleRepository roleRepository;
    private final RoleQualificationRepository roleQualificationRepository;
    private final RolesLogRepository rolesLogRepository;
    private final RoleConverter roleConverter;
    private final RUCorrelationRepository rUCorrelationRepository;
  
    // private final ObjectMapper objectMapper;

    @Override
    public List<RUCorrelation> findEnableByUserId(long userId) {
        return rUCorrelationRepository.findEnableByUserId(userId);
    }

    @Override
    public boolean isExistRole(long roleId) {
        int countRole = roleRepository.countById(roleId);
        return countRole == 1;
    }

    @Override
    public boolean isExistNickName(String nickName) {
        int countRole = roleRepository.contByNickName(nickName);
        return countRole != 0;
    }

    @Override
    public Role findById(long roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found with roleId: " + roleId));
    }

    @Override
    public RoleQualification findQualificationById(long id) {
        return roleQualificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("RoleQualification not found with id: " + id));
    }

    @Override
    public RoleDTO DTOfindById(long roleId) {   
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found with roleId: " + roleId));
        return roleConverter.RoleToDTO(role);
    }
    
    @Override
    public Role createByRoleDTO(RoleDTO roleProfile) {
        try {Role newRole = new Role();
            newRole.setNickName("dufaul");
            newRole.setRoleStatus(10);
            newRole.setRoleType("顾客");
            Role savedRole = roleRepository.save(newRole);

            return roleConverter.DTOTORole(savedRole.getId(),roleProfile);
        } catch (Exception e) {
            throw new BusinessException("Failed to create role with profile: " + e.getMessage());
        }
    }
    
    @Override
    public Role updateByRole(Role role) {
        int count = roleRepository.countById(role.getId());
        if (count != 1){
            throw new RuntimeException ("The ID is incorrect ");
        }
        return roleRepository.save(role);
    }

    @Override
    public Role updateByRoleDTOAndId(long id, RoleDTO roleProfile) {
        Role savedRole = roleRepository.findById(id)
                .orElseThrow();
        if (savedRole == null){
            throw new RuntimeException ("The ID is incorrect ");
        }
        try {
            String phoneNum = savedRole.getPhoneNum();
            log.debug("roleProfile.getNickName()"+roleProfile.getNickName());
            log.debug("roleProfile.getRoleStatus()"+roleProfile.getRoleStatus());
            log.debug("roleProfile.getRoleStatus()"+roleProfile.getRoleType());
            savedRole = roleConverter.DTOTORole(id,roleProfile);
            if (roleProfile.getPhoneNum() == null || roleProfile.getPhoneNum().contains("*")){
                savedRole.setPhoneNum(phoneNum);
            }
            return roleRepository.save(savedRole);
        } catch (Exception e) {
            throw new BusinessException("Failed to update user ,message: " + e.getMessage());
        }
    }
    
    @Override
    public boolean updateEnterpriseByoperations(long roleId, RoleDTO roleDTO, String operaterId) {
        
        if (operaterId == null){
            return false;
        }
        // 验证角色ID是否存在
        int count = roleRepository.countById(roleId);
        if (count != 1) {
            throw new RuntimeException("The ID is incorrect");
        }
        
        // 获取原始角色信息，用于后续记录变更
        Role originalRole = roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found before update with roleId: " + roleId));
        final int originalStatus = originalRole.getRoleStatus();
        int newStatus = -1;
        if (roleDTO.getRoleStatus().equals("营业中")){
            newStatus = 0;
        }
        if (roleDTO.getRoleStatus().equals("审核中")){
            newStatus = 1;
        }
        if (roleDTO.getRoleStatus().equals("未正常营业")){
            newStatus = 2;
        }
        
        // 执行更新
        if (originalStatus != newStatus){
            System.out.println("start update role:");
            Role savedRole = updateByRoleDTOAndId(roleId, roleDTO);
            System.out.println("savedRole.getId():"+savedRole.getId());
            System.out.println("savedRole.getNickName():"+savedRole.getNickName());
            System.out.println("savedRole.getBusinessTerm():"+savedRole.getBusinessTerm());
            System.out.println("savedRole.getRoleStatus():"+savedRole.getRoleStatus());
            
            RolesLog newLog = new RolesLog();
            newLog.setOperatorId(operaterId);
            newLog.setOperator(savedRole.getOperator());
            newLog.setAdditionalId(savedRole.getAdditionalId());
            newLog.setAvatarUrl(savedRole.getAvatarUrl());
            newLog.setBusinessAddress(savedRole.getBusinessLicenseUrl());
            newLog.setBusinessScope(savedRole.getBusinessScope());
            newLog.setBusinessLicenseUrl(savedRole.getBusinessLicenseUrl());
            newLog.setSocialCreditCode(savedRole.getSocialCreditCode());
            newLog.setBusinessTerm(savedRole.getBusinessTerm());
            newLog.setBusinessType(savedRole.getBusinessType());
            newLog.setRegistrationDate(savedRole.getRegistrationDate());
            newLog.setRoleStatus(savedRole.getRoleStatus());
            newLog.setRoleType(savedRole.getRoleType());
            newLog.setNickName(savedRole.getNickName());
            newLog.setIdFrontUrl(savedRole.getIdFrontUrl());
            newLog.setIdBackUrl(savedRole.getIdBackUrl());
            newLog.setRoleId(savedRole.getId());
            newLog.setCountryCode(savedRole.getCountryCode());
            newLog.setPhoneNum(savedRole.getPhoneNum());
            newLog.setUpdatedAt(savedRole.getUpdatedAt());
            newLog.setCreatedAt(savedRole.getCreatedAt());
            RolesLog savedLog = rolesLogRepository.save(newLog);
            System.out.println("savedLog.getRoleStatus():"+savedLog.getRoleStatus());
            return savedRole != null && savedLog != null;
        }
        if(originalStatus == newStatus) {
            log.warn("The status has not changed, cancel the update");
            return true;
        }
        return false;
        
        
    }
    
    @Override
    public Map<String,  List<RoleSimpleDTO>> findEnterprisesExceptOpen() {
        // 创建返回的数据结构
       Map<String,  List<RoleSimpleDTO>> resultMap = new HashMap<>();
        
        // // 处理status = 0的情况，限制50条
        // Pageable pageable = PageRequest.of(0, 50);
        // List<RoleSimpleDTO> status0Results = roleRepository.findByRoleStatusAndRoleTypesWithLimit(0, targetRoleTypes, pageable);
        // resultMap.put("营业中", status0Results);
        
        // 处理status = 1的情况，不限制数量
        List<RoleSimpleDTO> status1Results = roleRepository.findByRoleStatusAndRoleType(1, "商家");
        resultMap.put("审核中", status1Results);
        
        // 处理status = 2的情况，不限制数量
        List<RoleSimpleDTO> status2Results = roleRepository.findByRoleStatusAndRoleType(2, "商家");
       
        resultMap.put("未正常营业", status2Results);
        
        return resultMap;
    }
    
    
}