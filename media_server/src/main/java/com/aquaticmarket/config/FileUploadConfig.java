package com.aquaticmarket.config;

import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

import jakarta.servlet.MultipartConfigElement;

@Configuration
public class FileUploadConfig {

    @Bean
    public MultipartConfigElement multipartConfigElement() {
        MultipartConfigFactory factory = new MultipartConfigFactory();
        
        // 单个文件最大大小 100MB
        factory.setMaxFileSize(DataSize.ofMegabytes(100));
        
        // 设置总上传数据总大小 100MB
        factory.setMaxRequestSize(DataSize.ofMegabytes(500));
        
        // 设置文件大小阈值，当大于这个阈值时，会写入到临时文件
        factory.setFileSizeThreshold(DataSize.ofKilobytes(64));
        
        return factory.createMultipartConfig();
    }
}