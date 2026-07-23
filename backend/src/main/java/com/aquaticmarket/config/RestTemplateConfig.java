package com.aquaticmarket.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.cert.X509Certificate;

/**
 * RestTemplate配置类
 * 提供可注入的RestTemplate Bean实例，并配置忽略SSL证书验证
 */
@Configuration
public class RestTemplateConfig {

    /**
     * 创建并配置RestTemplate Bean
     * 
     * @return 配置好的RestTemplate实例
     */
    @Bean
    public RestTemplate restTemplate() {
        // 创建并配置请求工厂
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        // 设置连接超时时间（毫秒）
        factory.setConnectTimeout(5000);
        // 设置读取超时时间（毫秒）
        factory.setReadTimeout(10000);
        
        // 创建RestTemplate实例并设置请求工厂
        RestTemplate restTemplate = new RestTemplate(factory);
        
        // 配置忽略SSL证书验证
        configureTrustAllSsl(restTemplate);
        
        // 可以根据需要添加消息转换器、拦截器等
        // restTemplate.getMessageConverters().add(...);
        // restTemplate.setInterceptors(...);
        
        return restTemplate;
    }
    
    /**
     * 配置RestTemplate忽略SSL证书验证
     * 
     * @param restTemplate 要配置的RestTemplate实例
     */
    private void configureTrustAllSsl(RestTemplate restTemplate) {
        try {
            // 创建一个信任所有证书的TrustManager
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return null; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) { }
                    public void checkServerTrusted(X509Certificate[] certs, String authType) { }
                }
            };
            
            // 获取SSL上下文
            SSLContext sslContext = SSLContext.getInstance("SSL");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            
            // 设置HttpsURLConnection默认的SSLSocketFactory
            HttpsURLConnection.setDefaultSSLSocketFactory(sslContext.getSocketFactory());
            
            // 设置HttpsURLConnection默认的HostnameVerifier
            HttpsURLConnection.setDefaultHostnameVerifier((hostname, session) -> true);
            
        } catch (Exception e) {
            throw new RuntimeException("配置SSL忽略证书验证失败", e);
        }
    }
}