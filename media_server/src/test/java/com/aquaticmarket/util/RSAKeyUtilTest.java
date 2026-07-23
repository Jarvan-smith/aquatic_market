package com.aquaticmarket.util;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import lombok.extern.slf4j.Slf4j;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import com.aquaticmarket.service.RedisService;
import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
public class RSAKeyUtilTest {

    @Autowired
    public  RedisService redisService;

    @Test
    public void testEncodeAndDecodePrivateKey() {
        // 生成密钥对
        KeyPair keyPair = RSAKeyUtil.generateKeyPair();
        // 编码私钥
        String encodedPrivateKey = RSAKeyUtil.encodePrivateKey(keyPair);
        // 解码私钥
        PrivateKey decodedPrivateKey = RSAKeyUtil.decodePrivateKey(encodedPrivateKey);
        // 验证解码后的私钥与原始私钥是否相同
        assertArrayEquals(keyPair.getPrivate().getEncoded(), decodedPrivateKey.getEncoded());
    }
    
    @Test
    public void testEncodeAndDecodePublicKey() {
        // 生成密钥对
        KeyPair keyPair = RSAKeyUtil.generateKeyPair();
        // 编码公钥
        String encodedPublicKey = RSAKeyUtil.encodePublicKey(keyPair);
        // 解码公钥
        PublicKey decodedPublicKey = RSAKeyUtil.decodePublicKey(encodedPublicKey);
        // 验证解码后的公钥与原始公钥是否相同
        assertArrayEquals(keyPair.getPublic().getEncoded(), decodedPublicKey.getEncoded());
    }
    
    @Test
    public void testEncryptDecrypt() {
        // 生成密钥对
        KeyPair keyPair = RSAKeyUtil.generateKeyPair();
        // 准备测试数据
        String testData = "这是一个测试消息2256";
        log.debug("testData："+testData);
        // System.out.println("oringeData:"+testData);
        // 数据转换为字节数组
        byte[] data = testData.getBytes();

        // ——————————————————————————————————————使用公钥加密————————————————————————————————————————————
        String encodedPublicKey = RSAKeyUtil.encodePublicKey(keyPair);
        PublicKey publicKey =  keyPair.getPublic();
        // 解码PublicKey
        PublicKey decodedPublicKey = RSAKeyUtil.decodePublicKey(encodedPublicKey);
        if (decodedPublicKey.equals(publicKey)) {
            System.out.println("public_key_is_the_same");
        }

        // 进行加密
        byte[] encryptedData = RSAKeyUtil.encrypt(data, decodedPublicKey);
        // 编码加密内容
        String encodeData = Base64.getEncoder().encodeToString(encryptedData);
        // 验证加密后的数据不为null且长度大于0
        assertNotNull(encryptedData, "加密后的数据不应为null");
        assertTrue(encryptedData.length > 0, "加密后的数据长度应大于0");
        
        // ——————————————————————————————————————使用私钥解密————————————————————————————————————————————
        String encodedPrivateKey = RSAKeyUtil.encodePrivateKey(keyPair);
        // 解码PrivateKey
        PrivateKey decodedPrivateKey = RSAKeyUtil.decodePrivateKey(encodedPrivateKey);
        PrivateKey privateKey = keyPair.getPrivate();
        if ( decodedPrivateKey.equals(privateKey)){
             System.out.println("private_key_is_the_same");
        }
        // 解码加密内容
        byte[] decodedEncryptedData = Base64.getDecoder().decode(encodeData);
        // 进行解密
        byte[] decryptedData = RSAKeyUtil.decrypt(decodedEncryptedData, decodedPrivateKey);
        // 验证解密后的数据不为null
        assertNotNull(decryptedData, "解密后的数据不应为null");
        // 编码解密内容
        String decryptedString = new String(decryptedData);
        System.out.println("decryptedString:"+decryptedString);
        
        // 验证解密后的数据与原始数据相同
        assertEquals(testData, decryptedString, "解密后的数据应与原始数据相同");
    }
    @Test
    public void testEncryptIVIsNot0() { 
        KeyPair keyPair = RSAKeyUtil.generateKeyPair();
        String publicKey1 = RSAKeyUtil.encodePublicKey(keyPair);
        KeyPair keyPair2 = RSAKeyUtil.generateKeyPair();
        String publicKey2 = RSAKeyUtil.encodePublicKey(keyPair2);
        System.out.println("publicKey1:"+publicKey1);
        System.out.println("publicKey2:"+publicKey2);
    }
    @Test
    public void testDecryptWithprivateKey() {
        // 模拟前端加密过程
        
        String publicKeyStr = "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCUfc5HWFY6JIvuF2KdAeYjO4Ysjhy/DadXf2LOyYHcnmztU9adNFXY67VZPcR5UwZNmkjG/nTdKYX/Sfrre0en7Xos31BMUTpw9YO/4+DqRD+mlVJMEHn9njAVnEDpzegJ+VoUXgRdWELaDOHycDApL5n9gvUaaaFG12CyPzmm4QIDAQAB";
        System.out.println("生成的公钥（提供给前端）: " + publicKeyStr);
        
        // 2. 模拟前端获取公钥并加密数据
        String originalData = "http://usr/avatar_1756604348573.jpg";
        System.out.println("原始数据: " + originalData);
        
        // 前端加密流程：获取公钥 -> 解析公钥 -> 加密数据 -> Base64编码
        PublicKey publicKey = RSAKeyUtil.decodePublicKey(publicKeyStr);
        byte[] encryptedData = RSAKeyUtil.encrypt(originalData.getBytes(), publicKey);
        String base64EncryptedData = Base64.getEncoder().encodeToString(encryptedData);
        System.out.println("前端加密并Base64编码后的数据: " + base64EncryptedData);
        
        // 3. 模拟前端发送加密数据到后端，后端解密
        // 后端解密流程：Base64解码 -> 获取私钥 -> 解密数据
        byte[] decodedEncryptedData = Base64.getDecoder().decode(base64EncryptedData);
        String privatekeystr = "MIICdgIBADANBgkqhkiG9w0BAQEFAASCAmAwggJcAgEAAoGBAJR9zkdYVjoki+4XYp0B5iM7hiyOHL8Np1d/Ys7JgdyebO1T1p00VdjrtVk9xHlTBk2aSMb+dN0phf9J+ut7R6fteizfUExROnD1g7/j4OpEP6aVUkwQef2eMBWcQOnN6An5WhReBF1YQtoM4fJwMCkvmf2C9RppoUbXYLI/OabhAgMBAAECgYAExUPuy9o9VPY/6HVtGOYFZMCrRseKpcwmBfwtK5El/tr+Bu8Cru9BIFV7r/3TbgTqUlYbOoqTnmVlLcHHdfb31AZr6ls8kTkOrc8hM20QZuJNEKenDZCWzjrr8gqXOo87uu0GkfQZV8dmYSCTybFWHbo39vDaa6X0w9SdEnd9ZwJBAKn0vT98FrDHs7SMRYwphXsaUorYYO/0fLsihXy9a7EUpKpPuCKazhE1vwq74svCwhy4kEg80YdoKocHw/iG1xcCQQDfqyKQy2dcSK6t/ftHNY94BeeHzicK7DLpSXvSmxu7IsGiW1ZWcdowhzg/ISWtaN3Lh40Qy3OPcBQC2dL4Y6zHAkBNfr4IQ5GpG/YyHj/cEFa/8hmvG8jfwTBat/v8C/cd8JbA3cbNaJ8Ls+EfiNp6JJ0UMYgAmFLGFlZF6eGO4hUTAkBJIza8TibQQFwOPPzLvjHZt2SMPdb6dV34drTsmxeoS6cxpdhHkBcewzibPAWL/Lx57ysrkLuK7cU9YWjhHAbFAkEAoMlzo5c8LqyQVvdHsnRXPLdDW4RwCcJ/XPCEVYLmecePAOjuYcRute41zwYWVew9o7K5i3wEtEq6q3d/rhANew==";
        PrivateKey privateKey = RSAKeyUtil.decodePrivateKey(privatekeystr);
        byte[] decryptedData = RSAKeyUtil.decrypt(decodedEncryptedData, privateKey);
        String decryptedStr = new String(decryptedData);
        System.out.println("后端解密后的数据: " + decryptedStr);
        
        String frontendstr = "hvZQJ8aFVSJ7mKLY6saurht5oec714xwWoxOtvFALo6CUgHWOuukyup/Vg6UY3sry+b/egMg9PHp+pRSBx146Qzk2KYnwICr4ARWqZVvPQjik7v3/DkpC5i+SeHlu3zkkGR/UyDa0Kl303MF2u+DGr/S7QNJ5pc8slYNik/DMr0=";
        System.out.println("前端实际发送的加密数据: " + frontendstr);
        
        try {
            // 正确的解密流程：先进行Base64解码，再解密
            byte[] frontendDecodedData = Base64.getDecoder().decode(frontendstr);
            System.out.println("前端数据Base64解码后的长度: " + frontendDecodedData.length + " 字节");
            
            // 解密
            byte[] decryptedbyte = RSAKeyUtil.decrypt(frontendDecodedData, privateKey);
            String decString = new String(decryptedbyte);
            System.out.println("前端数据解密后的结果: " + decString);
        } catch (Exception e) {
            System.out.println("解密前端数据时出错: " + e.getMessage());
            e.printStackTrace();
        }

        
    }
    
}