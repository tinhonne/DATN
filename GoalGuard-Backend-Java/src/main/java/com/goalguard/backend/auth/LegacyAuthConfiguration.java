package com.goalguard.backend.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
class LegacyAuthConfiguration implements WebMvcConfigurer {
    private final LegacyToken tokens;

    LegacyAuthConfiguration(LegacyToken tokens) {
        this.tokens = tokens;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                throws IOException {
                if ("OPTIONS".equals(request.getMethod())) {
                    return true;
                }
                String header = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (header == null || header.isBlank()) {
                    reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Access Denied");
                    return false;
                }
                try {
                    request.setAttribute(LegacyToken.ATTRIBUTE, tokens.parse(header));
                    return true;
                } catch (IllegalArgumentException exception) {
                    reject(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid Token");
                    return false;
                }
            }
        }).addPathPatterns("/api/user", "/api/user/**", "/api/employee", "/api/employee/**",
            "/api/courts/delete/*", "/api/booking/my-court-cancellations");
    }

    private static void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(message);
    }
}
