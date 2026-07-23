package com.aquaticmarket.config.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * 调试过滤器，用于跟踪请求的认证状态和过滤器链执行情况
 * 主要用于诊断静态资源访问的认证问题
 */
@Slf4j
@Component
public class DebugFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String requestURI = request.getRequestURI();
        
        // 只记录媒体文件相关的请求
        if (requestURI.startsWith("/images/") || 
            requestURI.startsWith("/uploads/images/") ||
            requestURI.startsWith("/uploads/image/") ||
            requestURI.startsWith("/uploads/thumbnails/") || 
            requestURI.startsWith("/uploads/videos/")) {
            
            // 记录请求开始信息
            log.debug("[DEBUG FILTER] 请求开始: {}", requestURI);
            log.debug("[DEBUG FILTER] 请求方法: {}", request.getMethod());
            log.debug("[DEBUG FILTER] 认证状态: {}", SecurityContextHolder.getContext().getAuthentication() != null ? 
                      SecurityContextHolder.getContext().getAuthentication().isAuthenticated() : "未认证");
            
            // 记录请求头信息
            String authorizationHeader = request.getHeader("Authorization");
            log.debug("[DEBUG FILTER] Authorization头: {}", authorizationHeader != null ? "存在" : "不存在");
            
            try {
                // 继续执行过滤链
                filterChain.doFilter(request, response);
                
                // 记录请求结束信息
                log.debug("[DEBUG FILTER] 请求结束: {}, 响应状态码: {}", requestURI, response.getStatus());
                
            } catch (Exception e) {
                log.error("[DEBUG FILTER] 请求处理异常: {}", e.getMessage());
                throw e;
            }
        } else {
            // 非媒体文件请求直接放行
            filterChain.doFilter(request, response);
        }
    }
}