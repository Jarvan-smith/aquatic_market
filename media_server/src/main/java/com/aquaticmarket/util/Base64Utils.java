package com.aquaticmarket.util;

import org.springframework.stereotype.Component;

import java.util.Base64;

@Component
public class Base64Utils {
    
    /**
     * 从base64编码字符串中提取纯数据部分（移除前缀）
     * @param base64String 包含可能前缀的base64字符串
     * @return 纯base64数据
     */
    public static String extractBase64Data(String base64String) {
        if (base64String == null || base64String.isEmpty()) {
            return base64String;
        }
        
        // 移除base64前缀（如果存在）
        if (base64String.contains("base64,")) {
            return base64String.split(",")[1];
        }
        
        return base64String;
    }
    
    /**
     * 解码base64字符串为字节数组
     * @param base64String base64编码字符串
     * @return 解码后的字节数组
     */
    public static byte[] decode(String base64String) {
        String base64Data = extractBase64Data(base64String);
        return Base64.getDecoder().decode(base64Data);
    }
    
    /**
     * 根据base64编码检测文件扩展名
     * @param base64String base64编码字符串
     * @return 文件扩展名（不带点）
     */
    public static String detectFileExtension(String base64String) {
        // 简单的文件类型检测
        if (base64String.startsWith("data:image/png;base64,") || base64String.contains("iVBORw0KGgo")) {
            return "png";
        } else if (base64String.startsWith("data:image/jpeg;base64,") || base64String.contains("/9j/")) {
            return "jpg";
        } else if (base64String.startsWith("data:image/gif;base64,") || base64String.contains("R0lGODlh")) {
            return "gif";
        } else if (base64String.startsWith("data:image/webp;base64,") || base64String.contains("UklGR")) {
            return "webp";
        }
        // 默认返回png
        return "png";
    }
    
    /**
     * 根据文件扩展名获取对应的MIME类型
     * @param fileExtension 文件扩展名
     * @return MIME类型
     */
    public static String getContentType(String fileExtension) {
        switch (fileExtension.toLowerCase()) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "webp":
                return "image/webp";
            default:
                return "image/png";
        }
    }
}