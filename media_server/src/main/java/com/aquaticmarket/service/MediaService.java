package com.aquaticmarket.service;

import com.aquaticmarket.dto.MediaUploadResponse;
import com.aquaticmarket.entity.MediaFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface MediaService {
    
    /**
     * 上传图片文件
     * @param userId 用户ID
     * @param file 图片文件
     * @return 上传响应
     */
    MediaUploadResponse uploadImage(long userId, MultipartFile file,String isPublic);
    
    /**
     * 上传视频文件
     * @param userId 用户ID
     * @param file 视频文件
     * @return 上传响应
     */
    MediaUploadResponse uploadVideo(long userId, MultipartFile file, String isPublic);
    
    /**
     * 删除媒体文件
     * @param mediaId 媒体文件ID
     * @return 是否删除成功
     */
    boolean deleteMediaFile(Long mediaId);
    
    
}