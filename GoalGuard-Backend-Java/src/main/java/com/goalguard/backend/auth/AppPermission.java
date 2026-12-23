package com.goalguard.backend.auth;

import com.goalguard.backend.config.ApiRoutes;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpMethod;

public enum AppPermission {
    PUBLIC(
        route(HttpMethod.POST, ApiRoutes.AUTH_REGISTER),
        route(HttpMethod.POST, ApiRoutes.AUTH_LOGIN),
        route(HttpMethod.POST, ApiRoutes.AUTH_FORGOT_PASSWORD),
        route(HttpMethod.POST, ApiRoutes.AUTH_RESET_PASSWORD),
        route(HttpMethod.GET, ApiRoutes.CATALOG_ALL),
        route(HttpMethod.GET, ApiRoutes.CATALOG_ALL_WITH_SLASH),
        route(HttpMethod.GET, ApiRoutes.CATALOG_SEARCH),
        route(HttpMethod.GET, ApiRoutes.CATALOG_FIND),
        route(HttpMethod.GET, ApiRoutes.COURT_ALL),
        route(HttpMethod.GET, ApiRoutes.COURT_ALL_WITH_SLASH),
        route(HttpMethod.GET, ApiRoutes.COURT_FIND),
        route(HttpMethod.GET, ApiRoutes.COURT_SEARCH),
        route(HttpMethod.GET, ApiRoutes.COURT_BY_USER),
        route(HttpMethod.GET, ApiRoutes.COURT_BY_AREA),
        route(HttpMethod.GET, ApiRoutes.PRODUCT_ALL),
        route(HttpMethod.GET, ApiRoutes.PRODUCT_ALL_WITH_SLASH),
        route(HttpMethod.GET, ApiRoutes.PRODUCT_FIND),
        route(HttpMethod.GET, ApiRoutes.PRODUCT_BY_USER),
        route(HttpMethod.GET, ApiRoutes.PRODUCT_SEARCH),
        route(HttpMethod.GET, ApiRoutes.RESIDENCE_RULES_ALL),
        route(HttpMethod.GET, ApiRoutes.RESIDENCE_RULES_ALL_WITH_SLASH),
        route(HttpMethod.GET, ApiRoutes.RESIDENCE_RULES_SEARCH),
        route(HttpMethod.GET, ApiRoutes.RESIDENCE_RULES_FIND),
        route(HttpMethod.GET, ApiRoutes.REVIEW_ALL),
        route(HttpMethod.GET, ApiRoutes.REVIEW_ALL_WITH_SLASH),
        route(HttpMethod.GET, ApiRoutes.REVIEW_BY_COURT),
        route(HttpMethod.POST, ApiRoutes.CHAT_SEND),
        route(HttpMethod.POST, ApiRoutes.CHAT_CLEAR_HISTORY),
        route(HttpMethod.GET, ApiRoutes.CHAT_HISTORY),
        route(HttpMethod.GET, ApiRoutes.CHAT_USER_INSIGHT),
        route(HttpMethod.GET, ApiRoutes.CHAT_RECOMMENDED_COURTS),
        route(HttpMethod.GET, ApiRoutes.NEWS_LIST),
        route(HttpMethod.GET, ApiRoutes.NEWS_SEARCH),
        route(HttpMethod.GET, ApiRoutes.NEWS_DETAIL),
        route(HttpMethod.GET, ApiRoutes.TOURNAMENT_LIST),
        route(HttpMethod.GET, ApiRoutes.TOURNAMENT_SEARCH),
        route(HttpMethod.GET, ApiRoutes.TOURNAMENT_DETAIL),
        route(HttpMethod.GET, ApiRoutes.TOURNAMENT_RESULT_LIST),
        route(HttpMethod.GET, ApiRoutes.TOURNAMENT_RESULT_SEARCH),
        route(HttpMethod.GET, ApiRoutes.TOURNAMENT_RESULT_DETAIL),
        route(HttpMethod.GET, ApiRoutes.VN_PAY_BOOKING_RETURN),
        route(HttpMethod.GET, ApiRoutes.VN_PAY_ORDER_RETURN),
        route(HttpMethod.GET, ApiRoutes.VN_PAY_BOOKING_IPN),
        route(HttpMethod.GET, ApiRoutes.VN_PAY_ORDER_IPN)),
    UPLOAD_IMAGE(route(HttpMethod.POST, ApiRoutes.UPLOAD_IMAGE)),
    NOTIFICATION_SEND(
        route(HttpMethod.POST, ApiRoutes.NOTIFICATION_CREATE),
        route(HttpMethod.GET, ApiRoutes.NOTIFICATION_RECIPIENTS),
        route(HttpMethod.GET, ApiRoutes.NOTIFICATION_SENT),
        route(HttpMethod.GET, ApiRoutes.NOTIFICATION_SENT_EMAILS),
        route(HttpMethod.GET, ApiRoutes.NOTIFICATION_SENT_RECIPIENTS)),
    NOTIFICATION_ADMIN_SEND(
        route(HttpMethod.POST, ApiRoutes.AUTH_NOTIFY),
        route(HttpMethod.POST, ApiRoutes.NOTIFICATION_CREATE_BY_EMAIL)),
    NOTIFICATION_MANAGE(
        route(HttpMethod.GET, ApiRoutes.NOTIFICATION_LIST),
        route(HttpMethod.GET, ApiRoutes.NOTIFICATION_BY_ROLE)),
    NOTIFICATION_VIEW(
        route(HttpMethod.GET, ApiRoutes.INBOX),
        route(HttpMethod.GET, ApiRoutes.NOTICE_DETAIL),
        route(HttpMethod.GET, ApiRoutes.NOTICE_COUNT),
        route(HttpMethod.PATCH, ApiRoutes.NOTICE_READ),
        route(HttpMethod.PATCH, ApiRoutes.NOTICE_READ_ALL)),
    EMPLOYEE_CREATE(
        route(HttpMethod.POST, ApiRoutes.EMPLOYEE_ADD)),
    EMPLOYEE_MANAGE(
        route(HttpMethod.PUT, ApiRoutes.EMPLOYEE_UPDATE),
        route(HttpMethod.DELETE, ApiRoutes.EMPLOYEE_DELETE),
        route(HttpMethod.GET, ApiRoutes.EMPLOYEE_BY_ID)),
    EMPLOYEE_LIST(
        route(HttpMethod.GET, ApiRoutes.EMPLOYEE_ALL)),
    EMPLOYEE_LIST_BY_OWNER(
        route(HttpMethod.GET, ApiRoutes.EMPLOYEE_BY_USER)),
    STATISTICS_VIEW(
        route(HttpMethod.GET, ApiRoutes.STATISTICS_DASHBOARD),
        route(HttpMethod.GET, ApiRoutes.STATISTICS_COURT_AND_SERVICE_COUNTS),
        route(HttpMethod.GET, ApiRoutes.STATISTICS_CUSTOMER_AND_BOOKING_COUNTS),
        route(HttpMethod.GET, ApiRoutes.STATISTICS_REVENUE)),
    STATISTICS_BY_USER(
        route(HttpMethod.GET, ApiRoutes.STATISTICS_FOR_USER)),
    USER_VIEW(
        route(HttpMethod.POST, ApiRoutes.USER_LIST_USERS),
        route(HttpMethod.GET, ApiRoutes.USER_SEARCH_BY_EMAIL)),
    SELF_VIEW(
        route(HttpMethod.GET, ApiRoutes.USER_PROFILE)),
    PROFILE_VIEW(
        route(HttpMethod.GET, ApiRoutes.USER_PROFILE_BY_ID)),
    USER_CREATE(
        route(HttpMethod.POST, ApiRoutes.USER_CREATE)),
    USER_UPDATE(
        route(HttpMethod.PUT, ApiRoutes.USER_UPDATE)),
    PROFILE_UPDATE(
        route(HttpMethod.PUT, ApiRoutes.USER_UPDATE_PROFILE)),
    SELF_PASSWORD_UPDATE(
        route(HttpMethod.PUT, ApiRoutes.USER_CHANGE_PASSWORD)),
    USER_DELETE(
        route(HttpMethod.DELETE, ApiRoutes.USER_DELETE)),
    CANCELLATION_VIEW(
        route(HttpMethod.GET, ApiRoutes.BOOKING_COURT_CANCELLATIONS)),
    BOOKING_CREATE(
        route(HttpMethod.POST, ApiRoutes.BOOKING_BOOK)),
    BOOKING_REPORT(
        route(HttpMethod.GET, ApiRoutes.BOOKING_REPORT)),
    BOOKING_HISTORY(
        route(HttpMethod.GET, ApiRoutes.BOOKING_HISTORY),
        route(HttpMethod.GET, ApiRoutes.BOOKING_BY_USER)),
    BOOKING_VIEW(
        route(HttpMethod.GET, ApiRoutes.BOOKING_BY_COURT),
        route(HttpMethod.GET, ApiRoutes.BOOKING_BY_ID)),
    BOOKING_UPDATE(
        route(HttpMethod.PUT, ApiRoutes.BOOKING_UPDATE_STATUS)),
    BOOKING_OWNER_VIEW(
        route(HttpMethod.GET, ApiRoutes.BOOKING_BY_COURT_OWNER)),
    CATALOG_MANAGE(
        route(HttpMethod.POST, ApiRoutes.CATALOG_ADD),
        route(HttpMethod.PUT, ApiRoutes.CATALOG_UPDATE),
        route(HttpMethod.DELETE, ApiRoutes.CATALOG_DELETE)),
    COURT_MANAGE(
        route(HttpMethod.POST, ApiRoutes.COURT_ADD),
        route(HttpMethod.PUT, ApiRoutes.COURT_UPDATE),
        route(HttpMethod.DELETE, ApiRoutes.COURT_DELETE)),
    COURT_APPROVE(
        route(HttpMethod.PUT, ApiRoutes.COURT_APPROVAL)),
    PRODUCT_MANAGE(
        route(HttpMethod.POST, ApiRoutes.PRODUCT_ADD),
        route(HttpMethod.PUT, ApiRoutes.PRODUCT_UPDATE),
        route(HttpMethod.DELETE, ApiRoutes.PRODUCT_DELETE)),
    RULE_MANAGE(
        route(HttpMethod.POST, ApiRoutes.RESIDENCE_RULES_ADD),
        route(HttpMethod.POST, ApiRoutes.RESIDENCE_RULES_ADD_WITH_SLASH),
        route(HttpMethod.PUT, ApiRoutes.RESIDENCE_RULES_UPDATE),
        route(HttpMethod.DELETE, ApiRoutes.RESIDENCE_RULES_DELETE)),
    REVIEW_WRITE(
        route(HttpMethod.POST, ApiRoutes.REVIEW_ADD),
        route(HttpMethod.POST, ApiRoutes.REVIEW_ADD_WITH_SLASH),
        route(HttpMethod.PUT, ApiRoutes.REVIEW_UPDATE),
        route(HttpMethod.POST, ApiRoutes.REVIEW_DELETE_BY_CUSTOMER)),
    REVIEW_MODERATE(
        route(HttpMethod.DELETE, ApiRoutes.REVIEW_DELETE)),
    CHAT_STATS(
        route(HttpMethod.GET, ApiRoutes.CHAT_CACHE_STATS)),
    NEWS_MANAGE(
        route(HttpMethod.POST, ApiRoutes.NEWS_CREATE),
        route(HttpMethod.PUT, ApiRoutes.NEWS_UPDATE),
        route(HttpMethod.DELETE, ApiRoutes.NEWS_DELETE)),
    TOURNAMENT_MANAGE(
        route(HttpMethod.POST, ApiRoutes.TOURNAMENT_CREATE),
        route(HttpMethod.PUT, ApiRoutes.TOURNAMENT_UPDATE),
        route(HttpMethod.DELETE, ApiRoutes.TOURNAMENT_DELETE)),
    TOURNAMENT_APPROVE(
        route(HttpMethod.PUT, ApiRoutes.TOURNAMENT_APPROVE)),
    TOURNAMENT_BY_USER(
        route(HttpMethod.GET, ApiRoutes.TOURNAMENT_USER_TOURNAMENTS),
        route(HttpMethod.GET, ApiRoutes.TOURNAMENT_RESULT_BY_USER)),
    TOURNAMENT_RESULT_MANAGE(
        route(HttpMethod.POST, ApiRoutes.TOURNAMENT_RESULT_CREATE),
        route(HttpMethod.PUT, ApiRoutes.TOURNAMENT_RESULT_UPDATE),
        route(HttpMethod.DELETE, ApiRoutes.TOURNAMENT_RESULT_DELETE)),
    ORDER_CREATE(
        route(HttpMethod.POST, ApiRoutes.ORDER_PLACE_ORDER)),
    ORDER_HISTORY(
        route(HttpMethod.GET, ApiRoutes.ORDER_ORDER_HISTORY)),
    ORDER_BY_OWNER(
        route(HttpMethod.GET, ApiRoutes.ORDER_ORDERS_BY_OWNER)),
    ORDER_VIEW(
        route(HttpMethod.GET, ApiRoutes.ORDER_ORDER_BY_ID)),
    ORDER_UPDATE(
        route(HttpMethod.PUT, ApiRoutes.ORDER_UPDATE_STATUS)),
    PAYMENT_CREATE(
        route(HttpMethod.POST, ApiRoutes.PAY_PAL_CREATE_ORDER),
        route(HttpMethod.POST, ApiRoutes.VN_PAY_CREATE_BOOKING_PAYMENT),
        route(HttpMethod.POST, ApiRoutes.VN_PAY_CREATE_ORDER_PAYMENT)),
    PAYMENT_CAPTURE(
        route(HttpMethod.GET, ApiRoutes.PAY_PAL_CAPTURE_ORDER));

    private final Route[] routes;
    private static final Map<Route, AppPermission> INDEX = indexRoutes();

    AppPermission(Route... routes) {
        this.routes = routes;
    }

    // Spring already resolved path variables and chose the most specific controller mapping.
    public static Optional<AppPermission> resolve(String method, String mappingPattern) {
        String verb = "HEAD".equals(method) ? "GET" : method;
        return Optional.ofNullable(INDEX.get(new Route(verb, mappingPattern)));
    }

    private static Map<Route, AppPermission> indexRoutes() {
        Map<Route, AppPermission> index = new HashMap<>();
        for (AppPermission permission : values()) {
            for (Route route : permission.routes) {
                if (index.putIfAbsent(route, permission) != null) {
                    throw new IllegalStateException("Duplicate permission mapping " + route);
                }
            }
        }
        return Map.copyOf(index);
    }

    private static Route route(HttpMethod method, String path) {
        return new Route(method.name(), path);
    }

    private record Route(String method, String path) {}
}
