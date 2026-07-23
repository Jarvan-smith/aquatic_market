package com.aquaticmarket.util;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.aquaticmarket.service.RedisService;

@SpringBootTest
public class JwtTokenUtilTest {
    @Autowired
    private JwtTokenUtil jwtTokenUtil;
    
    @Autowired
    private RedisService redisService;
    
    private final String AppId = "sssaasasaAquat526arketSecretKeyForJWTTokenSigning2023";
    @Test
    public  void testJWTUtil() {
        String Key = AESUtil.encrypt(AppId);
        System.out.println("Key:"+Key);
        String publicToken = jwtTokenUtil.generatePublicToken(AppId);
        System.out.println("publicToken:"+publicToken);
        String PrivateToken = jwtTokenUtil.generatePrivateToken(AppId);
        System.out.println("PrivateToken:"+PrivateToken);
    }
}
