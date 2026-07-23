package com.aquaticmarket.dto;

import com.aquaticmarket.util.AESUtil;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * 简化的角色DTO，专门用于findByRoleStatusAndRoleTypes方法的返回结果
 * 只包含需要的三个字段：roleType、nickName、avatarUrl
 */

@NoArgsConstructor
@AllArgsConstructor
public class RoleSimpleDTO {
    private String id;
    private String roleType;
    private String nickName;
    private String avatarUrl;
    //---------------------------------------SETTER-------------------------------------------
    public RoleSimpleDTO(Long id, String roleType, String nickName, String avatarUrl) {
        this.id = AESUtil.encRoleId(String.valueOf(id));
        this.roleType = roleType;
        this.nickName = nickName;
        this.avatarUrl = avatarUrl;
    }

    //---------------------------------------GETTER-------------------------------------------
    public String getId() {
        return id;
    }

    public String getRoleType() {
        return roleType;
    }

    public String getNickName() {
        return nickName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

}