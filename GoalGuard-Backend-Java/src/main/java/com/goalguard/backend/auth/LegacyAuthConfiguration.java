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
                return authorize(request, response);
            }
        });
    }

    private boolean authorize(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        Permission permission = Permission.find(request.getMethod(), pattern == null ? null : pattern.toString());
        if (permission == null) {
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

        var actor = users.findById(claims.userId())
            .filter(user -> !"noactive".equalsIgnoreCase(user.getStatus()))
            .flatMap(user -> AccountRole.fromCode(user.getRole()))
            .map(role -> new AccountPrincipal(claims.userId(), role));
        if (actor.isEmpty() || !permission.grants(actor.get().role()) || !canAccess(permission, actor.get(), request)) {
            return reject(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden");
        }

        request.setAttribute(LegacyToken.ATTRIBUTE, claims);
        request.setAttribute(AccountPrincipal.ATTRIBUTE, actor.get());
        return true;
    }

    private boolean canAccess(Permission permission, AccountPrincipal actor, HttpServletRequest request) {
        return switch (permission.scope()) {
            case ROUTE -> true;
            case SELF -> hasSameId(request, "id", actor.userId());
            case ADMIN_OR_SELF -> actor.isAdmin()
                || hasSameId(request, "id", actor.userId()) || hasSameId(request, "userId", actor.userId());
            case EMPLOYEE -> actor.isAdmin() || belongsToActor(request, actor.userId());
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
