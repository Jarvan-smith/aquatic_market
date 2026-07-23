package com.aquaticmarket.controller;

import com.aquaticmarket.dto.MediaUploadResponse;
import com.aquaticmarket.dto.Base64ImageRequest;
import com.aquaticmarket.entity.*;
import com.aquaticmarket.repository.UserRepository;
import com.aquaticmarket.service.MediaService;
import com.aquaticmarket.service.RedisService;
import com.aquaticmarket.util.Base64Utils;
import com.aquaticmarket.util.CustomMultipartFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotNull;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/media")
public class MediaController {
    private final UserRepository userRepository;
    
    private final MediaService mediaService;

    
    private final RedisService redisService;

    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/uploadImages")
    public ResponseEntity<Map<String, Object>> uploadBase64Images(@RequestBody Base64ImageRequest request, HttpServletRequest servletRequest) {
        log.debug("use uploadBase64Images");
        try {
            String appId = (String)servletRequest.getAttribute("appId");
            User user = userRepository.findByAppId(appId);
            long totalSize = Long.valueOf(redisService.getTotalSizeByUserId(user.getId()));
            log.debug("appId:{},totalSize:{}", appId, totalSize);
            if (totalSize > user.getMaxSize()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse(HttpStatus.FORBIDDEN.value(), "Size exceeds the limit", null));
            }
            Map<String, MediaUploadResponse> results = new HashMap<>();
            // 遍历所有base64编码的图片
            for (Map.Entry<String, Object> entry : request.getImages().entrySet()) {
                String key = entry.getKey();
                log.debug("key:"+key);
                Map <String, String> image = (Map <String, String>)entry.getValue();
                String base64Image = image.get("image");
                String isPublic = image.get("isPublic");
                String purpose = image.get("purpose");
                log.debug("purpose:"+purpose);
                // 解码base64数据为字节数组
                byte[] imageBytes = Base64Utils.decode(base64Image);
                
                // 确定文件扩展名
                String fileExtension = Base64Utils.detectFileExtension(base64Image);
                // 获取文件类型
                String contentType = Base64Utils.getContentType(fileExtension);
                // 创建MultipartFile对象
                MultipartFile multipartFile = new CustomMultipartFile(
                        "image",
                        contentType,
                        imageBytes
                );
                if(purpose.contains("VIDEO")){
                    log.debug("start to uploadVideo");
                    MediaUploadResponse response = mediaService.uploadVideo(user.getId(), multipartFile,isPublic);
                    results.put(key, response);
                    log.debug("Successfully uploaded video: {}, URL: {}", key, response.getFileUrl());
                } else {
                // 调用现有的上传服务
                log.debug("start to uploadImage");
                MediaUploadResponse response = mediaService.uploadImage(user.getId(), multipartFile,isPublic);
                results.put(key, response);
                log.debug("Successfully uploaded image: {}, URL: {}", key, response.getFileUrl());
            }
            }
            
            return ResponseEntity.ok(buildResponse(HttpStatus.OK.value(), "上传成功", results));
        } catch (Exception e) {
            log.debug("Error uploading base64 images: {}", e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), e.getMessage(), null));
        }
    }

    // 辅助方法
    private <T> Map<String, Object> buildResponse(int code, String message, T data) {
        Map<String, Object> response = new HashMap<>();
        response.put("code", code);
        response.put("message", message);
        response.put("data", data);
        return response;
    }
}