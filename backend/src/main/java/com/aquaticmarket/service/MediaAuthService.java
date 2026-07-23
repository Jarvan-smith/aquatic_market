package com.aquaticmarket.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.util.StringUtils;
import jakarta.annotation.PostConstruct;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class MediaAuthService {

    @Value("${mediaServer.url}")
    private String mediaServerUrl;

    @Value("${mediaServer.appid}")
    private String mediaServerAppId;

    @Autowired
    private  RedisService redisService;
    
    @Autowired
    private RestTemplate restTemplate;

    public String getPrToken() {
        String key = getMediaAuthInfo().get("key");
        String url = String.format("https://%s/auth/GetPrivate", mediaServerUrl);
        log.debug("请求媒体服务器认证信息，URL: {}", url);
        // 构建请求参数
        Map<String, String> requestBody = new HashMap<>();
        requestBody.put("key", key);
        // 发送POST请求
        try {
        String responseBody = restTemplate.postForObject(url, requestBody, String.class);
        log.debug("媒体服务器返回结果: {}", responseBody);
        // 解析响应结果
        ObjectMapper objectMapper = new ObjectMapper();
        JsonNode jsonNode = objectMapper.readTree(responseBody);

        // 返回prToken
        return jsonNode.get("prToken").asText();
        } catch (Exception e) {
            log.error("调用媒体服务器API失败: {}", e.getMessage());
            throw new RuntimeException("调用媒体服务器API失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取媒体服务器的puToken和Key
     * 如果Redis中已存在且有效，则直接返回
     * 否则调用媒体服务器API获取新的并存储到Redis
     * 
     * @return 包含puToken和Key的Map
     */
    public Map<String, String> getMediaAuthInfo() {
        // 1. 尝试从Redis获取已存在的puToken和Key
        String puToken = getPuTokenFromRedis();
        String key = getKeyFromRedis();

        // 2. 如果puToken和Key都存在且有效，则直接返回
        if (StringUtils.hasText(puToken) && StringUtils.hasText(key)) {
            log.debug("从Redis获取到有效的媒体服务器认证信息");
            Map<String, String> result = new HashMap<>();
            result.put("puToken", puToken);
            result.put("key", key);
            return result;
        }

        // 3. 如果puToken或Key不存在或无效，则调用媒体服务器API获取新的
        log.debug("Redis中媒体服务器认证信息不存在或已过期，调用API获取新的");
        return requestMediaAuthInfo();
    }

    /**
     * 调用媒体服务器API获取认证信息
     * 
     * @return 包含puToken和Key的Map
     */
    private Map<String, String> requestMediaAuthInfo() {
        try {
            log.debug("appid:"+mediaServerAppId);
            // 构建请求URL
            String url = String.format("https://%s/auth/Login", mediaServerUrl);
            log.debug("请求媒体服务器认证信息，URL: {}", url);

            // 构建请求参数
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("appId", mediaServerAppId);
            // 可以根据需要添加其他请求参数

            // 发送POST请求
            String responseBody = restTemplate.postForObject(url, requestBody, String.class);
            log.debug("媒体服务器返回结果: {}", responseBody);

            // 解析响应结果
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(responseBody);

            // 提取puToken和Key
            String puToken = jsonNode.get("puToken").asText();
            String key = jsonNode.get("key").asText();

            // 验证获取结果
            if (!StringUtils.hasText(puToken) || !StringUtils.hasText(key)) {
                throw new RuntimeException("获取媒体服务器认证信息失败：返回的puToken或Key为空");
            }

            // 存储到Redis，设置30天过期时间
            storePuTokenToRedis(puToken);
            storeKeyToRedis(key);

            // 返回结果
            Map<String, String> result = new HashMap<>();
            result.put("puToken", puToken);
            result.put("key", key);
            return result;

        } catch (Exception e) {
            log.error("调用媒体服务器API失败: {}", e.getMessage());
            throw new RuntimeException("调用媒体服务器API失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从Redis获取puToken
     * 
     * @return puToken字符串，如果不存在则返回null
     */
    private String getPuTokenFromRedis() {
        try {
            return redisService.getMediaAuthToken("puToken");
        } catch (Exception e) {
            log.error("从Redis获取puToken失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 从Redis获取Key
     * 
     * @return Key字符串，如果不存在则返回null
     */
    private String getKeyFromRedis() {
        try {
            return redisService.getMediaAuthToken("key");
        } catch (Exception e) {
            log.error("从Redis获取Key失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 将puToken存储到Redis
     * 
     * @param puToken 要存储的puToken
     */
    private void storePuTokenToRedis(String puToken) {
        try {
            redisService.storeMediaAuthToken("puToken", puToken, 30);
        } catch (Exception e) {
            log.error("存储puToken到Redis失败: {}", e.getMessage());
        }
    }

    /**
     * 将Key存储到Redis
     * 
     * @param key 要存储的Key
     */
    private void storeKeyToRedis(String key) {
        try {
            redisService.storeMediaAuthToken("key", key, 30);
        } catch (Exception e) {
            log.error("存储Key到Redis失败: {}", e.getMessage());
        }
    }
}