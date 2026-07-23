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
            
            // 添加HTTP连接器
            tomcat.addAdditionalTomcatConnectors(createHttpConnector());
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
        
        // 设置HTTP连接超时时间为2分钟
        connector.setProperty("connectionTimeout", "120000");
        return connector;
    }
}