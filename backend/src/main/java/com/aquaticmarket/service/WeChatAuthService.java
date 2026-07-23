// 认证业务增强层 ，提供带有重试机制和安全校验的认证服务：
// - @Retryable 注解实现微信API调用失败的指数退避重试（最多3次，间隔1秒）
// - validateSignature 方法实现增强版签名验证算法
// - 对原始微信会话数据进行初步校验和异常处理
// - 作为控制器与基础服务间的业务适配层
package com.aquaticmarket.service;

import com.aquaticmarket.exception.*;
import lombok.extern.slf4j.Slf4j;
import com.aquaticmarket.model.WeChatSession;

import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.apache.tomcat.util.codec.binary.Base64;

import cn.hutool.crypto.SecureUtil;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class WeChatAuthService {
    private final WeChatService weChatService;
    private final RedisService redisService;

    @Value("${wechat.app-secret}")
    private String appSecret;

    @Autowired
    public WeChatAuthService(WeChatService weChatService, RedisService redisService) {
        this.weChatService = weChatService;
        this.redisService = redisService;
    }

    @Retryable(value = {WeChatException.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2.0))
    public WeChatSession getSessionWithRetry(String code) {
        log.debug("WeChatAuthService Attempting to get WeChat session with code:"+ code.substring(0, 8) + "****");
        // 获取DTO对象并转换为Model
        com.aquaticmarket.dto.WeChatSession dtoSession = weChatService.getSession(code);
        WeChatSession session = new WeChatSession();
        session.setOpenId(dtoSession.getOpenId());
        session.setSessionKey(dtoSession.getSessionKey());
        session.setErrCode(dtoSession.getErrcode());
        session.setErrMsg(dtoSession.getErrmsg());
        
        if (session.getErrCode() != null) {
            log.error("WeChat session error: {} - {}", session.getErrCode(), session.getErrMsg());
            throw new WeChatException("Failed to get session: " + session.getErrMsg(), session.getErrCode());
        }
        
        if (session.getSessionKey() == null || session.getOpenId() == null) {
            log.error("Invalid session data: {}", session);
            throw new WeChatException("Invalid session data received from WeChat", session.getErrCode());
        }
        
        log.info("Successfully obtained session for openid: {}", session.getOpenId().substring(0, 8) + "****");
        // 存储session_key到Redis，TTL为0.5小时
        redisService.storeOpenIdBySessionKey(
            session.getOpenId(),
            session.getSessionKey(),
            1800
        );
        return session;
    }

    public boolean validateSignature(Map<String, String> params) {
        // 1. 提取参数
        String signature = params.get("signature");
        String timestamp = params.get("timestamp");
        String nonce = params.get("nonce");
        String echostr = params.get("echostr");
        
        // 2. 参数校验
        if (!StringUtils.hasText(signature) || !StringUtils.hasText(timestamp) || !StringUtils.hasText(nonce)) {
            log.warn("Missing signature parameters");
            return false;
        }
        
        // 3. 排序并拼接
        String[] arr = new String[]{appSecret, timestamp, nonce};
        Arrays.sort(arr);
        StringBuilder content = new StringBuilder();
        for (String s : arr) {
            content.append(s);
        }
        
        // 4. SHA-1加密
        String encryptedSignature = SecureUtil.sha1(content.toString());
        
        // 5. 对比签名
        boolean isValid = encryptedSignature.equals(signature);
        log.debug("Signature validation result: {}", isValid);
        
        return isValid;
    }

    /**
     * 解密微信用户加密数据
     * @param encryptedData 加密数据
     * @param sessionKey 会话密钥
     * @param iv 初始向量
     * @return 解密后的用户信息JSON字符串
     */
    public String decryptData(String encryptedData, String sessionKey, String iv) {
        try {
            // Base64解码
            byte[] sessionKeyBytes = Base64.decodeBase64(sessionKey);
            byte[] encryptedDataBytes = Base64.decodeBase64(encryptedData);
            byte[] ivBytes = Base64.decodeBase64(iv);

            // 初始化AES-CBC加密器
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            SecretKeySpec keySpec = new SecretKeySpec(sessionKeyBytes, "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(ivBytes);

            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec);
            byte[] decrypted = cipher.doFinal(encryptedDataBytes);

            // 返回解密后的JSON字符串
            return new String(decrypted, "UTF-8");
        } catch (Exception e) {
            log.error("Failed to decrypt data: {}", e.getMessage());
            throw new BusinessException(500,"用户信息解密失败");
        }
    }
}