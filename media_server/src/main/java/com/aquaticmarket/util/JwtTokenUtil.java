// - 1. JWT 核心功能 ：包含令牌生成（ generateToken ）、验证（ validateToken ）和用户信息提取（ extractUsername ）等方法
// - 2. 安全配置 ：使用 @Value 注入密钥和过期时间，通过 getSigningKey 方法创建安全密钥
// - 3. Spring 集成 ：添加 @Component 注解实现依赖注入
// - 4. JJWT 库集成 ：使用 io.jsonwebtoken 包处理 JWT 令牌的创建与解析

package com.aquaticmarket.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;


import jakarta.annotation.PostConstruct;

@Component
public class JwtTokenUtil {
    @Value("${jwt.Signing.V1}")
    private String key;
    private Key signingKey;
    
    // 使用@PostConstruct确保Spring已经完成所有依赖注入后再初始化signingKey
    @PostConstruct
    public void init() {
        this.signingKey = Keys.hmacShaKeyFor(key.getBytes());
    }

    public String extractAppId(String token) {
        String encryptedAppId = extractClaim(token, claims -> claims.get("AppId", String.class));
        return AESUtil.decrypt(encryptedAppId);
    }


    public String extractType(String token) {
        return extractClaim(token, claims -> claims.get("type", String.class));
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    public Boolean isType(String token, String type) {
        return extractType(token).equals(type);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public Date extractIssuedAt(String token) {
        return extractClaim(token, Claims::getIssuedAt);
    }

   

    /**
     * 生成私密令牌60秒
     */
    public String generatePrivateToken(String AppId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "private");
        claims.put("AppId", AESUtil.encrypt(AppId));
        long accessExpiration = 60000L;
        return createToken(claims, accessExpiration);
    }

    /**
     * 生成公开令牌35天
     */
    public String generatePublicToken(String AppId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "public");
        claims.put("AppId", AESUtil.encrypt(AppId));
        // 设置35天过期
        long refreshExpiration = 35 * 24 * 60 * 60 * 1000L;
        return createToken(claims, refreshExpiration);
    }
    private String createToken(Map<String, Object> claims, long expirationMillis) {
        return Jwts.builder()
                .setClaims(claims)
                .signWith(signingKey)
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expirationMillis))
                .compact();
    }
}