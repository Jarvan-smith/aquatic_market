package com.aquaticmarket.util;

import com.aquaticmarket.config.DEVConfig;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;


/**
 * AES-256-CBC对称加密工具类
 */
public class AESUtil {
    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
    private static final String CHARSET = "UTF-8";
    private static final String secretKey = DEVConfig.getSecretKey();
    private static final String roleKey = DEVConfig.getRoleKey();
    private static final String productKey = DEVConfig.getProductKey();
    private static final String snapshotKey = DEVConfig.getSnapshotKey();

    /**
     * 加密原始数据
     * 
     * @param plainText 明文数据
     * @return Base64编码的加密结果（包含0iv）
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
    
    // 前端role加密专用，返回str
    public static String encRoleId(String roleId) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(roleKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new IvParameterSpec(new byte[16]));
            byte[] encrypted = cipher.doFinal(roleId.getBytes(CHARSET));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new RuntimeException("AES加密失败", e);
        }
    }

    //解密前端role专用，返回long（非不得已不许用）
    public static long decRoleId(String entedRoleId) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(roleKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new IvParameterSpec(new byte[16]));
            byte[] decoded = Base64.getDecoder().decode(entedRoleId);
            String strroledId = new String(cipher.doFinal(decoded), CHARSET);
            long roledId = Long.parseLong(strroledId);
            return roledId;
        } catch (Exception e) {
            throw new RuntimeException("AES解密失败", e);
        }
    }

    // 原文多次加密，密文不变
    public static String encProductId(String productId) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(productKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new IvParameterSpec(new byte[16]));
            byte[] encrypted = cipher.doFinal(productId.getBytes(CHARSET));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(encrypted);
        } catch (Exception e) {
            throw new RuntimeException("AES加密失败", e);
        }
    }

    public static long decProductId(String encProductId) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(productKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new IvParameterSpec(new byte[16]));
            byte[] decoded = Base64.getUrlDecoder().decode(encProductId);
            String strroledId = new String(cipher.doFinal(decoded), CHARSET);
            long roledId = Long.parseLong(strroledId);
            return roledId;
        } catch (Exception e) {
            throw new RuntimeException("AES解密失败", e);
        }
    }

    // 原文多次加密，密文不变
    public static String encSnapshotId(String snapshotId) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(snapshotKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new IvParameterSpec(new byte[16]));
            byte[] encrypted = cipher.doFinal(snapshotId.getBytes(CHARSET));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new RuntimeException("AES加密失败", e);
        }
    }

    public static long decSnapshotId(String encSnapshotId) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(snapshotKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new IvParameterSpec(new byte[16]));
            byte[] decoded = Base64.getDecoder().decode(encSnapshotId);
            String strroledId = new String(cipher.doFinal(decoded), CHARSET);
            long roledId = Long.parseLong(strroledId);
            return roledId;
        } catch (Exception e) {
            throw new RuntimeException("AES解密失败", e);
        }
    }

    /**
     * 使用随机IV的加密方法
     * 原文多次加密，密文不同
     * @param plainText 明文数据
     * @return Base64编码的加密结果（包含随机IV）
     */
    public static String encryptWithRandomIv(String plainText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            
            // 生成随机IV
            byte[] iv = new byte[16];
            SecureRandom secureRandom = new SecureRandom();
            secureRandom.nextBytes(iv);
            
            // 使用随机IV初始化密码器
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new IvParameterSpec(iv));
            
            // 执行加密
            byte[] encrypted = cipher.doFinal(plainText.getBytes(CHARSET));
            
            // 将IV和密文合并（IV在前，密文在后）
            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
            
            // 返回Base64编码的结果
            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new RuntimeException("AES加密失败（随机IV）", e);
        }
    }
    
    /**
     * 使用随机IV的解密方法（配合encryptWithRandomIv使用）
     * 
     * @param encryptedText Base64编码的加密数据（包含随机IV）
     * @return 原始明文数据
     */
    public static String decryptWithRandomIv(String encryptedText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(CHARSET), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            
            // 解码Base64字符串
            byte[] combined = Base64.getDecoder().decode(encryptedText);
            
            // 分离IV和密文
            byte[] iv = new byte[16];
            byte[] encrypted = new byte[combined.length - iv.length];
            System.arraycopy(combined, 0, iv, 0, iv.length);
            System.arraycopy(combined, iv.length, encrypted, 0, encrypted.length);
            
            // 使用提取的IV初始化密码器并解密
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new IvParameterSpec(iv));
            byte[] decrypted = cipher.doFinal(encrypted);
            
            return new String(decrypted, CHARSET);
        } catch (Exception e) {
            throw new RuntimeException("AES解密失败（随机IV）", e);
        }
    }
}
