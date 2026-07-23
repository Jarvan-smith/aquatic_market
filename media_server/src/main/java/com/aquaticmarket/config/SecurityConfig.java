package com.aquaticmarket.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.aquaticmarket.config.filter.JwtAuthenticationFilter;
import com.aquaticmarket.config.filter.DebugFilter;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final DebugFilter debugFilter;

    // @SuppressWarnings("removal")
    @Bean
    
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        log.debug("use securityFilterChain");
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
            // 首先定义所有允许匿名访问的路径
            .requestMatchers(
                "/auth/Login","/auth/GetPrivate","/images","/images/**","/videos/**","/thumbnails/**"
            ).permitAll()
            // 然后定义所有其他请求需要认证
            .anyRequest().authenticated()
            )
            // 添加调试过滤器（放在最前面）
            .addFilterBefore(debugFilter, UsernamePasswordAuthenticationFilter.class)
            // 添加JWT认证过滤器
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            
            .exceptionHandling(exception -> exception
            .authenticationEntryPoint((request, response, authException) -> {
                // 记录请求URI以便调试
                log.warn("Authentication exception for URI: {} - {}", request.getRequestURI(), authException.getMessage());
                response.setStatus(401);
            })
            .accessDeniedHandler((request, response, accessDeniedException) -> {
                log.warn("Access denied for URI: {} - {}", request.getRequestURI(), accessDeniedException.getMessage());
                response.sendError(403, "No permission");
            })
        );
        
        // 打印安全配置信息
        log.info("Security configuration initialized: ");
        log.info("- Allowing anonymous access to: /auth/Login, /auth/GetPrivate, /images, /images/**, /videos/**, /thumbnails/**");
        
        return http.build();
    }
}