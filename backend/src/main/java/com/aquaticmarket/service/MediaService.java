package com.aquaticmarket.service;

import com.aquaticmarket.service.UserService;
import com.aquaticmarket.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.extern.slf4j.Slf4j;
import java.util.HashMap;
import java.util.Map;
import java.util.Base64;

@Slf4j
@Service
public class MediaService {
    @Value("${mediaServer.url}")
    private String mediaServerUrl;

    @Autowired
    private MediaAuthService mediaAuthService;
    
    @Autowired
    private UserService userService;

    private static final RestTemplate restTemplate = new RestTemplate();

    
    /**
     * 上传图片到媒体服务器
     * 
     * @param images 包含图片数据的Map
     * @return 媒体服务器返回的响应结果
     */
    public Map<String, Object> uploadImages(long userId, Map<String, Object> images) {
        // 统计上传媒体大小
        long size = 0;
        for (Map.Entry<String, Object> entry : images.entrySet()) {
                Map <String, String>image =(Map <String, String>)entry.getValue();
                String base64Image = image.get("image");
                if (base64Image == null || base64Image.isEmpty()) {
                    throw new RuntimeException("Invalid image ");
                }
                // 移除base64前缀（如果存在）
                if (base64Image.contains("base64,")) {
                    base64Image =  base64Image.split(",")[1];
                }
                byte[] imageBytes = Base64.getDecoder().decode(base64Image);
                size = size+imageBytes.length;
        }
        // 如果用户已注册，则检查用户媒体总媒体大小是否超限,未超限则更新已用媒体大小。
        if (userId !=0){
            User user = userService.findById(userId);
            log.debug("userId:{},totalMediaSize:{},imagesSize:{},maxMediaSize:{}",userId, user.getTotalMediaSize(),size,user.getMaxMediaSize());
            if (user.getTotalMediaSize() + size > user.getMaxMediaSize()) {
                    throw new RuntimeException("meidiaSize of this user exceeds the limit:"+user.getMaxMediaSize()+"byte");
            }
            // 更新用户已用媒体大小
            user.setTotalMediaSize(size+user.getTotalMediaSize());
            userService.updateByUser(user);
        }
        // 向媒体服务器上传媒体
        try {
            // 构建请求URL
            String url = String.format("https://%s/media/uploadImages", mediaServerUrl);
            // 获取token
            String prToken = mediaAuthService.getPrToken();
            
            // 创建HTTP请求头，设置内容类型为JSON和授权令牌
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(prToken); // 设置Bearer令牌到请求头
            
            // 创建一个新的Map，包含"images"键和对应的Map值
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("images", images);

            // 将新创建的Map作为请求体
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            
            // 发送POST请求，并将images作为请求体
            log.debug("向媒体服务器发送图片上传请求: {}", url);
            ResponseEntity<Map> response = restTemplate.exchange(
                url, 
                HttpMethod.POST, 
                requestEntity, 
                Map.class
            );
            
            // 获取响应体
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.debug("response："+response);
                return response.getBody();
            } else {
                log.error("图片上传失败，状态码: {}", response.getStatusCodeValue());
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("code", response.getStatusCodeValue());
                errorResponse.put("message", "图片上传失败");
                return errorResponse;
            }
        } catch (Exception e) {
            log.error("图片上传过程中发生异常", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 500);
            errorResponse.put("message", "图片上传过程中发生异常: " + e.getMessage());
            return errorResponse;
        }
    }
}
