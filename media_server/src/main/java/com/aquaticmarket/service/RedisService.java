package com.aquaticmarket.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.concurrent.TimeUnit;
import com.aquaticmarket.util.JwtTokenUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class RedisService {
    @Autowired
    private  RedisTemplate<String, String> redisTemplate;
    
    @Autowired
    private  JwtTokenUtil jwtTokenUtil;

    public void storeUserIdByAppId(String AppId, String UserId, long expireSeconds) {
        redisTemplate.opsForValue().set(
            AppId,
            UserId,
            expireSeconds,
            TimeUnit.SECONDS
        );
    }

    public void storeTotalSizeByUserId(long UserId, long TotalSize, long expireSeconds) {
        redisTemplate.opsForValue().set(
            "UserId"+Long.toString(UserId),
            Long.toString(TotalSize),
            expireSeconds,
            TimeUnit.SECONDS
        );
    }
   
    /**
     * 存储session_key到Redis
     * @param Key 获取私密令牌的秘钥
     * @param PrivateToken 私密令牌
     * @param expireSeconds 过期时间(秒)
    */
    public void storeKeyByPrivateToken(String PrivateToken, String Key, long expireSeconds) {
        redisTemplate.opsForValue().set(
            PrivateToken,
            Key,
            expireSeconds,
            TimeUnit.SECONDS
        );
    }

    /**
     * 存储Public_token到Redis
     * @param AppId 用户标识符
     * @param expireDays 过期时间(天)
     */
    public void storeAppIdByPublicToken(String PublicToken, String AppId, long expireDays) {
        redisTemplate.opsForValue().set(
            PublicToken,
            AppId,
            expireDays,
            TimeUnit.DAYS
        );
    }
    public String getKeyByPrivateToken(String PrivateToken) {
        return redisTemplate.opsForValue().get(PrivateToken);
    }

    public String getUserIdByAppId(String AppId) {
        return redisTemplate.opsForValue().get(AppId);
    }
    
    public String getTotalSizeByUserId(long UserId) {
        return redisTemplate.opsForValue().get("UserId"+UserId);
    }

    /**
     * 获取Redis键的过期时间（秒）
     * @param key Redis键名
     * @return 过期时间（秒），如果键不存在或没有设置过期时间则返回null
     */
    public Long getExpireSeconds(String key) {
        return redisTemplate.getExpire(key, TimeUnit.SECONDS);
    }


    /**
     * 验证Public_token
     * @param PublicToken 待验证的令牌
     * @return 是否有效
     */

    public boolean validatePublicToken(String PublicToken) {
        String AppId = jwtTokenUtil.extractAppId(PublicToken);
        System.out.println("publictokenAppId:"+AppId);
        String type = jwtTokenUtil.extractType(PublicToken);
        System.out.println("publictokentype:"+type);
        if (!type.equals("public")) {
            return false;
        }

        Long expire = redisTemplate.getExpire(PublicToken, TimeUnit.SECONDS);
        System.out.println("publictokenexpire:"+expire);
        
        if (expire == null || expire <= 0) {
            return false;
        }
        String storedAppId = redisTemplate.opsForValue().get(PublicToken);
        System.out.println("publictokenstoredAppId:"+storedAppId);

        return AppId != null && AppId.equals(storedAppId);
    }
    /**
     * 验证PrivateToken
     * @param PrivateToken 待验证的令牌
     * @return 是否有效
     */

    public boolean validatePrivateToken( String PrivateToken) {
            if(!jwtTokenUtil.extractType(PrivateToken).equals("private")){
                return false;
            }
            String AppId =jwtTokenUtil.extractAppId(PrivateToken);
            
            Long expire = redisTemplate.getExpire(AppId, TimeUnit.SECONDS);
            if (expire == null || expire <= 0) {
                return false;
            }
            String storedKey = getKeyByPrivateToken(PrivateToken);
            
            return PrivateToken != null && storedKey != null;
    }

}