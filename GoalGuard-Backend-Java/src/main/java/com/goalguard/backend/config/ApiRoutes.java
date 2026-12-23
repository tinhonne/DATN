package com.goalguard.backend.config;

/** Public API paths shared by controller mappings and access permissions. */
public final class ApiRoutes {
    public static final String UPLOAD_IMAGE = "/api/upload/image";
    public static final String AUTH_REGISTER = "/api/auth/register";
    public static final String AUTH_LOGIN = "/api/auth/login";
    public static final String AUTH_FORGOT_PASSWORD = "/api/auth/forgot-password";
    public static final String AUTH_RESET_PASSWORD = "/api/auth/reset-password";
    public static final String AUTH_NOTIFY = "/api/auth/notifications";

    public static final String EMPLOYEE_ADD = "/api/employee/addEmployee";
    public static final String EMPLOYEE_UPDATE = "/api/employee/updateEmployee/{id}";
    public static final String EMPLOYEE_DELETE = "/api/employee/deleteEmployee/{id}";
    public static final String EMPLOYEE_ALL = "/api/employee/getAllEmployees";
    public static final String EMPLOYEE_BY_ID = "/api/employee/getEmployeeById/{id}";
    public static final String EMPLOYEE_BY_USER = "/api/employee/getEmployeeByUserId/{userId}";

    public static final String STATISTICS_DASHBOARD = "/api/dashboard/statistics";
    public static final String STATISTICS_COURT_AND_SERVICE_COUNTS = "/api/statistics/count-courts-services";
    public static final String STATISTICS_CUSTOMER_AND_BOOKING_COUNTS = "/api/statistics/count-customers-bookings";
    public static final String STATISTICS_REVENUE = "/api/statistics/revenue-statistics";
    public static final String STATISTICS_FOR_USER = "/api/statistics/{userId}";

    public static final String USER_LIST_USERS = "/api/user/search";
    public static final String USER_SEARCH_BY_EMAIL = "/api/user/searchByEmail";
    public static final String USER_PROFILE = "/api/user/profile";
    public static final String USER_PROFILE_BY_ID = "/api/user/profile/{id}";
    public static final String USER_CREATE = "/api/user";
    public static final String USER_UPDATE = "/api/user/{id}";
    public static final String USER_UPDATE_PROFILE = "/api/user/updateProfile/{id}";
    public static final String USER_CHANGE_PASSWORD = "/api/user/changePassword/{id}";
    public static final String USER_DELETE = "/api/user/{id}";

    public static final String BOOKING_COURT_CANCELLATIONS = "/api/booking/my-court-cancellations";
    public static final String BOOKING_BOOK = "/api/booking/book";
    public static final String BOOKING_REPORT = "/api/booking/revenue-report";
    public static final String BOOKING_HISTORY = "/api/booking/history/{user_id}";
    public static final String BOOKING_BY_COURT = "/api/booking/court/{court_id}";
    public static final String BOOKING_UPDATE_STATUS = "/api/booking/{id}/update-status";
    public static final String BOOKING_BY_USER = "/api/booking/user/{user_id}";
    public static final String BOOKING_BY_COURT_OWNER = "/api/booking/userCourts/{user_id}";
    public static final String BOOKING_BY_ID = "/api/booking/{id}";

    public static final String CATALOG_ALL = "/api/{catalog:areas|field-types|product-types}";
    public static final String CATALOG_ALL_WITH_SLASH = "/api/{catalog:areas|field-types|product-types}/";
    public static final String CATALOG_SEARCH = "/api/{catalog:areas|field-types|product-types}/search";
    public static final String CATALOG_FIND = "/api/{catalog:areas|field-types|product-types}/{id}";
    public static final String CATALOG_ADD = "/api/{catalog:areas|field-types|product-types}/add";
    public static final String CATALOG_UPDATE = "/api/{catalog:areas|field-types|product-types}/update/{id}";
    public static final String CATALOG_DELETE = "/api/{catalog:areas|field-types|product-types}/delete/{id}";

    public static final String COURT_ALL = "/api/courts";
    public static final String COURT_ALL_WITH_SLASH = "/api/courts/";
    public static final String COURT_FIND = "/api/courts/{id}";
    public static final String COURT_SEARCH = "/api/courts/search";
    public static final String COURT_BY_USER = "/api/courts/user/{id}";
    public static final String COURT_BY_AREA = "/api/courts/area/{id}";
    public static final String COURT_ADD = "/api/courts/add";
    public static final String COURT_UPDATE = "/api/courts/update/{id}";
    public static final String COURT_APPROVAL = "/api/courts/{id}/update-approval-status";
    public static final String COURT_DELETE = "/api/courts/delete/{id}";

    public static final String PRODUCT_ALL = "/api/products";
    public static final String PRODUCT_ALL_WITH_SLASH = "/api/products/";
    public static final String PRODUCT_FIND = "/api/products/{id}";
    public static final String PRODUCT_BY_USER = "/api/products/user/{id}";
    public static final String PRODUCT_SEARCH = "/api/products/search";
    public static final String PRODUCT_ADD = "/api/products/add";
    public static final String PRODUCT_UPDATE = "/api/products/update/{id}";
    public static final String PRODUCT_DELETE = "/api/products/delete/{id}";

    public static final String RESIDENCE_RULES_ALL = "/api/residence-rules";
    public static final String RESIDENCE_RULES_ALL_WITH_SLASH = "/api/residence-rules/";
    public static final String RESIDENCE_RULES_SEARCH = "/api/residence-rules/search";
    public static final String RESIDENCE_RULES_FIND = "/api/residence-rules/{ruleId}";
    public static final String RESIDENCE_RULES_ADD = "/api/residence-rules";
    public static final String RESIDENCE_RULES_ADD_WITH_SLASH = "/api/residence-rules/";
    public static final String RESIDENCE_RULES_UPDATE = "/api/residence-rules/{ruleId}";
    public static final String RESIDENCE_RULES_DELETE = "/api/residence-rules/{ruleId}";

    public static final String REVIEW_ALL = "/api/reviews";
    public static final String REVIEW_ALL_WITH_SLASH = "/api/reviews/";
    public static final String REVIEW_BY_COURT = "/api/reviews/{id}";
    public static final String REVIEW_ADD = "/api/reviews";
    public static final String REVIEW_ADD_WITH_SLASH = "/api/reviews/";
    public static final String REVIEW_UPDATE = "/api/reviews/{id}";
    public static final String REVIEW_DELETE = "/api/reviews/{id}";
    public static final String REVIEW_DELETE_BY_CUSTOMER = "/api/reviews/delete-user-review/{id}";

    public static final String CHAT_SEND = "/api/chatbot/send";
    public static final String CHAT_CLEAR_HISTORY = "/api/chatbot/clear-history";
    public static final String CHAT_HISTORY = "/api/chatbot/history";
    public static final String CHAT_USER_INSIGHT = "/api/chatbot/user-insight";
    public static final String CHAT_RECOMMENDED_COURTS = "/api/chatbot/recommended-courts";
    public static final String CHAT_CACHE_STATS = "/api/chatbot/cache-stats";

    public static final String NEWS_LIST = "/api/news";
    public static final String NEWS_SEARCH = "/api/news/search";
    public static final String NEWS_DETAIL = "/api/news/{id}";
    public static final String NEWS_CREATE = "/api/news";
    public static final String NEWS_UPDATE = "/api/news/{id}";
    public static final String NEWS_DELETE = "/api/news/{id}";

    public static final String NOTIFICATION_RECIPIENTS = "/api/notifications/recipients";
    public static final String NOTIFICATION_SENT = "/api/notifications/sent";
    public static final String NOTIFICATION_SENT_EMAILS = NOTIFICATION_SENT + "/recipient-emails";
    public static final String NOTIFICATION_SENT_RECIPIENTS = NOTIFICATION_SENT + "/{id}/recipients";
    public static final String INBOX = "/api/notifications/me";
    public static final String NOTICE_DETAIL = INBOX + "/{id}";
    public static final String NOTICE_COUNT = INBOX + "/unread-count";
    public static final String NOTICE_READ = NOTICE_DETAIL + "/read";
    public static final String NOTICE_READ_ALL = INBOX + "/read-all";
    public static final String NOTIFICATION_LIST = "/api/notifications";
    public static final String NOTIFICATION_BY_ROLE = "/api/notifications/{role}";
    public static final String NOTIFICATION_CREATE = "/api/notifications";
    public static final String NOTIFICATION_CREATE_BY_EMAIL = "/api/notifications/createNotificationByEmail";

    public static final String TOURNAMENT_LIST = "/api/tournaments";
    public static final String TOURNAMENT_SEARCH = "/api/tournaments/search";
    public static final String TOURNAMENT_USER_TOURNAMENTS = "/api/tournaments/user/{id}";
    public static final String TOURNAMENT_DETAIL = "/api/tournaments/{id}";
    public static final String TOURNAMENT_CREATE = "/api/tournaments";
    public static final String TOURNAMENT_UPDATE = "/api/tournaments/{id}";
    public static final String TOURNAMENT_APPROVE = "/api/tournaments/{id}/approve";
    public static final String TOURNAMENT_DELETE = "/api/tournaments/{id}";

    public static final String TOURNAMENT_RESULT_LIST = "/api/tournament-results";
    public static final String TOURNAMENT_RESULT_SEARCH = "/api/tournament-results/search";
    public static final String TOURNAMENT_RESULT_BY_USER = "/api/tournament-results/tournament-results/{userId}";
    public static final String TOURNAMENT_RESULT_DETAIL = "/api/tournament-results/{id}";
    public static final String TOURNAMENT_RESULT_CREATE = "/api/tournament-results";
    public static final String TOURNAMENT_RESULT_UPDATE = "/api/tournament-results/{id}";
    public static final String TOURNAMENT_RESULT_DELETE = "/api/tournament-results/{id}";

    public static final String ORDER_PLACE_ORDER = "/api/orders/place-order";
    public static final String ORDER_ORDER_HISTORY = "/api/orders/order-history/{userId}";
    public static final String ORDER_ORDERS_BY_OWNER = "/api/orders/user/{userId}";
    public static final String ORDER_ORDER_BY_ID = "/api/orders/{id}";
    public static final String ORDER_UPDATE_STATUS = "/api/orders/{id}/update-status";

    public static final String PAY_PAL_CREATE_ORDER = "/api/payment/pay";
    public static final String PAY_PAL_CAPTURE_ORDER = "/api/payment/executePayment";

    public static final String VN_PAY_CREATE_BOOKING_PAYMENT = "/api/vnpay/create-payment";
    public static final String VN_PAY_CREATE_ORDER_PAYMENT = "/api/service-payment/create-payment";
    public static final String VN_PAY_BOOKING_RETURN = "/api/vnpay/vnpay-return";
    public static final String VN_PAY_ORDER_RETURN = "/api/service-payment/vnpay-return";
    public static final String VN_PAY_BOOKING_IPN = "/api/vnpay/vnpay-ipn";
    public static final String VN_PAY_ORDER_IPN = "/api/service-payment/vnpay-ipn";

    private ApiRoutes() {
    }
}
