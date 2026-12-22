package com.travelmate.payment_service.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignConfig {

    @Bean
    RequestInterceptor transmettreJeton() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                String jeton = attrs.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (jeton != null) template.header(HttpHeaders.AUTHORIZATION, jeton);
            }
        };
    }
}