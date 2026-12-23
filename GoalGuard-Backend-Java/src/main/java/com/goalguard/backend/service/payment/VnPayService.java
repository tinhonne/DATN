package com.goalguard.backend.service.payment;

import java.math.BigDecimal;
import org.springframework.util.MultiValueMap;

public interface VnPayService {
    String createPayment(Target target, Long id, BigDecimal requestedAmount, String clientIp);

    Result reconcile(Target target, MultiValueMap<String, String> rawParams);

    enum Target {
        BOOKING("bookingId", "Thanh_toan_dat_san_bong"),
        ORDER("orderId", "Thanh_toan_dich_vu");

        final String requestId;
        final String orderInfo;

        Target(String requestId, String orderInfo) {
            this.requestId = requestId;
            this.orderInfo = orderInfo;
        }
    }

    enum Result {
        CONFIRMED("00", "Confirm Success"),
        DECLINED("00", "Confirm Success"),
        ORDER_NOT_FOUND("01", "Order not found"),
        ALREADY_CONFIRMED("02", "Order already confirmed"),
        INVALID_AMOUNT("04", "Invalid amount"),
        INVALID_SIGNATURE("97", "Invalid signature");

        private final String code;
        private final String message;

        Result(String code, String message) {
            this.code = code;
            this.message = message;
        }

        public String code() {
            return code;
        }

        public String message() {
            return message;
        }

        public boolean paid() {
            return this == CONFIRMED || this == ALREADY_CONFIRMED;
        }
    }

    class InvalidPaymentRequest extends RuntimeException {
        InvalidPaymentRequest(String message) {
            super(message);
        }
    }
}
