package com.aquaticmarket.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class RoleQualificationDTO {
    private Long id;
    private String title;
    private String qualificationUrl;
    private String expirationTime;
    private LocalDateTime createdAt; 
    
    public RoleQualificationDTO(Long id, String title, String qualificationUrl, String expirationTime, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.qualificationUrl = qualificationUrl;
        this.expirationTime = expirationTime;
        this.createdAt = createdAt;
    }
    
    // 保留无参构造函数供其他场景使用
    public RoleQualificationDTO() {
    }
}
