package com.aquaticmarket.config.filter;

import com.aquaticmarket.util.JwtTokenUtil;
import com.aquaticmarket.service.RedisService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.ArrayList;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;

@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    private final RedisService redisService;
    // 构造函数注入RedisService
    public JwtAuthenticationFilter(RedisService redisService) {
        this.redisService = redisService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        try {
            // 获取请求URI
            String requestUri = request.getRequestURI();
            // 特别记录/product/create接口的处理过程
            if ("/product/create".equals(requestUri)) {
                log.debug("处理/product/create接口请求");
            }
            // 访问频率控制（在JWT检查前执行）
            String hardwareId = request.getHeader("X-Hardware-Id");
            if (hardwareId == null || hardwareId.isEmpty()) {
                hardwareId = request.getHeader("X-Device-Id");
            }
            if (hardwareId == null || hardwareId.isEmpty()) {
                hardwareId = request.getRemoteAddr(); // 兜底使用IP
            }
            boolean limited = redisService.isAccessLimited(hardwareId);
            if (limited) {
                log.debug("HardwareId {} exceeded rate limit", hardwareId);
                response.setStatus(HttpStatus.FORBIDDEN.value());
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":403,\"message\":\"Rate limit exceeded\"}");
                return;
            }
            
            // 获取Authorization头
            String authorizationHeader = request.getHeader("Authorization");
            if ("/product/create".equals(requestUri)) {
                log.debug("Authorization头: {}", authorizationHeader);
            }
            String token = null;
            String roleIdStr = null;
            String roleType = null;

            // 检查Authorization头是否存在且以Bearer开头
            if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
                // 提取token
                token = authorizationHeader.substring(7);
                
                try {
                    // 提取角色ID和角色类型
                    roleIdStr = JwtTokenUtil.extractRoleId(token);
                    roleType = JwtTokenUtil.extractRoleType(token);
                    
                    // 验证token是否过期
                    boolean isExpired = JwtTokenUtil.isTokenExpired(token);
                    
                    // 对于access token，验证签名和是否过期
                    if (roleIdStr != null && JwtTokenUtil.isType(token, "access") && !isExpired) {
                        // 提取令牌对ID
                        String tokenPairId = JwtTokenUtil.extractTokenPairId(token);
                        log.debug("验证AccessToken: roleId={}, tokenPairId={}", roleIdStr, tokenPairId);
                        
                        String refreshToken = request.getHeader("X-Refresh-Token");
                        boolean tokenValid = redisService.validateAccessToken(token);
                        log.debug("tokenValid1:"+tokenValid);
                        
                        // 可选：在请求头中提供了refresh token时，可以进行令牌对验证
                        if (refreshToken != null && !refreshToken.isEmpty()) {
                            try {
                                // 验证access token与refresh token是否匹配
                                boolean tokenPairValid = JwtTokenUtil.validateAccessTokenWithRefreshToken(token, refreshToken);
                                // 同时验证refresh token是否在Redis中有效
                                boolean refreshTokenValid = redisService.validateRefreshToken(refreshToken);
                                tokenValid = tokenPairValid && refreshTokenValid;
                                log.debug("令牌对验证结果: {}", tokenValid);
                            } catch (Exception e) {
                                log.warn("令牌对验证失败: {}", e.getMessage());
                                tokenValid = false;
                            }
                        }
                        
                        if (tokenValid) {
                            // 创建认证对象
                            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                    roleIdStr, null, new ArrayList<>());

                            // 设置认证信息到Security上下文
                            SecurityContextHolder.getContext().setAuthentication(authentication);

                            // 将角色信息设置到请求属性中，便于后续使用
                            request.setAttribute("roleId", roleIdStr);
                            request.setAttribute("roleType", roleType);
                            request.setAttribute("tokenPairId", tokenPairId);
                            
                            // 添加调试日志
                            if ("/product/create".equals(request.getRequestURI())) {
                                log.debug("/product/create接口认证成功，设置roleId={}", roleIdStr);
                            }
                        } else {
                            // 添加调试日志
                            if ("/product/create".equals(request.getRequestURI())) {
                                log.debug("/product/create接口token验证失败: tokenValid={}", tokenValid);
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("JWT token验证失败: {}", e.getMessage());
                    // 验证失败不抛出异常，继续过滤链
                }
            }
        } catch (Exception e) {
            log.error("处理JWT认证时发生错误", e);
        }

        // 继续执行过滤链
        filterChain.doFilter(request, response);
    }
}