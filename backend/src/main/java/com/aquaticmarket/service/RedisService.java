package com.aquaticmarket.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.concurrent.TimeUnit;
import com.aquaticmarket.util.JwtTokenUtil;
// import java.security.PrivateKey;

import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.beans.factory.annotation.Value;

@Slf4j
@Service
public class RedisService {
    private final RedisTemplate<String, String> redisTemplate;

    public RedisService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 存储session_key到Redis
     * @param openId 用户唯一标识
     * @param sessionKey 微信会话密钥
     * @param expireSeconds 过期时间(秒)
     */
    public void storeOpenIdBySessionKey(String sessionKey, String openId, long expireSeconds) {
        redisTemplate.opsForValue().set(
            sessionKey,
            openId,
            expireSeconds,
            TimeUnit.SECONDS
        );
    }
    /**
     * 存储session_key到Redis
     * @param openId 用户唯一标识
     * @param sessionKey 微信会话密钥
     * @param expireSeconds 过期时间(秒)
    */
    public void storePrivateKeyByOpenId(String openId, String privateKey, long expireSeconds) {
        redisTemplate.opsForValue().set(
            openId,
            privateKey,
            expireSeconds,
            TimeUnit.SECONDS
        );
    }
    
    public String getOpenIdBySessionKey(String sessionKey) {
        return redisTemplate.opsForValue().get(sessionKey);
    }

    public String getPrivateKeyByOpenid(String Openid) {
        return redisTemplate.opsForValue().get(Openid);
    }

    /**
     * 存储refresh_token到Redis
     * @param userId 用户ID
     * @param refreshToken 刷新令牌
     * @param expireDays 过期时间(天)
     */
    public void storeRefreshToken(long roleId, String refreshToken, long expireDays) {
        redisTemplate.opsForValue().set(
            "refresh_token:" + roleId,
            refreshToken,
            expireDays,
            TimeUnit.DAYS
        );
    }

    /**
     * 验证refresh_token
     * @param roleId 用户ID
     * @param refreshToken 待验证的刷新令牌
     * @return 是否有效
     */

    public boolean validateRefreshToken(String refreshToken) {
        long roleId = Long.valueOf(JwtTokenUtil.extractRoleId(refreshToken));
        String key = "refresh_token:" + roleId;
        Long expire = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        log.debug("expire:"+expire);
        if (expire == null || expire <= 0) {
            return false;
        }
        String storedToken = redisTemplate.opsForValue().get(key);
        log.debug("refreshToken:"+refreshToken);
        log.debug("storedToken:"+storedToken);
        log.debug("refreshToken.equals(storedToken):"+refreshToken.equals(storedToken));
        return refreshToken != null && refreshToken.equals(storedToken);
    }
    /**
     * 验证refresh_token
     * @param roleId 用户ID
     * @param accessToken 待验证的刷新令牌
     * @return 是否有效
     */

    public boolean validateAccessToken( String accessToken) {
            long roleId =Long.valueOf(JwtTokenUtil.extractRoleId(accessToken));
            String key = "refresh_token:" + roleId;
            Long expire = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            if (expire == null || expire <= 0) {
                log.debug("expire:"+expire);
                return false;
            }
            String storedToken = redisTemplate.opsForValue().get(key);
            log.debug("storedToken(refresh):"+storedToken);
            boolean tokenPairValid = JwtTokenUtil.validateAccessTokenWithRefreshToken(accessToken, storedToken);
            log.debug("tokenPairValid:"+tokenPairValid);
            return accessToken != null && tokenPairValid;
    }

    /**
     * 从Redis获取媒体服务器认证信息
     * @param key Redis键名
     * @return 存储的值，如果不存在则返回null
     */
    public String getMediaAuthToken(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 存储媒体服务器认证信息到Redis
     * @param key Redis键名
     * @param value 要存储的值
     * @param expireDays 过期时间(天)
     */
    public void storeMediaAuthToken(String key, String value, long expireDays) {
        redisTemplate.opsForValue().set(
            key,
            value,
            expireDays,
            TimeUnit.DAYS
        );
    }

    // 记录硬件ID的访问并判断是否超过滑动窗口阈值（最近1分钟>100次）
    public boolean recordAccessAndCheckLimit(String hardwareId, long windowMillis, long limit) {
        if (!StringUtils.hasText(hardwareId)) {
            return false; // 无硬件ID不做限流
        }
        long now = System.currentTimeMillis();
        String key = "access_times:" + hardwareId;
        String blockKey = "rate_block:" + hardwareId;
        try {
            // 如果已处于封禁期，直接限流
            Long blockTtl = redisTemplate.getExpire(blockKey, TimeUnit.MILLISECONDS);
            if (blockTtl != null && blockTtl > 0) {
                return true;
            }
            // 以时间戳作为member与score，写入当前访问
            redisTemplate.opsForZSet().add(key, String.valueOf(now), now);
            // 移除窗口外的过期记录
            redisTemplate.opsForZSet().removeRangeByScore(key, 0, now - windowMillis);
            Long count = redisTemplate.opsForZSet().zCard(key);
            // 设置合理过期，避免热key长期占用（2倍窗口）
            redisTemplate.expire(key, windowMillis * 2, TimeUnit.MILLISECONDS);
            boolean overLimit = count != null && count > limit;
            if (overLimit && requestBlockMillis > 0) {
                // 命中阈值后，设置封禁期，期间所有请求直接返回403
                redisTemplate.opsForValue().set(blockKey, "1", requestBlockMillis, TimeUnit.MILLISECONDS);
            }
            return overLimit;
        } catch (Exception e) {
            log.error("Rate limit check failed for {}: {}", hardwareId, e.getMessage());
            return false; // 限流失败时放行，避免误伤
        }
    }

    @Value("${request.rate.window-millis:60000}")
    private long requestWindowMillis;

    @Value("${request.rate.limit:100}")
    private long requestLimit;

    @Value("${request.rate.block-millis:0}")
    private long requestBlockMillis;

    public boolean isAccessLimited(String hardwareId) {
        return recordAccessAndCheckLimit(hardwareId, requestWindowMillis, requestLimit);
    }
}