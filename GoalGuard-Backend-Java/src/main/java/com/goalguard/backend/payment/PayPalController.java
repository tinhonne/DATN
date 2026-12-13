package com.goalguard.backend.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/payment")
class PayPalController {
    private static final Logger LOG = LoggerFactory.getLogger(PayPalController.class);
    private final RestClient paypal;
    private final String clientId;
    private final String clientSecret;
    private final URI clientOrigin;

    PayPalController(
            RestClient.Builder restClient,
            @Value("${PAYPAL_BASE_URL:https://api-m.sandbox.paypal.com}") String paypalBaseUrl,
            @Value("${PAYPAL_CLIENT_ID:}") String clientId,
            @Value("${PAYPAL_CLIENT_SECRET:}") String clientSecret,
            @Value("${GOALGUARD_CLIENT_URL:http://localhost:3500}") String clientUrl) {
        this.paypal = restClient.baseUrl(paypalBaseUrl).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.clientOrigin = URI.create(clientUrl);
    }

    @PostMapping("/pay")
    ResponseEntity<Map<String, String>> createOrder(@RequestBody CreatePayment request) {
        try {
            Map<String, Object> body = orderBody(request);
            JsonNode order = paypal.post()
                    .uri("/v2/checkout/orders")
                    .headers(headers -> headers.setBearerAuth(getAccessToken()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            String orderId = readRequired(order, "id");
            String approvalUrl = approvalUrl(order);
            return ResponseEntity.ok(Map.of(
                    "approvalUrl", approvalUrl,
                    "accessToken", orderId));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (RuntimeException ex) {
            LOG.error("PayPal create order failed ({})", ex.getClass().getSimpleName());
            return internalError();
        }
    }

    @GetMapping("/executePayment")
    ResponseEntity<Map<String, String>> captureOrder(
            @RequestParam(required = false) String paymentId,
            @RequestParam(required = false) String token) {
        String orderId = paymentId == null || paymentId.isBlank() ? token : paymentId;
        if (orderId == null || !orderId.matches("[A-Za-z0-9]{1,32}")) {
            return ResponseEntity.badRequest().body(Map.of("message", "Missing or invalid paymentId"));
        }

        try {
            String accessToken = getAccessToken();
            JsonNode order = capture(orderId, accessToken);
            return ResponseEntity.ok(Map.of("message", captured(order) ? "Payment successful" : "Payment failed"));
        } catch (RuntimeException ex) {
            LOG.error("PayPal capture failed ({})", ex.getClass().getSimpleName());
            return internalError();
        }
    }

    private JsonNode capture(String orderId, String accessToken) {
        try {
            return paypal.post()
                    .uri("/v2/checkout/orders/{id}/capture", orderId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .header("PayPal-Request-Id", "gg-" + orderId)
                    .header("Prefer", "return=representation")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (HttpClientErrorException.UnprocessableEntity ex) {
            // PayPal can report a duplicate capture after its idempotency key expires.
            // Read the order and check the actual capture status before reporting success.
            return paypal.get()
                    .uri("/v2/checkout/orders/{id}", orderId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(JsonNode.class);
        }
    }

    private Map<String, Object> orderBody(CreatePayment request) {
        if (request.price() == null || request.price().signum() <= 0) {
            throw new IllegalArgumentException("Invalid price");
        }
        BigDecimal total;
        try {
            total = request.price().setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Price must have at most two decimal places");
        }

        Map<String, Object> purchase = new LinkedHashMap<>();
        purchase.put("amount", Map.of("currency_code", "USD", "value", total.toPlainString()));
        if (request.description() != null && !request.description().isBlank()) {
            purchase.put("description", request.description());
        }

        Map<String, String> experience = Map.of(
                "return_url", approvedRedirect(request.returnUrl()),
                "cancel_url", approvedRedirect(request.cancelUrl()),
                "shipping_preference", "NO_SHIPPING",
                "user_action", "PAY_NOW");
        return Map.of(
                "intent", "CAPTURE",
                "purchase_units", List.of(purchase),
                "payment_source", Map.of("paypal", Map.of("experience_context", experience)));
    }

    private String approvedRedirect(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing PayPal return or cancel URL");
        }

        URI uri = URI.create(value);
        if (uri.getUserInfo() != null || uri.getHost() == null || clientOrigin.getHost() == null
                || !uri.getHost().equalsIgnoreCase(clientOrigin.getHost())
                || !uri.getScheme().equalsIgnoreCase(clientOrigin.getScheme())
                || port(uri) != port(clientOrigin)) {
            throw new IllegalArgumentException("PayPal redirects must point to the configured Client");
        }
        return uri.toASCIIString();
    }

    private static int port(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "https".equals(uri.getScheme().toLowerCase(Locale.ROOT)) ? 443 : 80;
    }

    private String getAccessToken() {
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException("PayPal configuration is incomplete");
        }

        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        JsonNode credentials = paypal.post()
                .uri("/v1/oauth2/token")
                .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);
        return readRequired(credentials, "access_token");
    }

    private static String approvalUrl(JsonNode order) {
        for (JsonNode link : order.path("links")) {
            String rel = link.path("rel").asText();
            if ("payer-action".equals(rel) || "approve".equals(rel)) {
                return readRequired(link, "href");
            }
        }
        throw new IllegalStateException("PayPal did not return an approval link");
    }

    private static boolean captured(JsonNode order) {
        if (order == null || !"COMPLETED".equals(order.path("status").asText())) {
            return false;
        }
        JsonNode purchaseUnits = order.path("purchase_units");
        if (purchaseUnits.size() != 1) {
            return false;
        }
        for (JsonNode payment : purchaseUnits.get(0).path("payments").path("captures")) {
            if ("COMPLETED".equals(payment.path("status").asText())) {
                return true;
            }
        }
        return false;
    }

    private static String readRequired(JsonNode json, String field) {
        if (json == null || !json.path(field).isTextual() || json.path(field).asText().isBlank()) {
            throw new IllegalStateException("Incomplete PayPal response: " + field);
        }
        return json.path(field).asText();
    }

    private static ResponseEntity<Map<String, String>> internalError() {
        return ResponseEntity.internalServerError().body(Map.of("message", "Internal server error"));
    }

    record CreatePayment(BigDecimal price, String description, @JsonProperty("return_url") String returnUrl,
                         @JsonProperty("cancel_url") String cancelUrl) {}
}
