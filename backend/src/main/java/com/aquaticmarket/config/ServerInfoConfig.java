package com.aquaticmarket.config;

import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * 服务器信息配置类，用于在应用启动时打印服务器的IP地址和端口信息
 */
@Slf4j
@Component
public class ServerInfoConfig implements ApplicationListener<WebServerInitializedEvent> {

    @Override
    public void onApplicationEvent(WebServerInitializedEvent event) {
        try {
            // 获取本地IP地址
            String ipAddress = InetAddress.getLocalHost().getHostAddress();
            // 获取服务器端口
            int port = event.getWebServer().getPort();
            // 获取服务器类型（HTTP或HTTPS）
            String protocol = "http";
            // 如果是HTTPS端口，使用https协议
            if (port == 443 || port == 8443) {
                protocol = "https";
            }
            
            // 打印服务器信息
            log.info("============================================================");
            log.info("                    Server Started Successfully              ");
            log.info("------------------------------------------------------------");
            log.info("  Local Access URL:    {}://localhost:{}", protocol, port);
            log.info("  Network Access URL:  {}://{}:{}", protocol, ipAddress, port);
            log.info("  Server Port:         {}", port);
            log.info("============================================================");
            
        } catch (UnknownHostException e) {
            log.error("Failed to get server IP address: {}", e.getMessage());
        }
    }
}