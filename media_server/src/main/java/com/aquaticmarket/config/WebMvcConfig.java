package com.aquaticmarket.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;
import java.io.IOException;

/**
 * Web MVC配置类
 * 配置静态资源访问路径映射
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    
    @Value("${upload.dir:uploads}")
    private String uploadDir;
    
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 使用用户主目录作为基础路径，确保资源路径正确
        String userHomeDir = System.getProperty("user.home");
        
        // 构建正确的上传路径 - 直接指向用户主目录下的uploads目录
        String uploadPath = userHomeDir + "/" + uploadDir.replace("mediaServer/", "");
        
        // 标准化路径，确保在Windows系统上正确工作
        uploadPath = uploadPath.replace("\\", "/");
        
        // 打印日志以验证路径构建是否正确
        System.out.println("静态资源映射配置：");
        System.out.println("- uploadDir: " + uploadDir);
        System.out.println("- userHomeDir: " + userHomeDir);
        System.out.println("- 完整上传路径: " + uploadPath);
        
        // 配置静态资源访问路径映射
        // 将/uploads/**路径映射到服务器上的mediaServer/uploads目录
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath + "/")
                .setCachePeriod(3600); // 设置缓存时间，单位秒
        
        // 添加/images/**直接映射到mediaServer/uploads/images目录
        // 这样前端可以通过https://192.168.0.108:8443/images/文件名直接访问图片
        registry.addResourceHandler("/images/**")
                .addResourceLocations("file:" + uploadPath + "/images/")
                .setCachePeriod(3600)
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        // 移除URL中的"images/"前缀，确保正确映射到文件系统
                        return super.getResource(resourcePath, location);
                    }
                });
        
        // 为thumbnails目录添加专门的映射，确保可以访问
        registry.addResourceHandler("/thumbnails/**")
                .addResourceLocations("file:" + uploadPath + "/thumbnails/")
                .setCachePeriod(3600);
        
        // 为videos目录添加专门的映射，确保可以访问
        registry.addResourceHandler("/videos/**")
                .addResourceLocations("file:" + uploadPath + "/videos/")
                .setCachePeriod(3600);
    }
}