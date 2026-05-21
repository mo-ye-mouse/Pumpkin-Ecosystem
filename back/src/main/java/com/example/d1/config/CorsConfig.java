package com.example.d1.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.http.HttpHeaders;

@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:5173") // 允许来自前端的请求地址，替换为实际前端地址
                .allowedMethods("GET", "POST", "PUT", "DELETE") // 允许的请求方法
                .allowCredentials(true); // 允许携带凭证（如 cookies 等）
    }

    @Bean
    public CorsFilter corsFilter() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();

        // 允许跨域的源（根据实际前端地址调整，如 http://localhost:8080）
        config.addAllowedOriginPattern("*");
        // 允许跨域的请求方法（GET、POST等）
        config.addAllowedMethod("*");
        // 允许跨域的请求头
        config.addAllowedHeader("*");
        // 允许前端读取的响应头（关键：添加 Content-Disposition）
        config.addExposedHeader(HttpHeaders.CONTENT_DISPOSITION);
        // 允许携带Cookie
        config.setAllowCredentials(true);
        // 预检请求的缓存时间（减少预检请求次数）
        config.setMaxAge(3600L);

        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}