// 微信API通信层 ，负责与微信开放平台直接交互的基础服务：
// - 通过 getSession 方法构造并调用微信 jscode2session 接口
// - 封装appid、secret等敏感配置参数（通过 @Value 注入）
// - 使用 RestTemplate 发送HTTP请求获取原始会话数据
// - 直接返回微信平台标准响应格式（未经过业务处理）
package com.aquaticmarket.service;

import org.springframework.beans.factory.annotation.Value;
import jakarta.annotation.PostConstruct;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.RestTemplate;
import com.aquaticmarket.dto.WeChatSession;
import com.aquaticmarket.dto.WeChatPhoneResponse;
import com.aquaticmarket.config.DEVConfig;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import org.springframework.util.StringUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.security.KeyFactory;

@Slf4j
@Service
public class WeChatService {

    private static String appId = DEVConfig.getAppId();
    private static String appSecret = DEVConfig.getAppSecret();
    @Autowired
    private StringRedisTemplate redisTemplate;
    private static final RestTemplate restTemplate = new RestTemplate();
    private static WeChatService instance;
    
    // 微信支付平台公钥ID
    @Value("${wechat.pay.publicKeyId}")
    private String wxPayPlatformPublicKeyId;
    
    // 微信支付平台公钥文件路径
    @Value("${wechat.pay.publicKey-path}")
    private String wxPayPublicKeyPath;
    
    
    
    @PostConstruct
    public void init() {
        // 初始化时保存实例引用
        instance = this;
    }
    
    // 静态方法获取redisTemplate
    private static StringRedisTemplate getRedisTemplate() {
        if (instance == null || instance.redisTemplate == null) {
            throw new RuntimeException("WeChatService is not initialized properly");
        }
        return instance.redisTemplate;
    }

    public WeChatSession getSession(String code) {
        log.debug("appId:"+appId);
        log.debug("appSecret:"+appSecret);
        log.debug("WeChatService Attempting to get WeChat session with code: {}", code.substring(0, 8) + "****");
        String url = String.format("https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                appId, appSecret, code);
        
        try {
            // 先获取字符串响应
            String responseBody = restTemplate.getForObject(url, String.class);
            log.debug("WeChat session responseBody: {}", responseBody);
            
            // 使用ObjectMapper手动解析JSON
            ObjectMapper objectMapper = new ObjectMapper();
            return objectMapper.readValue(responseBody, WeChatSession.class);
        } catch (Exception e) {
            log.error("Failed to parse WeChat session response: {}", e.getMessage());
            throw new RuntimeException("获取微信会话失败: " + e.getMessage());
        }
    }

    /**
     * 调用微信接口获取手机号
     */
    public static WeChatPhoneResponse getPhoneNumber(String code) {
        // 根据微信文档规范编码access_token
        String url = String.format("https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=%s", 
            java.net.URLEncoder.encode(getAccessToken(), java.nio.charset.StandardCharsets.UTF_8));
        log.debug("url:"+url);
        log.debug("code:"+code);
        
        Map<String, String> requestBody = new HashMap<>();
        requestBody.put("code", code);
        return restTemplate.postForObject(url, requestBody, WeChatPhoneResponse.class);
    }

    /**
     * 获取微信接口调用凭证access_token
     * 从Redis缓存获取，缓存不存在或过期时调用微信接口获取并缓存
     * @return access_token
     */
    public static String getAccessToken() {
        // 1. 定义Redis键
        String redisKey = "wechat:access_token:" + appId;

        // 2. 从Redis获取缓存
        StringRedisTemplate redisTemplate = getRedisTemplate();
        String accessToken = redisTemplate.opsForValue().get(redisKey);
        if (StringUtils.hasText(accessToken)) {
            return accessToken;
        }

        // 3. 缓存不存在，调用微信接口获取
        String url = String.format("https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s",
                appId, appSecret);
        
        try {
            String responseBody = restTemplate.getForObject(url, String.class);
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(responseBody);
            accessToken = jsonNode.get("access_token").asText();
            int expiresIn = jsonNode.get("expires_in").asInt();

            // 4. 存入Redis并设置过期时间（提前60秒过期，避免缓存过期问题）
            getRedisTemplate().opsForValue().set(redisKey, accessToken, expiresIn - 60, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new RuntimeException("获取access_token失败: " + e.getMessage());
        }

        return accessToken;
    }
    
    /**
     * 微信支付预支付请求
     * 调用微信支付V3接口生成预支付交易会话标识(prepay_id)
     * 接口文档：https://pay.weixin.qq.com/doc/v3/merchant/4012791856
     * 
     * @param openid 支付者openid
     * @param totalAmount 订单总金额（单位：分）
     * @param outTradeNo 商户订单号
     * @param description 商品描述
     * @return prepay_id 预支付交易会话标识
     */
    public String getPrepayId(String openid, java.math.BigDecimal totalAmount, String outTradeNo, String description) {
        try {
            // 1. 构造请求URL
            String url = "https://api.mch.weixin.qq.com/v3/pay/transactions/jsapi";
            
            // 2. 构造请求JSON参数
            String requestBody = String.format(
                    "{\"appid\":\"%s\",\"mchid\":\"%s\",\"description\":\"%s\",\"out_trade_no\":\"%s\",\"notify_url\":\"%s\",\"amount\":{\"total\":%d,\"currency\":\"CNY\"},\"payer\":{\"openid\":\"%s\"}}",
                    DEVConfig.getAppId(), DEVConfig.getMchId(), description, outTradeNo, DEVConfig.getNotifyUrl(), totalAmount.longValue(), openid
            );
            
            // 3. 生成请求签名
            String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
            String nonceStr = UUID.randomUUID().toString().replaceAll("-", "");
            String signature = generateV3Signature("POST", "/v3/pay/transactions/jsapi", timestamp, nonceStr, requestBody);
            
            // 4. 构造请求头
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
            headers.set("Authorization", String.format(
                    "WECHATPAY2-SHA256-RSA2048 mchid=\"%s\",nonce_str=\"%s\",signature=\"%s\",timestamp=\"%s\",serial_no=\"%s\"",
                    DEVConfig.getMchId(), nonceStr, signature, timestamp, DEVConfig.getCertNum()
            ));
            
            // 5. 发送POST请求
            log.info("微信支付JSAPI下单请求: {}", requestBody);
            String responseBody = restTemplate.postForObject(
                    url, 
                    new org.springframework.http.HttpEntity<>(requestBody, headers),
                    String.class
            );
            log.info("微信支付JSAPI下单响应: {}", responseBody);
            
            // 6. 解析响应获取prepay_id
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode responseJson = objectMapper.readTree(responseBody);
            String prepayId = responseJson.get("prepay_id").asText();
            
            log.info("微信支付预支付请求成功，prepayId: {}", prepayId);
            return prepayId;
            
        } catch (Exception e) {
            log.error("微信支付预支付请求失败: {}", e.getMessage());
            throw new RuntimeException("获取微信预支付ID失败: " + e.getMessage());
        }
    }
    
    /**
     * 生成微信支付V3接口签名
     * 签名规则：https://pay.weixin.qq.com/wiki/doc/apiv3/wechatpay/wechatpay4_0.shtml
     * 
     * @param method 请求方法（GET/POST等）
     * @param urlPath 请求URL路径
     * @param timestamp 时间戳
     * @param nonceStr 随机字符串
     * @param requestBody 请求体
     * @return 签名值
     * @throws Exception 签名生成异常
     */
    private String generateV3Signature(String method, String urlPath, String timestamp, String nonceStr, String requestBody) throws Exception {
        // 1. 构造签名字符串
        String signStr = method + "\n" + urlPath + "\n" + timestamp + "\n" + nonceStr + "\n" + requestBody + "\n";
        
        // 2. 使用商户私钥进行SHA256WithRSA签名
        String privateKeyPath = DEVConfig.getCertPath();
        PrivateKey privateKey = readPrivateKeyFromFile(privateKeyPath);
        
        // 使用Java标准Signature类进行签名
        java.security.Signature signature = java.security.Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(signStr.getBytes(StandardCharsets.UTF_8));
        byte[] signatureBytes = signature.sign();
        
        // 3. 对签名结果进行Base64编码
        return java.util.Base64.getEncoder().encodeToString(signatureBytes);
    }
    
    /**
     * 从文件中读取私钥
     * 
     * @param privateKeyPath 私钥文件路径，可以是classpath:前缀的路径
     * @return PrivateKey 私钥对象
     * @throws Exception 读取或解析异常
     */
    private PrivateKey readPrivateKeyFromFile(String privateKeyPath) throws Exception {
        String privateKeyContent;
        
        // 如果路径以classpath:开头，则从classpath中加载
        if (privateKeyPath.startsWith("classpath:")) {
            String resourcePath = privateKeyPath.replace("classpath:", "");
            try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
                if (inputStream == null) {
                    throw new RuntimeException("无法从classpath加载私钥文件: " + resourcePath);
                }
                privateKeyContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        } else {
            // 否则从文件系统加载
            privateKeyContent = new String(Files.readAllBytes(Paths.get(privateKeyPath)), StandardCharsets.UTF_8);
        }
        
        // 清理私钥内容
        privateKeyContent = privateKeyContent
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        
        // 解码Base64格式的私钥内容
        byte[] encodedKey = java.util.Base64.getDecoder().decode(privateKeyContent);
        
        // 生成PKCS8格式的私钥规范
        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(encodedKey);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        
        return keyFactory.generatePrivate(keySpec);
    }
    
    /**
     * 生成小程序调起支付签名并返回所有支付参数
     * 签名规则：https://pay.weixin.qq.com/doc/v3/merchant/4012365341
     * 
     * @param prepayId 预支付交易会话标识
     * @return Map<String, String> 包含所有支付参数的map
     * @throws Exception 签名生成异常
     */
    public Map<String, String> generatePayRespone(String prepayId) throws Exception {
        try {
            // 1. 生成时间戳（秒级）
            String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
            
            // 2. 生成随机字符串
            String nonceStr = UUID.randomUUID().toString().replaceAll("-", "");
            
            // 3. 构造签名串（按照微信支付文档要求的格式）
            String signStr = appId + "\n" + timestamp + "\n" + nonceStr + "\n" + "prepay_id=" + prepayId + "\n";
            
            // 4. 从配置中获取私钥文件路径
            String privateKeyPath = DEVConfig.getCertPath();
            
            // 5. 读取私钥
            PrivateKey privateKey = readPrivateKeyFromFile(privateKeyPath);
            
            // 6. 使用私钥进行SHA256WithRSA签名
            java.security.Signature signature = java.security.Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKey);
            signature.update(signStr.getBytes(StandardCharsets.UTF_8));
            byte[] signatureBytes = signature.sign();
            
            // 7. 对签名结果进行Base64编码
            String paySign = java.util.Base64.getEncoder().encodeToString(signatureBytes);
            
            // 8. 构造返回的支付参数map
            Map<String, String> payParams = new HashMap<>();
            payParams.put("timeStamp", timestamp);
            payParams.put("nonceStr", nonceStr);
            payParams.put("package", "prepay_id=" + prepayId);
            payParams.put("signType", "RSA");
            payParams.put("paySign", paySign);
            
            log.info("成功生成小程序调起支付签名和参数: payParams={}", payParams);
            return payParams;
            
        } catch (Exception e) {
            log.error("生成小程序调起支付签名失败: {}", e.getMessage());
            throw e;
        }
    }
    
    /**
     * 微信支付回调验签
     * 验证微信支付回调请求的签名是否有效
     * @param headers HTTP请求头
     * @param body 请求体内容
     * @return boolean 验签是否成功
     * @throws Exception 验签过程中的异常
     */
    public boolean verifyCallbackSignature(Map<String, String> headers, String body) throws Exception {
        // 1. 获取签名相关信息（不区分大小写）
        String signature = null;
        String timestamp = null;
        String nonce = null;
        String serial = null;
        
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            String key = entry.getKey().toLowerCase();
            String value = entry.getValue();
            
            switch (key) {
                case "wechatpay-signature":
                    signature = value;
                    break;
                case "wechatpay-timestamp":
                    timestamp = value;
                    break;
                case "wechatpay-nonce":
                    nonce = value;
                    break;
                case "wechatpay-serial":
                    serial = value;
                    break;
            }
        }
        
        // 验证必要的头信息是否存在
        if (signature == null || timestamp == null || nonce == null || serial == null) {
            log.error("微信支付回调缺少必要的签名头信息");
            log.debug("请求头信息: {}", headers);
            return false;
        }
        
        // 2. 构建签名字符串
        String signStr = timestamp + "\n" + nonce + "\n" + body + "\n";
        
        // 3. 获取微信支付平台证书公钥
        PublicKey platformPublicKey = getPlatformPublicKey(serial);
        if (platformPublicKey == null) {
            log.error("微信支付回调验签失败：无法获取平台证书，serial={}", serial);
            return false;
        }
        
        // 4. 验证签名
        java.security.Signature verifySignature = java.security.Signature.getInstance("SHA256withRSA");
        verifySignature.initVerify(platformPublicKey);
        verifySignature.update(signStr.getBytes(StandardCharsets.UTF_8));
        boolean isValid = verifySignature.verify(java.util.Base64.getDecoder().decode(signature));
        
        log.info("微信支付回调验签结果: serial={}, isValid={}, signature={}", serial, isValid, signature);
        return isValid;
    }
    
    /**
     * 获取微信支付平台证书公钥
     * 从pub_key.pem文件中读取微信支付平台公钥
     * 
     * @param serial 证书序列号
     * @return PublicKey 平台证书公钥
     * @throws Exception 获取证书过程中的异常
     */
    private PublicKey getPlatformPublicKey(String serial) throws Exception {
        try {
            // 验证证书序列号是否匹配配置的公钥ID
            if (!serial.equals(wxPayPlatformPublicKeyId)) {
                log.warn("微信支付平台证书序列号不匹配：配置的公钥ID={}, 回调中的序列号={}", wxPayPlatformPublicKeyId, serial);
            }
            
            // 从文件路径中读取公钥文件内容
            String publicKeyPath = wxPayPublicKeyPath;
            String publicKeyContent;
            
            // 如果路径以classpath:开头，则从classpath中加载
            if (publicKeyPath.startsWith("classpath:")) {
                String resourcePath = publicKeyPath.replace("classpath:", "");
                try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
                    if (inputStream == null) {
                        throw new RuntimeException("无法从classpath加载公钥文件: " + resourcePath);
                    }
                    publicKeyContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
                }
            } else {
                // 否则从文件系统加载
                publicKeyContent = new String(Files.readAllBytes(Paths.get(publicKeyPath)), StandardCharsets.UTF_8);
            }
            
            // 清理公钥内容
            publicKeyContent = publicKeyContent
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s", "");
            
            // 解码Base64格式的公钥内容
            byte[] encodedKey = java.util.Base64.getDecoder().decode(publicKeyContent);
            
            // 生成X509格式的公钥规范
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(encodedKey);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            
            // 生成公钥对象
            PublicKey publicKey = keyFactory.generatePublic(keySpec);
            
            log.info("成功获取微信支付平台证书公钥: serial={}", serial);
            return publicKey;
            
        } catch (Exception e) {
            log.error("获取微信支付平台证书公钥失败: {}", e.getMessage());
            throw e;
        }
    }
    
    /**
     * 解密微信支付回调结果中的resource.ciphertext
     * 使用APIv3密钥对加密数据进行解密
     * 解密算法：AEAD_AES_256_GCM
     * 参考文档：https://pay.weixin.qq.com/doc/v3/merchant/4012071382
     * 
     * @param associatedData 关联数据
     * @param nonce 随机字符串
     * @param ciphertext 密文
     * @return Map<String, Object> 解密后的明文数据
     * @throws Exception 解密过程中的异常
     */
    public Map<String, Object> decryptCallbackResource(String associatedData, String nonce, String ciphertext) throws Exception {
        try {
            // 获取APIv3密钥
            String apiV3Key = DEVConfig.getPayApiV3();
            
            // 验证APIv3密钥长度
            if (apiV3Key == null || apiV3Key.length() != 32) {
                throw new IllegalArgumentException("微信支付APIv3密钥长度必须为32个字符");
            }
            
            // 初始化AES-GCM解密器
            javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            javax.crypto.spec.SecretKeySpec secretKeySpec = new javax.crypto.spec.SecretKeySpec(
                    apiV3Key.getBytes(StandardCharsets.UTF_8), "AES");
            javax.crypto.spec.GCMParameterSpec gcmParameterSpec = new javax.crypto.spec.GCMParameterSpec(
                    128, nonce.getBytes(StandardCharsets.UTF_8));
            
            // 初始化解密模式
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE, secretKeySpec, gcmParameterSpec);
            
            // 添加关联数据
            if (associatedData != null && !associatedData.isEmpty()) {
                cipher.updateAAD(associatedData.getBytes(StandardCharsets.UTF_8));
            }
            
            // 解密密文
            byte[] plaintextBytes = cipher.doFinal(java.util.Base64.getDecoder().decode(ciphertext));
            
            // 将解密后的明文转换为字符串
            String plaintext = new String(plaintextBytes, StandardCharsets.UTF_8);
            
            // 解析JSON字符串为Map
            ObjectMapper objectMapper = new ObjectMapper();
            Map<String, Object> resultMap = objectMapper.readValue(plaintext, Map.class);
            
            log.info("微信支付回调数据解密成功: original_type={}", resultMap.getOrDefault("trade_state", "未知"));
            log.debug("resultMap:"+resultMap);
            return resultMap;
            
        } catch (javax.crypto.AEADBadTagException e) {
            log.error("微信支付回调数据解密失败：认证标签不匹配（可能是密钥错误或数据被篡改）", e);
            throw new RuntimeException("解密失败：认证标签不匹配", e);
        } catch (Exception e) {
            log.error("微信支付回调数据解密失败: {}", e.getMessage());
            throw new RuntimeException("解密微信支付回调数据失败", e);
        }
    }
}