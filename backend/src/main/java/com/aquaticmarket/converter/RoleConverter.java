package com.aquaticmarket.converter;

import com.aquaticmarket.dto.RoleDTO;
import com.aquaticmarket.entity.Role;
import com.aquaticmarket.repository.RoleRepository;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoleConverter {
    private final RoleRepository roleRepository;
    public Role DTOTORole (long roleId, RoleDTO DTO) {
        Role role = roleRepository.findById(roleId).orElseThrow();
        if (DTO.getAdditionalId() != null){
            role.setAdditionalId(DTO.getAdditionalId());
        }
        if (DTO.getAvatarUrl() != null){
            role.setAvatarUrl(DTO.getAvatarUrl());
        }
        if (DTO.getIdFrontUrl() != null){
            role.setIdFrontUrl(DTO.getIdFrontUrl());
        }
        if (DTO.getIdBackUrl() != null){
            role.setIdBackUrl(DTO.getIdBackUrl());
        }
        if (DTO.getBusinessAddress() != null){
            role.setBusinessAddress(DTO.getBusinessAddress());
        }
        if (DTO.getBusinessLicenseUrl() != null){
            role.setBusinessLicenseUrl(DTO.getBusinessLicenseUrl());
        }
        if (DTO.getBusinessScope() != null){
            role.setBusinessScope(DTO.getBusinessScope());
        }
        if (DTO.getBusinessTerm() != null){
            role.setBusinessTerm(DTO.getBusinessTerm());
        }
        if (DTO.getBusinessType() != null){
            role.setBusinessType(DTO.getBusinessType());
        }
        if (DTO.getCountryCode() != null){
            role.setCountryCode(DTO.getCountryCode());
        }
        if (DTO.getPhoneNum() != null && !DTO.getPhoneNum().contains("*")){
            role.setPhoneNum(DTO.getPhoneNum());
        }
        if (DTO.getNickName() == null || DTO.getRoleStatus() == null || DTO.getRoleType() == null){
            throw new RuntimeException("convert failed");
        }
        if (DTO.getNickName() != null){
            role.setNickName(DTO.getNickName());
        }
        if (DTO.getRoleType() != null){
            role.setRoleType(DTO.getRoleType());
        }
        if ("营业中".equals(DTO.getRoleStatus()) || "正常".equals(DTO.getRoleStatus()) ){
            role.setRoleStatus(0);
        }
        else if ("审核中".equals(DTO.getRoleStatus())){
            role.setRoleStatus(1);
        }
        else if ("未正常营业".equals(DTO.getRoleStatus())){
            role.setRoleStatus(2);
        }
        if (DTO.getRegistrationDate() != null){
            role.setRegistrationDate(DTO.getRegistrationDate());
        }
        if (DTO.getSocialCreditCode() != null){
            role.setSocialCreditCode(DTO.getSocialCreditCode());
        }
        if (DTO.getOperator() != null){
            role.setOperator(DTO.getOperator());
        }
        
        return role;
    }
    public RoleDTO RoleToDTO (Role role) {
        RoleDTO DTO = new RoleDTO();
        if (role.getAdditionalId() != null){
            DTO.setAdditionalId(role.getAdditionalId());
        }
        if (role.getAvatarUrl() != null){
            DTO.setAvatarUrl(role.getAvatarUrl());
        }
        if (role.getIdFrontUrl() != null){
            DTO.setIdFrontUrl(role.getIdFrontUrl());
        }
        if (role.getIdBackUrl() != null){
            DTO.setIdBackUrl(role.getIdBackUrl());
        }
        if (role.getBusinessAddress() != null){
            DTO.setBusinessAddress(role.getBusinessAddress());
        }
        if (role.getBusinessLicenseUrl() != null){
            DTO.setBusinessLicenseUrl(role.getBusinessLicenseUrl());
        }
        if (role.getBusinessScope() != null){
            DTO.setBusinessScope(role.getBusinessScope());
        }
        if (role.getBusinessTerm() != null){
            DTO.setBusinessTerm(role.getBusinessTerm());
        }
        if (role.getBusinessType() != null){
            DTO.setBusinessType(role.getBusinessType());
        }
        if (role.getCountryCode() != null){
            DTO.setCountryCode(role.getCountryCode());
        }
        if (role.getPhoneNum() != null){
            String pn = role.getPhoneNum();
            // 将第4个到第8个字符（索引3到7）替换为*
            if (pn.length() >= 8) {
                StringBuilder sb = new StringBuilder(pn);
                for (int i = 3; i <= 7; i++) {
                    sb.setCharAt(i, '*');
                }
                pn = sb.toString();
            }
            DTO.setPhoneNum(pn);
        }
        if (role.getNickName() != null){
            DTO.setNickName(role.getNickName());
        }
        if (role.getRoleType() != null){
            DTO.setRoleType(role.getRoleType());
        }
        if (role.getRoleStatus() == 0 && "顾客".equals(role.getRoleType())){
            DTO.setRoleStatus("正常");
        }
        else if (role.getRoleStatus() == 0 && "运维".equals(role.getRoleType())){
            DTO.setRoleStatus("正常");
        }
        else if (role.getRoleStatus() == 0){
            log.debug("not a customer or a operator");
            DTO.setRoleStatus("营业中");
        }
        else if (role.getRoleStatus() == 1){
            DTO.setRoleStatus("审核中");
        }
        else if (role.getRoleStatus() == 2){
            DTO.setRoleStatus("未正常营业");
        }
        else {
            throw new RuntimeException("entity role.status out of range!");
        }
        if (role.getRegistrationDate() != null){
            DTO.setRegistrationDate(role.getRegistrationDate());
        }
        if (role.getSocialCreditCode() != null){
            DTO.setSocialCreditCode(role.getSocialCreditCode());
        }
        if (role.getOperator() != null){
            DTO.setOperator(role.getOperator());
        }
        
        return DTO;
    }
    
}
