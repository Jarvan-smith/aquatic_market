package com.aquaticmarket.dto;

import java.time.LocalDateTime;

public class MediaUploadResponse {
    private String fileType;
    private Long fileSize;
    private String fileUrl;
    private String thumbnailUrl;
    
    public MediaUploadResponse(String fileType, 
                             Long fileSize, String fileUrl, String thumbnailUrl) {
        this.fileType = fileType;
        this.fileSize = fileSize;
        this.fileUrl = fileUrl;
        this.thumbnailUrl = thumbnailUrl;
    }

    // Getters and Setters
    
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    
    public String getThumbnailUrl() { return thumbnailUrl; }
    public void setThumbnailUrl(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; }
}