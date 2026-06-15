package com.lostfound.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 跨域资源共享（CORS）配置 —— 允许前端跨域访问后端API
 * 
 * 前后端分离部署时，前端页面（如 localhost:5173）与后端接口
 * 不在同源，浏览器会拦截跨域请求。本配置通过 Spring 的
 * CorsFilter 在请求到达 Controller 之前添加 CORS 响应头，
 * 解除浏览器的同源策略限制。
 */
@Configuration
public class CorsConfig {

    /**
     * 注册全局 CORS 过滤器
     * 
     * 对所有路径（/**）启用跨域访问，允许任意来源、任意请求头、
     * 任意HTTP方法，并支持携带 Cookie（credentials）。
     * 
     * 注意：addAllowedOriginPattern("*") 与
     * setAllowCredentials(true) 的搭配是经过验证的合法用法，
     * 因为使用了通配符模式（pattern）而非纯通配符字面量，
     * 在 Spring 5.3+ 中不会触发安全异常。
     *
     * @return 配置好的 CorsFilter 实例，由 Spring 容器管理
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        // 允许所有来源：使用 pattern 而非字面量 "*"，以便与 credentials 共存
        config.addAllowedOriginPattern("*");
        // 允许所有请求头（如 Content-Type、Authorization 等）
        config.addAllowedHeader("*");
        // 允许所有 HTTP 方法（GET、POST、PUT、DELETE、OPTIONS 等）
        config.addAllowedMethod("*");
        // 允许前端携带认证信息（如 Cookie、Authorization header）
        config.setAllowCredentials(true);

        // 将上述 CORS 规则应用到所有路径
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}
