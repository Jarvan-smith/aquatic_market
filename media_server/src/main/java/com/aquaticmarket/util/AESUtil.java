package com.aquaticmarket.util;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Base64;


/**
 * AES-256-CBC对称加密工具类
 */
@Component
public class AESUtil {
    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
    private static final String CHARSET = "UTF-8";
    private static String secretKey;

    @Value("${aes.secret-key}")
    public void setSecretKey(String secretKey) {
        AESUtil.secretKey = secretKey;
    }

    /**
     * 加密原始数据
     * 
     * @param plainText 明文数据
     * @return Base64编码的加密结果（包含iv）
     */
    public static String encrypt(String plainText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new IvParameterSpec(new byte[16]));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(CHARSET));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new RuntimeException("AES加密失败", e);
        }
    }

    /**
     * 解密数据
     * 
     * @param encryptedText Base64编码的加密数据）
     * @return 原始明文数据
     */
    public static String decrypt(String encryptedText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new IvParameterSpec(new byte[16]));
            byte[] decoded = Base64.getDecoder().decode(encryptedText);
            return new String(cipher.doFinal(decoded), CHARSET);
        } catch (Exception e) {
            throw new RuntimeException("AES解密失败", e);
        }
    }
}
