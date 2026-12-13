package com.goalguard.backend.payment;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

@Service
class VnPayService {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String SUCCESS = "00";

    private final JdbcTemplate jdbc;
    private final String merchantCode;
    private final String secret;
    private final String gatewayUrl;
    private final String bookingReturnUrl;
    private final String serviceReturnUrl;

    VnPayService(
            JdbcTemplate jdbc,
            @Value("${VNP_TMN_CODE:}") String merchantCode,
            @Value("${VNP_HASH_SECRET:}") String secret,
            @Value("${VNP_URL:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}") String gatewayUrl,
            @Value("${VNP_RETURN_URL:}") String bookingReturnUrl,
            @Value("${VNP_SERVICE_RETURN_URL:}") String serviceReturnUrl) {
        this.jdbc = jdbc;
        this.merchantCode = merchantCode;
        this.secret = secret;
        this.gatewayUrl = gatewayUrl;
        this.bookingReturnUrl = bookingReturnUrl;
        this.serviceReturnUrl = serviceReturnUrl;
    }

    String createPayment(Target target, Long id, BigDecimal requestedAmount, String clientIp) {
        if (id == null || id <= 0 || requestedAmount == null || requestedAmount.signum() <= 0) {
            throw new InvalidPaymentRequest("Missing " + target.requestId + " or amount");
        }

        String returnUrl = target == Target.BOOKING ? bookingReturnUrl : serviceReturnUrl;
        if (merchantCode.isBlank() || secret.isBlank() || returnUrl.isBlank()) {
            throw new IllegalStateException("VNPay configuration is incomplete");
        }

        Payable payable = findPayable(target, id, false);
        if (payable == null || !payable.isPayable() || payable.amount().signum() <= 0) {
            throw new InvalidPaymentRequest("Order is not payable");
        }
        if (payable.amount().compareTo(requestedAmount) != 0) {
            throw new InvalidPaymentRequest("Invalid payment amount");
        }

        ZonedDateTime now = ZonedDateTime.now(VIETNAM);
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", merchantCode);
        params.put("vnp_Locale", "vn");
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", id + "_" + UUID.randomUUID().toString().replace("-", ""));
        params.put("vnp_OrderInfo", target.orderInfo);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Amount", gatewayAmount(payable.amount()).toPlainString());
        params.put("vnp_ReturnUrl", returnUrl);
        params.put("vnp_IpAddr", clientIp);
        params.put("vnp_CreateDate", DATE_FORMAT.format(now));
        params.put("vnp_ExpireDate", DATE_FORMAT.format(now.plusMinutes(15)));

        String signedQuery = canonicalQuery(params);
        return gatewayUrl + "?" + signedQuery + "&vnp_SecureHash=" + sign(signedQuery);
    }

    @Transactional
    public Result reconcile(Target target, MultiValueMap<String, String> rawParams) {
        Map<String, String> params = new TreeMap<>();
        for (Map.Entry<String, List<String>> entry : rawParams.entrySet()) {
            if (!entry.getKey().startsWith("vnp_")) {
                continue;
            }
            if (entry.getValue().size() != 1) {
                return Result.INVALID_SIGNATURE;
            }
            params.put(entry.getKey(), entry.getValue().get(0));
        }

        String providedHash = params.remove("vnp_SecureHash");
        params.remove("vnp_SecureHashType");
        if (!validSignature(params, providedHash)
                || !merchantCode.equals(params.get("vnp_TmnCode"))
                || !target.orderInfo.equals(params.get("vnp_OrderInfo"))) {
            return Result.INVALID_SIGNATURE;
        }

        Long id = payableId(params.get("vnp_TxnRef"));
        if (id == null) {
            return Result.ORDER_NOT_FOUND;
        }

        Payable payable = findPayable(target, id, true);
        if (payable == null) {
            return Result.ORDER_NOT_FOUND;
        }
        if (!hasExpectedAmount(params.get("vnp_Amount"), payable.amount())) {
            return Result.INVALID_AMOUNT;
        }

        if ("final".equals(payable.status())) {
            return Result.ALREADY_CONFIRMED;
        }
        if (!payable.isPayable()
                || !SUCCESS.equals(params.get("vnp_ResponseCode"))
                || !SUCCESS.equals(params.get("vnp_TransactionStatus"))) {
            return Result.DECLINED;
        }

        jdbc.update(target.finalizeQuery, id);
        return Result.CONFIRMED;
    }

    private Payable findPayable(Target target, long id, boolean lockRow) {
        String query = target.lookupQuery;
        if (lockRow) {
            query += " FOR UPDATE";
        }
        List<Payable> rows = jdbc.query(
                query,
                (row, index) -> new Payable(row.getBigDecimal("amount"), row.getString("status")),
                id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private boolean validSignature(Map<String, String> params, String providedHash) {
        if (merchantCode.isBlank() || secret.isBlank() || providedHash == null || providedHash.length() != 128) {
            return false;
        }
        try {
            byte[] expected = HexFormat.of().parseHex(sign(canonicalQuery(params)));
            byte[] provided = HexFormat.of().parseHex(providedHash);
            return MessageDigest.isEqual(expected, provided);
        } catch (IllegalArgumentException malformedHash) {
            return false;
        }
    }

    private String sign(String query) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return HexFormat.of().formatHex(mac.doFinal(query.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Cannot sign VNPay request", exception);
        }
    }

    private static String canonicalQuery(Map<String, String> params) {
        return params.entrySet().stream()
                .filter(entry -> entry.getValue() != null && !entry.getValue().isEmpty())
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static Long payableId(String reference) {
        if (reference == null) {
            return null;
        }
        int separator = reference.indexOf('_');
        if (separator < 1 || separator == reference.length() - 1) {
            return null;
        }
        try {
            long id = Long.parseLong(reference.substring(0, separator));
            return id > 0 ? id : null;
        } catch (NumberFormatException malformedId) {
            return null;
        }
    }

    private static BigDecimal gatewayAmount(BigDecimal amount) {
        return amount.movePointRight(2).setScale(0);
    }

    private static boolean hasExpectedAmount(String providedAmount, BigDecimal expectedAmount) {
        return providedAmount != null
                && providedAmount.length() <= 20
                && providedAmount.chars().allMatch(Character::isDigit)
                && !providedAmount.isEmpty()
                && gatewayAmount(expectedAmount).toPlainString().equals(providedAmount);
    }

    private record Payable(BigDecimal amount, String status) {
        boolean isPayable() {
            return "pending".equals(status) || "approved".equals(status);
        }
    }

    enum Target {
        BOOKING(
                "bookingId",
                "Thanh_toan_dat_san_bong",
                "SELECT total_amount AS amount, status FROM bookings WHERE id = ?",
                "UPDATE bookings SET status = 'final' WHERE id = ?"),
        ORDER(
                "orderId",
                "Thanh_toan_dich_vu",
                "SELECT total_price AS amount, status FROM orders WHERE id = ?",
                "UPDATE orders SET status = 'final' WHERE id = ?");

        final String requestId;
        final String orderInfo;
        final String lookupQuery;
        final String finalizeQuery;

        Target(String requestId, String orderInfo, String lookupQuery, String finalizeQuery) {
            this.requestId = requestId;
            this.orderInfo = orderInfo;
            this.lookupQuery = lookupQuery;
            this.finalizeQuery = finalizeQuery;
        }
    }

    enum Result {
        CONFIRMED("00", "Confirm Success"),
        DECLINED("00", "Confirm Success"),
        ORDER_NOT_FOUND("01", "Order not found"),
        ALREADY_CONFIRMED("02", "Order already confirmed"),
        INVALID_AMOUNT("04", "Invalid amount"),
        INVALID_SIGNATURE("97", "Invalid signature");

        final String code;
        final String message;

        Result(String code, String message) {
            this.code = code;
            this.message = message;
        }

        boolean paid() {
            return this == CONFIRMED || this == ALREADY_CONFIRMED;
        }
    }

    static class InvalidPaymentRequest extends RuntimeException {
        InvalidPaymentRequest(String message) {
            super(message);
        }
    }
}
