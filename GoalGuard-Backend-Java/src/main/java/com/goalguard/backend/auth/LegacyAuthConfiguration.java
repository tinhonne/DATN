package com.goalguard.backend.auth;

import com.goalguard.backend.repository.auth.EmployeeRepository;
import com.goalguard.backend.repository.auth.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.util.Map;

@Configuration
class LegacyAuthConfiguration implements WebMvcConfigurer {
    private final LegacyToken tokens;
    private final UserRepository users;
    private final EmployeeRepository employees;

    LegacyAuthConfiguration(LegacyToken tokens, UserRepository users, EmployeeRepository employees) {
        this.tokens = tokens;
        this.users = users;
        this.employees = employees;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                throws IOException {
                if (!(handler instanceof org.springframework.web.method.HandlerMethod)
                    || "OPTIONS".equals(request.getMethod())) {
                    return true;
                }
                return authorize(request, response);
            }
        });
    }

    private boolean authorize(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (pattern == null || !pattern.toString().startsWith("/api/")) {
            return true;
        }
        var resolved = AppPermission.resolve(request.getMethod(), pattern.toString());
        if (resolved.isEmpty()) {
            return reject(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden");
        }
        AppPermission permission = resolved.get();
        if (permission == AppPermission.PUBLIC) {
            return true;
        }

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || header.isBlank()) {
            return reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Access Denied");
        }
        LegacyToken.Claims claims;
        try {
            claims = tokens.parse(header);
        } catch (IllegalArgumentException exception) {
            return reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid Token");
        }

        var actor = users.findEnabledAccountRole(claims.userId())
            .flatMap(AppRole::fromCode)
            .map(role -> new AccountPrincipal(claims.userId(), role));
        if (actor.isEmpty() || !actor.get().role().hasPermission(permission) || !canAccess(permission, actor.get(), request)) {
            return reject(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden");
        }

        request.setAttribute(LegacyToken.ATTRIBUTE, claims);
        request.setAttribute(AccountPrincipal.ATTRIBUTE, actor.get());
        return true;
    }

    private boolean canAccess(AppPermission permission, AccountPrincipal actor, HttpServletRequest request) {
        return switch (permission) {
            case SELF_PASSWORD_UPDATE -> hasSameId(request, "id", actor.userId());
            case PROFILE_VIEW, PROFILE_UPDATE, EMPLOYEE_LIST_BY_OWNER, STATISTICS_BY_USER,
                 BOOKING_HISTORY, BOOKING_OWNER_VIEW, ORDER_HISTORY, ORDER_BY_OWNER, TOURNAMENT_BY_USER ->
                actor.isAdmin() || hasSameId(request, "id", actor.userId())
                    || hasSameId(request, "userId", actor.userId())
                    || hasSameId(request, "user_id", actor.userId());
            case EMPLOYEE_MANAGE -> actor.isAdmin() || belongsToActor(request, actor.userId());
            default -> true;
        };
    }

    private boolean hasSameId(HttpServletRequest request, String name, long userId) {
        Long requestedId = pathId(request, name);
        return requestedId != null && requestedId == userId;
    }

    private boolean belongsToActor(HttpServletRequest request, long userId) {
        Long id = pathId(request, "id");
        return id != null && employees.findById(id).map(employee -> employee.getUserId())
            .filter(ownerId -> ownerId == userId).isPresent();
    }

    private Long pathId(HttpServletRequest request, String name) {
        Object attribute = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (!(attribute instanceof Map<?, ?> variables) || !(variables.get(name) instanceof String value)) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private boolean reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(message);
        return false;
    }
}
