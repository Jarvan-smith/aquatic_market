// - 1. JWT 核心功能 ：包含令牌生成（ generateToken ）、验证（ validateToken ）和用户信息提取（ extractUsername ）等方法
// - 2. 安全配置 ：使用 @Value 注入密钥和过期时间，通过 getSigningKey 方法创建安全密钥
// - 3. Spring 集成 ：添加 @Component 注解实现依赖注入
// - 4. JJWT 库集成 ：使用 io.jsonwebtoken 包处理 JWT 令牌的创建与解析

package com.aquaticmarket.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import com.aquaticmarket.config.DEVConfig;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
// import jakarta.annotation.PostConstruct;

@Slf4j
public class JwtTokenUtil {
    private static Key signingKey = Keys.hmacShaKeyFor(DEVConfig.getSigningSecret().getBytes());

    public static String extractRoleId(String token) {
        String encryptedRoleId = extractClaim(token, claims -> claims.get("roleId", String.class));
        return AESUtil.decrypt(encryptedRoleId);
    }

    public static String extractRoleType(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public static String extractType(String token) {
        return extractClaim(token, claims -> claims.get("type", String.class));
    }

    public static Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public static <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    public static Boolean isType(String token, String type) {
        return extractType(token).equals(type);
    }

    private static Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public static Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public static Date extractIssuedAt(String token) {
    return extractClaim(token, Claims::getIssuedAt);
    }

    /**
     * 提取令牌对ID
     */
    public static String extractTokenPairId(String token) {
        return extractClaim(token, claims -> claims.get("tokenPairId", String.class));
    }

    /**
     * 生成访问令牌
     */
    public static String generateAccessToken(long roleId, String roleType, String tokenPairId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "access");
        claims.put("roleId", AESUtil.encrypt(Long.toString(roleId)));
        claims.put("tokenPairId", tokenPairId);
        long accessExpiration = 3600000L;
        return createToken(claims, roleType, accessExpiration);
    }

    /**
     * 生成刷新令牌
     */
    public static String generateRefreshToken(long roleId, String roleType, String tokenPairId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "refresh");
        claims.put("roleId", AESUtil.encrypt(Long.toString(roleId)));
        claims.put("tokenPairId", tokenPairId);
        // 设置30天过期
        long refreshExpiration = 30 * 24 * 60 * 60 * 1000L;
        return createToken(claims, roleType, refreshExpiration);
    }

    /**
     * 成对生成令牌
     */
    public static TokenPair generateTokenPair(long roleId, String roleType) {
        // 生成唯一的令牌对ID
        String tokenPairId = generateTokenPairId();
        
        // 生成访问令牌和刷新令牌
        String accessToken = generateAccessToken(roleId, roleType, tokenPairId);
        String refreshToken = generateRefreshToken(roleId, roleType, tokenPairId);
        
        // 返回令牌对
        return new TokenPair(accessToken, refreshToken, tokenPairId);
    }

    /**
     * 生成唯一的令牌对ID
     */
    private static String generateTokenPairId() {
        return UUID.randomUUID().toString();
    }

    /**
     * 验证访问令牌是否与刷新令牌匹配
     */
    public static boolean validateAccessTokenWithRefreshToken(String accessToken, String refreshToken) {
        // 检查两个令牌是否都有效且未过期
        if (isTokenExpired(accessToken) || isTokenExpired(refreshToken)) {
            log.debug("isTokenExpired:"+isTokenExpired(accessToken));
            log.debug("isTokenExpired:"+isTokenExpired(refreshToken));
            return false;
        }
        
        // 检查令牌类型
        if (!isType(accessToken, "access") || !isType(refreshToken, "refresh")) {
            log.debug("isType(accessToken, access):"+isType(accessToken, "access"));
            log.debug("isType(refreshToken, refresh):"+isType(refreshToken, "refresh"));
            return false;
        }
        
        // 检查角色ID是否匹配
        String accessRoleId = extractRoleId(accessToken);
        String refreshRoleId = extractRoleId(refreshToken);
        if (!accessRoleId.equals(refreshRoleId)) {
            log.debug("refreshRoleId:"+refreshRoleId);
            log.debug("accessRoleId:"+accessRoleId);
            return false;
        }
        
        // 检查令牌对ID是否匹配
        String accessTokenPairId = extractTokenPairId(accessToken);
        String refreshTokenPairId = extractTokenPairId(refreshToken);
        log.debug("accessTokenPairId:"+accessTokenPairId);
        log.debug("accessTokenPairId.equals(refreshTokenPairId):"+accessTokenPairId.equals(refreshTokenPairId));
        return accessTokenPairId != null && accessTokenPairId.equals(refreshTokenPairId);
    }

    private static String createToken(Map<String, Object> claims, String roleType, long expirationMillis) {
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(roleType)
                .signWith(signingKey)
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expirationMillis))
                .compact();
    }

    /**
     * 验证令牌是否有效
     */
    public static Boolean validateToken(String token, long roleId) {
        final long extractedRoleId = Long.parseLong(extractRoleId(token));
        return ((extractedRoleId == roleId) && !isTokenExpired(token));
    }

    /**
     * 令牌对类，用于存储访问令牌和刷新令牌
     */
    public static class TokenPair {
        private final String accessToken;
        private final String refreshToken;
        private final String tokenPairId;
        
        public TokenPair(String accessToken, String refreshToken, String tokenPairId) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.tokenPairId = tokenPairId;
        }
        
        public String getAccessToken() {
            return accessToken;
        }
        
        public String getRefreshToken() {
            return refreshToken;
        }
        
        public String getTokenPairId() {
            return tokenPairId;
        }
    }
}