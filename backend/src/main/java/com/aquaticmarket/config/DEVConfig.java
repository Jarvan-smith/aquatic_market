package com.aquaticmarket.config;

//读取配置信息以供静态调用
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class DEVConfig {
    private static String secretKey;
    private static String roleKey;
    private static String productKey;
    private static String snapshotKey;
    private static String signingSecret;
    private static String appId;
    private static String appSecret;
    private static long userMaxMediaSize;
    
    // 微信支付配置
    private static String mchId;
    private static String payApiV2;
    private static String payApiV3;
    private static String notifyUrl;
    private static String certPath;
    private static String certNum;

    //---------------------------------------SETTER-------------------------------------------
    @Value("${aes.secret-key}")
    public void setSecretKey(String key) {
        if (key == null || key.length() != 32) {
            throw new IllegalArgumentException("AES密钥必须为32字节");
        }
        DEVConfig.secretKey = key;
    }

    @Value("${wechat.app-id}")
    public void appId (String key) {
        DEVConfig.appId = key;
    }

    @Value("${wechat.app-secret}")
    public void appSecret (String key) {
        DEVConfig.appSecret = key;
    }

    @Value("${aes.role-key}")
    public void setRoleKey(String key) {
        DEVConfig.roleKey = key;
    }

    @Value("${aes.product-key}")
    public void setProductKey(String key) {
        DEVConfig.productKey = key;
    }

    @Value("${aes.snapshot-key}")
    public void setSnapshotKey(String key) {
        DEVConfig.snapshotKey = key;
    }
    
    @Value("${jwt.Signing.V1}")
    public void setSigningKey(String key) {
        DEVConfig.signingSecret = key;
    }
    
    @Value("${mediaServer.usermaxsize}")
    public void setUserMaxMediaSize(String key) {
        DEVConfig.userMaxMediaSize = Long.valueOf(key);
    }
    
    // 微信支付配置的setter方法
    @Value("${wechat.pay.mch-id}")
    public void setMchId(String key) {
        DEVConfig.mchId = key;
    }
    
    @Value("${wechat.pay.api-v2}")
    public void setPayApiV2(String key) {
        DEVConfig.payApiV2 = key;
    }
    
    @Value("${wechat.pay.api-v3}")
    public void setPayApiV3(String key) {
        DEVConfig.payApiV3 = key;
    }
    
    @Value("${wechat.pay.notify-url}")
    public void setNotifyUrl(String key) {
        DEVConfig.notifyUrl = key;
    }
    
    @Value("${wechat.pay.cert-path}")
    public void setCertPath(String key) {
        DEVConfig.certPath = key;
    }
    
    @Value("${wechat.pay.cert-num}")
    public void setCertNum(String key) {
        DEVConfig.certNum = key;
    }

    //---------------------------------------GETTER-------------------------------------------
    public static String getSecretKey() {
        return secretKey;
    }

    public static String getRoleKey() {
        return roleKey;
    }

    public static String getProductKey() {
        return productKey;
    }

    public static String getSnapshotKey() {
        return snapshotKey;
    }

    public static String getSigningSecret() {
        return signingSecret;
    }

    public static String getAppId() {
        return appId;
    }
    public static String getAppSecret() {
        return appSecret;
    }
    public static long getUserMaxMediaSize() {
        return userMaxMediaSize;
    }
    
    // 微信支付配置的getter方法
    public static String getMchId() {
        return mchId;
    }
    
    public static String getPayApiV2() {
        return payApiV2;
    }
    
    public static String getPayApiV3() {
        return payApiV3;
    }
    
    public static String getNotifyUrl() {
        return notifyUrl;
    }
    
    public static String getCertPath() {
        return certPath;
    }
    
    public static String getCertNum() {
        return certNum;
    }

}