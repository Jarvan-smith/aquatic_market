package com.aquaticmarket.util;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class AESUTuilTest {
    @Test
    public void testAESUtil() {

        // 测试加密解密
        String plainText = "sssaasasaAquat526arketSecretKeyForJWTTokenSigning2023";
        String encrypted = AESUtil.encrypt(plainText);
        System.out.println("加密后: " + encrypted);
        String decrypted = AESUtil.decrypt(encrypted);
        System.out.println("解密后: " + decrypted);

    }
}