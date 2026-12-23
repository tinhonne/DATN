package com.goalguard.backend.auth;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public enum AppRole {
    ADMIN("isAdmin",
        AppPermission.NOTIFICATION_ADMIN_SEND,
        AppPermission.UPLOAD_IMAGE,
        AppPermission.NOTIFICATION_SEND,
        AppPermission.NOTIFICATION_MANAGE,
        AppPermission.NOTIFICATION_VIEW,
        AppPermission.EMPLOYEE_CREATE,
        AppPermission.EMPLOYEE_MANAGE,
        AppPermission.EMPLOYEE_LIST,
        AppPermission.EMPLOYEE_LIST_BY_OWNER,
        AppPermission.STATISTICS_VIEW,
        AppPermission.STATISTICS_BY_USER,
        AppPermission.USER_VIEW,
        AppPermission.SELF_VIEW,
        AppPermission.PROFILE_VIEW,
        AppPermission.USER_CREATE,
        AppPermission.USER_UPDATE,
        AppPermission.PROFILE_UPDATE,
        AppPermission.SELF_PASSWORD_UPDATE,
        AppPermission.USER_DELETE,
        AppPermission.CANCELLATION_VIEW,
        AppPermission.BOOKING_REPORT,
        AppPermission.BOOKING_HISTORY,
        AppPermission.BOOKING_VIEW,
        AppPermission.BOOKING_UPDATE,
        AppPermission.BOOKING_OWNER_VIEW,
        AppPermission.CATALOG_MANAGE,
        AppPermission.COURT_MANAGE,
        AppPermission.COURT_APPROVE,
        AppPermission.PRODUCT_MANAGE,
        AppPermission.RULE_MANAGE,
        AppPermission.REVIEW_MODERATE,
        AppPermission.CHAT_STATS,
        AppPermission.NEWS_MANAGE,
        AppPermission.TOURNAMENT_MANAGE,
        AppPermission.TOURNAMENT_APPROVE,
        AppPermission.TOURNAMENT_BY_USER,
        AppPermission.TOURNAMENT_RESULT_MANAGE,
        AppPermission.ORDER_HISTORY,
        AppPermission.ORDER_BY_OWNER,
        AppPermission.ORDER_VIEW,
        AppPermission.ORDER_UPDATE),
    SELLER("isSeller",
        AppPermission.NOTIFICATION_SEND,
        AppPermission.UPLOAD_IMAGE,
        AppPermission.NOTIFICATION_VIEW,
        AppPermission.EMPLOYEE_CREATE,
        AppPermission.EMPLOYEE_MANAGE,
        AppPermission.EMPLOYEE_LIST_BY_OWNER,
        AppPermission.STATISTICS_BY_USER,
        AppPermission.SELF_VIEW,
        AppPermission.PROFILE_VIEW,
        AppPermission.PROFILE_UPDATE,
        AppPermission.SELF_PASSWORD_UPDATE,
        AppPermission.CANCELLATION_VIEW,
        AppPermission.BOOKING_REPORT,
        AppPermission.BOOKING_VIEW,
        AppPermission.BOOKING_UPDATE,
        AppPermission.BOOKING_OWNER_VIEW,
        AppPermission.COURT_MANAGE,
        AppPermission.PRODUCT_MANAGE,
        AppPermission.NEWS_MANAGE,
        AppPermission.TOURNAMENT_MANAGE,
        AppPermission.TOURNAMENT_BY_USER,
        AppPermission.TOURNAMENT_RESULT_MANAGE,
        AppPermission.ORDER_BY_OWNER,
        AppPermission.ORDER_VIEW,
        AppPermission.ORDER_UPDATE),
    CLIENT("isClient",
        AppPermission.UPLOAD_IMAGE,
        AppPermission.NOTIFICATION_VIEW,
        AppPermission.SELF_VIEW,
        AppPermission.PROFILE_VIEW,
        AppPermission.PROFILE_UPDATE,
        AppPermission.SELF_PASSWORD_UPDATE,
        AppPermission.CANCELLATION_VIEW,
        AppPermission.BOOKING_CREATE,
        AppPermission.BOOKING_HISTORY,
        AppPermission.BOOKING_VIEW,
        AppPermission.BOOKING_UPDATE,
        AppPermission.REVIEW_WRITE,
        AppPermission.ORDER_CREATE,
        AppPermission.ORDER_HISTORY,
        AppPermission.ORDER_VIEW,
        AppPermission.ORDER_UPDATE,
        AppPermission.PAYMENT_CREATE,
        AppPermission.PAYMENT_CAPTURE);

    private final String code;
    private final Set<AppPermission> permissions;

    AppRole(String code, AppPermission first, AppPermission... remaining) {
        this.code = code;
        this.permissions = EnumSet.of(first, remaining);
    }

    public boolean hasPermission(AppPermission permission) {
        return permissions.contains(permission);
    }

    public static Optional<AppRole> fromCode(String code) {
        return Arrays.stream(values()).filter(role -> role.code.equals(code)).findFirst();
    }
}
