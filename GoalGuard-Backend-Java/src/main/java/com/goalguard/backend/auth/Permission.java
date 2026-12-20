package com.goalguard.backend.auth;

import com.goalguard.backend.config.ApiRoutes;
import org.springframework.web.bind.annotation.RequestMethod;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

enum Permission {
    AUTH_NOTIFY(RequestMethod.POST, ApiRoutes.AUTH_NOTIFY, RoleGroup.ADMIN),
    EMPLOYEE_ADD(RequestMethod.POST, ApiRoutes.EMPLOYEE_ADD, RoleGroup.STAFF),
    EMPLOYEE_UPDATE(RequestMethod.PUT, ApiRoutes.EMPLOYEE_UPDATE, RoleGroup.STAFF, Scope.EMPLOYEE),
    EMPLOYEE_DELETE(RequestMethod.DELETE, ApiRoutes.EMPLOYEE_DELETE, RoleGroup.STAFF, Scope.EMPLOYEE),
    EMPLOYEE_ALL(RequestMethod.GET, ApiRoutes.EMPLOYEE_ALL, RoleGroup.ADMIN),
    EMPLOYEE_BY_ID(RequestMethod.GET, ApiRoutes.EMPLOYEE_BY_ID, RoleGroup.STAFF, Scope.EMPLOYEE),
    EMPLOYEE_BY_USER(RequestMethod.GET, ApiRoutes.EMPLOYEE_BY_USER, RoleGroup.STAFF, Scope.ADMIN_OR_SELF),
    STATISTICS_DASHBOARD(RequestMethod.GET, ApiRoutes.STATISTICS_DASHBOARD, RoleGroup.ADMIN),
    STATISTICS_COURT_AND_SERVICE_COUNTS(RequestMethod.GET, ApiRoutes.STATISTICS_COURT_AND_SERVICE_COUNTS, RoleGroup.ADMIN),
    STATISTICS_CUSTOMER_AND_BOOKING_COUNTS(RequestMethod.GET, ApiRoutes.STATISTICS_CUSTOMER_AND_BOOKING_COUNTS, RoleGroup.ADMIN),
    STATISTICS_REVENUE(RequestMethod.GET, ApiRoutes.STATISTICS_REVENUE, RoleGroup.ADMIN),
    STATISTICS_FOR_USER(RequestMethod.GET, ApiRoutes.STATISTICS_FOR_USER, RoleGroup.STAFF, Scope.ADMIN_OR_SELF),
    NOTIFICATION_CREATE(RequestMethod.POST, ApiRoutes.NOTIFICATION_CREATE, RoleGroup.ADMIN),
    NOTIFICATION_CREATE_BY_EMAIL(RequestMethod.POST, ApiRoutes.NOTIFICATION_CREATE_BY_EMAIL, RoleGroup.ADMIN),
    USER_LIST_USERS(RequestMethod.POST, ApiRoutes.USER_LIST_USERS, RoleGroup.ADMIN),
    USER_SEARCH_BY_EMAIL(RequestMethod.GET, ApiRoutes.USER_SEARCH_BY_EMAIL, RoleGroup.ADMIN),
    USER_PROFILE(RequestMethod.GET, ApiRoutes.USER_PROFILE, RoleGroup.SIGNED_IN),
    USER_PROFILE_BY_ID(RequestMethod.GET, ApiRoutes.USER_PROFILE_BY_ID, RoleGroup.SIGNED_IN, Scope.ADMIN_OR_SELF),
    USER_CREATE(RequestMethod.POST, ApiRoutes.USER_CREATE, RoleGroup.ADMIN),
    USER_UPDATE(RequestMethod.PUT, ApiRoutes.USER_UPDATE, RoleGroup.ADMIN),
    USER_UPDATE_PROFILE(RequestMethod.PUT, ApiRoutes.USER_UPDATE_PROFILE, RoleGroup.SIGNED_IN, Scope.ADMIN_OR_SELF),
    USER_CHANGE_PASSWORD(RequestMethod.PUT, ApiRoutes.USER_CHANGE_PASSWORD, RoleGroup.SIGNED_IN, Scope.SELF),
    USER_DELETE(RequestMethod.DELETE, ApiRoutes.USER_DELETE, RoleGroup.ADMIN),
    BOOKING_COURT_CANCELLATIONS(RequestMethod.GET, ApiRoutes.BOOKING_COURT_CANCELLATIONS, RoleGroup.SIGNED_IN),
    COURT_DELETE(RequestMethod.DELETE, ApiRoutes.COURT_DELETE, RoleGroup.STAFF);

    private static final Map<Route, Permission> BY_ROUTE = Arrays.stream(values())
        .collect(Collectors.toUnmodifiableMap(
            permission -> new Route(permission.method.name(), permission.path), Function.identity()));

    private final RequestMethod method;
    private final String path;
    private final RoleGroup roles;
    private final Scope scope;

    Permission(RequestMethod method, String path, RoleGroup roles) {
        this(method, path, roles, Scope.ROUTE);
    }

    Permission(RequestMethod method, String path, RoleGroup roles, Scope scope) {
        this.method = method;
        this.path = path;
        this.roles = roles;
        this.scope = scope;
    }

    static Permission find(String method, String path) {
        String resolvedMethod = "HEAD".equals(method) ? "GET" : method;
        return BY_ROUTE.get(new Route(resolvedMethod, path));
    }

    boolean grants(AccountRole role) {
        return roles.allowed.contains(role);
    }

    Scope scope() {
        return scope;
    }

    enum Scope {
        ROUTE,
        SELF,
        ADMIN_OR_SELF,
        EMPLOYEE
    }

    private enum RoleGroup {
        ADMIN(Set.of(AccountRole.ADMIN)),
        STAFF(Set.of(AccountRole.ADMIN, AccountRole.SELLER)),
        SIGNED_IN(Set.of(AccountRole.values()));

        private final Set<AccountRole> allowed;

        RoleGroup(Set<AccountRole> allowed) {
            this.allowed = allowed;
        }
    }

    private record Route(String method, String path) {}
}
