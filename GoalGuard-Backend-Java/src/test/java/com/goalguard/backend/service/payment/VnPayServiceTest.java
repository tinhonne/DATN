package com.goalguard.backend.service.payment;

import static com.goalguard.backend.service.payment.VnPayService.Result.ALREADY_CONFIRMED;
import static com.goalguard.backend.service.payment.VnPayService.Result.CONFIRMED;
import static com.goalguard.backend.service.payment.VnPayService.Result.INVALID_AMOUNT;
import static com.goalguard.backend.service.payment.VnPayService.Result.INVALID_SIGNATURE;
import static com.goalguard.backend.service.payment.VnPayService.Target.BOOKING;
import static com.goalguard.backend.service.payment.VnPayService.Target.ORDER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.util.LinkedMultiValueMap;

class VnPayServiceTest {
    private static final String TEST_KEY = "local-test-key";
    private static final String MERCHANT = "TESTMERCHANT";
    private static final String TRANSACTION_REF = "7_20261213000000";

    private final PaymentJdbc jdbc = new PaymentJdbc();
    private VnPayService service;
    private final com.goalguard.backend.service.content.NotificationService notices = mock(com.goalguard.backend.service.content.NotificationService.class);

    @BeforeEach
    void setUp() {
        service = new VnPayServiceImpl(notices,
                jdbc, MERCHANT, TEST_KEY,
                "https://example.test/pay",
                "https://example.test/api/vnpay/vnpay-return",
                "https://example.test/api/service-payment/vnpay-return");
    }

    @Test
    void refusesUnsignedCallbacksBeforeReadingPaymentState() {
        var callback = bookingNotification("15000000", "00", "00");
        callback.remove("vnp_SecureHash");

        assertThat(service.reconcile(BOOKING, callback)).isEqualTo(INVALID_SIGNATURE);
        assertThat(jdbc.reads).isZero();
        assertThat(jdbc.updates).isZero();
    }

    @Test
    void refusesWrongMerchantOrPaymentScope() throws Exception {
        var callback = bookingNotification("15000000", "00", "00");
        callback.set("vnp_TmnCode", "ANOTHER");
        callback.set("vnp_SecureHash", signedBookingNotification("15000000", "ANOTHER", "00", "00"));

        assertThat(service.reconcile(BOOKING, callback)).isEqualTo(INVALID_SIGNATURE);
        assertThat(service.reconcile(ORDER, bookingNotification("15000000", "00", "00")))
                .isEqualTo(INVALID_SIGNATURE);
        assertThat(jdbc.reads).isZero();
    }

    @Test
    void comparesSignedAmountWithStoredAmount() throws Exception {
        assertThat(service.reconcile(BOOKING, bookingNotification("100", "00", "00")))
                .isEqualTo(INVALID_AMOUNT);
        assertThat(jdbc.updates).isZero();
    }

    @Test
    void reconcilesAnAlreadyPaidBookingWithoutApplyingAnotherTransition() throws Exception {
        assertThat(service.reconcile(BOOKING, bookingNotification("15000000", "00", "00")))
                .isEqualTo(CONFIRMED);
        assertThat(service.reconcile(BOOKING, bookingNotification("15000000", "00", "00")))
                .isEqualTo(ALREADY_CONFIRMED);
        assertThat(service.reconcile(BOOKING, bookingNotification("15000000", "24", "02")))
                .isEqualTo(ALREADY_CONFIRMED);
        assertThat(jdbc.updates).isEqualTo(1);
        assertThat(jdbc.status).isEqualTo("final");
    }

    @Test
    void onlyNotifiesVerifiedFailedPayments() {
        assertThat(service.reconcile(BOOKING, bookingNotification("15000000", "24", "02")))
            .isEqualTo(VnPayService.Result.DECLINED);
        org.mockito.Mockito.verify(notices).paymentFailed(7L, true, TRANSACTION_REF);
        var invalid = bookingNotification("15000000", "24", "02");
        invalid.remove("vnp_SecureHash");
        assertThat(service.reconcile(BOOKING, invalid)).isEqualTo(INVALID_SIGNATURE);
        org.mockito.Mockito.verifyNoMoreInteractions(notices);
        assertThat(jdbc.updates).isZero();
    }

    @Test
    void createsPaymentFromStoredPrice() {
        assertThat(service.createPayment(BOOKING, 7L, new BigDecimal("150000"), "127.0.0.1"))
                .contains("vnp_Amount=15000000", "vnp_SecureHash=");
        assertThatThrownBy(() -> service.createPayment(BOOKING, 7L, BigDecimal.ONE, "127.0.0.1"))
                .isInstanceOf(VnPayService.InvalidPaymentRequest.class);
    }

    private static LinkedMultiValueMap<String, String> bookingNotification(String amount, String responseCode,
            String transactionStatus) {
        var callback = new LinkedMultiValueMap<String, String>();
        callback.add("vnp_Amount", amount);
        callback.add("vnp_OrderInfo", BOOKING.orderInfo);
        callback.add("vnp_ResponseCode", responseCode);
        callback.add("vnp_TmnCode", MERCHANT);
        callback.add("vnp_TransactionStatus", transactionStatus);
        callback.add("vnp_TxnRef", TRANSACTION_REF);
        try {
            callback.add("vnp_SecureHash", signedBookingNotification(amount, MERCHANT, responseCode, transactionStatus));
        } catch (Exception ex) {
            throw new AssertionError("Could not prepare signed fixture", ex);
        }
        return callback;
    }

    private static String signedBookingNotification(String amount, String merchant, String responseCode,
            String transactionStatus) throws Exception {
        String message = "vnp_Amount=" + amount
                + "&vnp_OrderInfo=Thanh_toan_dat_san_bong"
                + "&vnp_ResponseCode=" + responseCode
                + "&vnp_TmnCode=" + merchant
                + "&vnp_TransactionStatus=" + transactionStatus
                + "&vnp_TxnRef=" + TRANSACTION_REF;
        Mac hmac = Mac.getInstance("HmacSHA512");
        hmac.init(new SecretKeySpec(TEST_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
        return HexFormat.of().formatHex(hmac.doFinal(message.getBytes(StandardCharsets.UTF_8)));
    }

    private static final class PaymentJdbc extends JdbcTemplate {
        private String status = "pending";
        private int reads;
        private int updates;

        @Override
        public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
            reads++;
            try {
                ResultSet row = mock(ResultSet.class);
                when(row.getBigDecimal("amount")).thenReturn(new BigDecimal("150000.00"));
                when(row.getString("status")).thenReturn(status);
                return List.of(mapper.mapRow(row, 0));
            } catch (SQLException ex) {
                throw new AssertionError("Could not map fixture row", ex);
            }
        }

        @Override
        public int update(String sql, Object... args) {
            updates++;
            status = "final";
            return 1;
        }
    }
}
