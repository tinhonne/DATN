package com.goalguard.backend.payment;

import com.goalguard.backend.base.response.BaseResponse;

import com.goalguard.backend.service.payment.VnPayService;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.PaymentError;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.service.payment.VnPayService.InvalidPaymentRequest;
import com.goalguard.backend.service.payment.VnPayService.Result;
import com.goalguard.backend.service.payment.VnPayService.Target;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class VnPayController {
    private static final Logger LOG = LoggerFactory.getLogger(VnPayController.class);
    private final VnPayService service;
    private final String clientBaseUrl;

    VnPayController(VnPayService service, @Value("${GOALGUARD_CLIENT_URL:http://localhost:3500}") String clientBaseUrl) {
        this.service = service;
        this.clientBaseUrl = clientBaseUrl.replaceFirst("/+$", "");
    }

    @PostMapping(ApiRoutes.VN_PAY_CREATE_BOOKING_PAYMENT)
    BaseResponse<Map<String, String>> createBookingPayment(@RequestBody BookingPayment request,
            HttpServletRequest servletRequest) {
        return createPayment(Target.BOOKING, request.bookingId(), request.amount(), servletRequest.getRemoteAddr());
    }

    @PostMapping(ApiRoutes.VN_PAY_CREATE_ORDER_PAYMENT)
    BaseResponse<Map<String, String>> createOrderPayment(@RequestBody OrderPayment request,
            HttpServletRequest servletRequest) {
        return createPayment(Target.ORDER, request.orderId(), request.amount(), servletRequest.getRemoteAddr());
    }

    @GetMapping(ApiRoutes.VN_PAY_BOOKING_RETURN)
    ResponseEntity<?> bookingReturn(@RequestParam MultiValueMap<String, String> parameters) {
        try {
            Result result = service.reconcile(Target.BOOKING, parameters);
            if (result.paid()) {
                return redirect("/payment-success");
            }
            if (result == Result.ORDER_NOT_FOUND) {
                return text(HttpStatus.OK, "Lỗi: Không tìm thấy đơn hàng trong Database.");
            }
            if (result == Result.DECLINED) {
                String code = parameters.getFirst("vnp_ResponseCode");
                String description = code != null && code.matches("[0-9]{2}") ? ": " + code : "";
                return text(HttpStatus.OK, "Lỗi từ VNPay" + description);
            }
            return text(HttpStatus.BAD_REQUEST, "Dữ liệu thanh toán không hợp lệ.");
        } catch (RuntimeException ex) {
            LOG.error("VNPay booking return failed", ex);
            return text(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống.");
        }
    }

    @GetMapping(ApiRoutes.VN_PAY_ORDER_RETURN)
    ResponseEntity<Void> orderReturn(@RequestParam MultiValueMap<String, String> parameters) {
        try {
            Result result = service.reconcile(Target.ORDER, parameters);
            return redirect(result.paid() ? "/paymentorder-success" : "/paymentorder-fail");
        } catch (RuntimeException ex) {
            LOG.error("VNPay service-order return failed", ex);
            return redirect("/paymentorder-fail");
        }
    }

    @GetMapping(ApiRoutes.VN_PAY_BOOKING_IPN)
    Map<String, String> bookingIpn(@RequestParam MultiValueMap<String, String> parameters) {
        return acknowledge(Target.BOOKING, parameters);
    }

    @GetMapping(ApiRoutes.VN_PAY_ORDER_IPN)
    Map<String, String> orderIpn(@RequestParam MultiValueMap<String, String> parameters) {
        return acknowledge(Target.ORDER, parameters);
    }

    private Map<String, String> acknowledge(Target target, MultiValueMap<String, String> parameters) {
        try {
            Result result = service.reconcile(target, parameters);
            return Map.of("RspCode", result.code(), "Message", result.message());
        } catch (RuntimeException ex) {
            LOG.error("VNPay IPN failed", ex);
            return Map.of("RspCode", "99", "Message", "Unknown error");
        }
    }

    private BaseResponse<Map<String, String>> createPayment(Target target, Long id, BigDecimal amount, String ip) {
        try {
            return BaseResponse.success(Map.of("paymentUrl", service.createPayment(target, id, amount, ip)));
        } catch (InvalidPaymentRequest ex) {
            throw new AppException(PaymentError.INVALID_PAYMENT);
        } catch (RuntimeException ex) {
            LOG.error("Cannot create VNPay payment", ex);
            throw new AppException(PaymentError.PAYMENT_UNAVAILABLE);
        }
    }

    private ResponseEntity<Void> redirect(String path) {
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(clientBaseUrl + path)).build();
    }

    private static ResponseEntity<String> text(HttpStatus status, String message) {
        return ResponseEntity.status(status).contentType(MediaType.TEXT_PLAIN).body(message);
    }

    record BookingPayment(Long bookingId, BigDecimal amount) {}

    record OrderPayment(Long orderId, BigDecimal amount) {}
}
