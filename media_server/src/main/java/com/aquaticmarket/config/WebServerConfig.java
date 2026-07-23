package com.aquaticmarket.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.ConfigurableWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.stereotype.Component;

/**
 * Web服务器配置类
 * 同时支持HTTP和HTTPS访问
 */
@Component
public class WebServerConfig implements WebServerFactoryCustomizer<ConfigurableWebServerFactory> {

    // HTTP端口配置
    @Value("${server.http.port:8080}")
    private int httpPort;

    @Override
    public void customize(ConfigurableWebServerFactory factory) {
        if (factory instanceof TomcatServletWebServerFactory) {
            TomcatServletWebServerFactory tomcat = (TomcatServletWebServerFactory) factory;
            
            // 只有当HTTP端口有效（大于0）时才添加HTTP连接器
            if (httpPort > 0) {
                tomcat.addAdditionalTomcatConnectors(createHttpConnector());
                System.out.println("HTTP connector added on port: " + httpPort);
            } else {
                System.out.println("HTTP connector disabled (invalid port: " + httpPort + ")");
            }
        }
    }

    /**
     * 创建HTTP连接器
     * @return HTTP连接器
     */
    private org.apache.catalina.connector.Connector createHttpConnector() {
        org.apache.catalina.connector.Connector connector = new org.apache.catalina.connector.Connector("org.apache.coyote.http11.Http11NioProtocol");
        connector.setScheme("http");
        connector.setPort(httpPort);
        connector.setSecure(false);
        
        // 可选：将HTTP请求重定向到HTTPS（根据需求决定是否启用）
        // connector.setRedirectPort(8443);
        
        return connector;
    }
}