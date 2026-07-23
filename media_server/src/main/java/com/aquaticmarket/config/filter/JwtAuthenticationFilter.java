package com.aquaticmarket.config.filter;

import com.aquaticmarket.util.JwtTokenUtil;
import com.aquaticmarket.service.RedisService;
import com.aquaticmarket.repository.MediaFileRepository;
import com.aquaticmarket.entity.MediaFile;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.micrometer.common.lang.NonNull;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    @Autowired
    private  RedisService redisService;
    @Autowired
    private  JwtTokenUtil jwtTokenUtil;
    @Autowired
    private  MediaFileRepository mediaFileRepository;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain) throws ServletException, IOException {
        try {
            log.debug("request:"+request);
            // 获取请求路径
            String requestPath = request.getRequestURI();
            // 记录请求路径
            log.debug("处理请求: {}", requestPath);
            // 获取Authorization头
            String authorizationHeader = request.getHeader("Authorization");
            String token = null;

            // 检查Authorization头是否存在且以Bearer开头
            if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
                // 提取token
                token = authorizationHeader.substring(7);
                log.debug("[JWT] 收到Bearer Token，开始验证。路径:{}", requestPath);
                
                try {
                    // 根据请求路径确定需要验证的token类型
                    if (isMediaFileRequest(requestPath)) {
                        // 媒体文件请求，根据MediaFile.isPublic属性选择验证方式
                        if (!validateMediaFileToken(token, requestPath, request, response)) {
                            log.debug("[JWT] 媒体文件访问认证失败: {}", requestPath);
                            // 验证失败，不继续执行过滤链
                            return;
                        }
                        log.debug("[JWT] 媒体文件访问认证成功: {}", requestPath);
                    } else if (isPrivateEndpoint(requestPath)) {
                        // 验证private token
                        if (!validatePrivateToken(token, request, response)) {
                            log.debug("[JWT] 私有端点认证失败: {}", requestPath);
                            // 验证失败，不继续执行过滤链
                            return;
                        }
                        log.debug("[JWT] 私有端点认证成功: {}", requestPath);
                    } else if (isPublicEndpoint(requestPath)) {
                        // 验证public token
                        if (!validatePublicToken(token, request, response)) {
                            log.debug("[JWT] 公有端点认证失败: {}", requestPath);
                            // 验证失败，不继续执行过滤链
                            return;
                        }
                        log.debug("[JWT] 公有端点认证成功: {}", requestPath);
                    }
                } catch (Exception e) {
                    log.warn("JWT token验证失败: {}", e.getMessage());
                    sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "token invalid: " + e.getMessage());
                    return;
                }
            } else if (isProtectedEndpoint(requestPath)) {
                // 如果是受保护的端点但没有提供token，返回401错误
                log.debug("[JWT] 受保护端点未提供Token，返回401: {}", requestPath);
                sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "token invalid");
                return;
            }
        } catch (Exception e) {
            log.error("处理JWT认证时发生错误", e);
            sendErrorResponse(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "unknown error");
            return;
        }

        // 继续执行过滤链
        filterChain.doFilter(request, response);
    }
    
    /**
     * 判断是否为需要private token的端点
     */
    private boolean isPrivateEndpoint(String path) {
        return path.contains("/media/uploadImage") || 
               path.contains("/media/uploadVideo") || 
               path.contains("/media/private") || 
               path.contains("/media/delete");
    }
    
    /**
     * 判断是否为需要public token的端点
     */
    private boolean isPublicEndpoint(String path) {
        return path.contains("/media/public");
    }
    
    /**
     * 判断是否为媒体文件请求
     */
    private boolean isMediaFileRequest(String path) {
        return path.startsWith("/images/") || 
               path.startsWith("/videos/") || 
               path.startsWith("/thumbnails/");
    }
    
    /**
     * 判断是否为受保护的端点（需要任何类型的token）
     */
    private boolean isProtectedEndpoint(String path) {
        // 媒体文件路径不再视为受保护端点，由SecurityConfig控制访问权限
        return isPrivateEndpoint(path) || isPublicEndpoint(path);
    }
    
    /**
     * 验证媒体文件访问的token
     * 根据MediaFile.isPublic属性选择验证private token还是public token
     */
    private boolean validateMediaFileToken(String token, String requestPath, HttpServletRequest request, HttpServletResponse response) throws IOException {
        // 从请求路径中提取文件名
        String fileName = extractFileName(requestPath);
        log.debug("验证媒体文件访问: fileName={}", fileName);
        
        // 查询媒体文件信息
        MediaFile mediaFile = findMediaFileByFileName(fileName);
        
        if (mediaFile == null) {
            sendErrorResponse(response, HttpServletResponse.SC_NOT_FOUND, "File not found");
            return false;
        }
        
        // 根据isPublic属性选择验证方式
        if (Boolean.FALSE.equals(mediaFile.getIsPublic())) {
            // 非公开文件，验证private token
            log.debug("文件非公开，验证private token");
            return validatePrivateToken(token, request, response);
        } else {
            // 公开文件，验证public token
            log.debug("文件公开，验证public token");
            return validatePublicToken(token, request, response);
        }
    }
    
    /**
     * 从请求路径中提取文件名
     */
    private String extractFileName(String requestPath) {
        // 获取路径中的最后一部分作为文件名
        int lastSlashIndex = requestPath.lastIndexOf('/');
        if (lastSlashIndex > -1 && lastSlashIndex < requestPath.length() - 1) {
            return requestPath.substring(lastSlashIndex + 1);
        }
        return requestPath;
    }
    
    /**
     * 根据文件名查找媒体文件
     */
    private MediaFile findMediaFileByFileName(String fileName) {
        try {
            // 使用精确查询方法查找媒体文件
            return mediaFileRepository.findByFileName(fileName)
                    .orElse(null);
        } catch (Exception e) {
            log.error("查找媒体文件失败: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * 发送错误响应
     */
    private void sendErrorResponse(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("status", status);
        errorResponse.put("error", getStatusText(status));
        errorResponse.put("message", message);
        
        ObjectMapper mapper = new ObjectMapper();
        mapper.writeValue(response.getWriter(), errorResponse);
    }
    
    /**
     * 获取HTTP状态码对应的文本描述
     */
    private String getStatusText(int status) {
        switch (status) {
            case HttpServletResponse.SC_UNAUTHORIZED:
                return "Unauthorized";
            case HttpServletResponse.SC_FORBIDDEN:
                return "Forbidden";
            case HttpServletResponse.SC_INTERNAL_SERVER_ERROR:
                return "Internal Server Error";
            default:
                return "Error";
        }
    }
    
    /**
     * 验证private token
     * @return 验证是否通过
     */
    private boolean validatePrivateToken(String token, HttpServletRequest request, HttpServletResponse response) throws IOException {
        // 提取AppId
        String appId = jwtTokenUtil.extractAppId(token);
        log.debug("验证PrivateToken: appId={}", appId);
        
        if (appId == null) {
            log.debug("[JWT] PrivateToken 验证失败：无法提取AppId");
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "token invalid");
            return false;
        }
        
        // 使用RedisService验证令牌
        boolean isValid = redisService.validatePrivateToken(token);
        if (isValid) {
            // 验证成功，设置认证信息
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    appId, null, new ArrayList<>());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            // 设置请求属性
            request.setAttribute("appId", appId);
            log.debug("[JWT] PrivateToken 验证成功：appId={}, 已设置认证上下文与请求属性", appId);
            return true;
        } else {
            // 验证失败，返回错误响应
            log.debug("[JWT] PrivateToken 验证失败：Redis校验未通过");
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "token invalid");
            return false;
        }
    }
    
    /**
     * 验证public token
     * @return 验证是否通过
     */
    private boolean validatePublicToken(String token, HttpServletRequest request, HttpServletResponse response) throws IOException {
        // 提取AppId
        String appId = jwtTokenUtil.extractAppId(token);
        log.debug("验证PublicToken: appId={}", appId);
        
        if (appId == null) {
            log.debug("[JWT] PublicToken 验证失败：无法提取AppId");
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "token invalid");
            return false;
        }
        // 使用RedisService验证令牌
        boolean isValid = redisService.validatePublicToken(token);
        if (isValid) {
            // 验证成功，设置认证信息
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    appId, null, new ArrayList<>());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            // 设置请求属性
            request.setAttribute("appId", appId);
            log.debug("[JWT] PublicToken 验证成功：appId={}, 已设置认证上下文与请求属性", appId);
            return true;
        } else {
            // 验证失败，返回错误响应
            log.debug("[JWT] PublicToken 验证失败：Redis校验未通过");
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "token invalid");
            return false;
        }
    }
}