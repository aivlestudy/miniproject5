package com.team14.re_view.config;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Instant;
import java.util.List;
import java.util.TimeZone;

// Spring Security의 cors()가 이 빈을 써서, 토큰 없는 사전 요청(OPTIONS)도 인증 전에 통과시킨다
@Configuration
public class WebConfig {
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    // 1장 timestamp: 프론트 toISOString()과 같은 밀리초 3자리 UTC (예: 2026-12-04T06:17:00.000Z)
    @Bean
    public JsonMapperBuilderCustomizer instantAsIsoMillis() {
        return builder -> builder.withConfigOverride(Instant.class, o -> o.setFormat(
                JsonFormat.Value.forPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withTimeZone(TimeZone.getTimeZone("UTC"))));
    }
}
