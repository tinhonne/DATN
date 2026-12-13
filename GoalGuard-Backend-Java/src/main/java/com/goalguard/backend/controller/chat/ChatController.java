package com.goalguard.backend.controller.chat;

import static com.goalguard.backend.dto.response.chat.ChatResponses.Response.failure;
import static com.goalguard.backend.dto.response.chat.ChatResponses.Response.success;

import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.dto.request.chat.ChatRequests.ClearHistoryRequest;
import com.goalguard.backend.dto.request.chat.ChatRequests.SendRequest;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatReply;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.History;
import com.goalguard.backend.dto.response.chat.ChatResponses.LoginRequired;
import com.goalguard.backend.dto.response.chat.ChatResponses.RateLimit;
import com.goalguard.backend.dto.response.chat.ChatResponses.Response;
import com.goalguard.backend.service.chat.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chatbot")
class ChatController {
    private static final Logger LOG = LoggerFactory.getLogger(ChatController.class);
    private static final Pattern SESSION_ID = Pattern.compile("[a-zA-Z0-9_-]{10,128}");
    private static final int MAX_MESSAGE_LENGTH = 2_000;
    private final ChatService service;
    private final LegacyToken tokens;

    ChatController(ChatService service, LegacyToken tokens) {
        this.service = service;
        this.tokens = tokens;
    }

    @PostMapping("/send")
    Response<?> send(@RequestBody SendRequest body,
                     @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                     HttpServletRequest request) {
        if (body.message() == null || body.message().isBlank()) {
            return failure("Vui lòng nhập tin nhắn");
        }
        if (body.message().length() > MAX_MESSAGE_LENGTH) {
            return failure("Tin nhắn vượt quá 2000 ký tự");
        }
        if (!service.isConfigured()) {
            return failure("Chưa cấu hình API Key Gemini");
        }
        long userId = resolveUser(authorization);
        if (body.userId() != null) {
            verifyUser(userId, body.userId());
        }
        if (!validSession(body.sessionId(), userId)) {
            return failure(sessionError(body.sessionId()));
        }
        String rateKey = userId == 0 ? "guest:" + request.getRemoteAddr() : "user:" + userId;
        ChatService.RateResult rate = service.checkRate(rateKey);
        if (rate.retryAfter() > 0) {
            return new Response<>(false,
                "Bạn đã gửi quá nhiều tin nhắn. Vui lòng chờ " + rate.retryAfter() + " giây.",
                new RateLimit(rate.retryAfter()));
        }

        ChatReply reply = service.send(userId, body.sessionId(),
            body.message(), rate.remaining());
        return reply == null ? failure("Người dùng không tồn tại trong hệ thống") :
            success("Gửi tin nhắn thành công", reply);
    }

    @PostMapping("/clear-history")
    Response<?> clearHistory(@RequestBody ClearHistoryRequest body,
                             @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                             String authorization) {
        long userId = resolveUser(authorization);
        if (!validSession(body.sessionId(), userId)) {
            return failure(sessionError(body.sessionId()));
        }
        service.clear(userId, body.sessionId());
        return success("Xóa lịch sử trò chuyện thành công", null);
    }

    @GetMapping("/history")
    Response<?> history(@RequestParam(required = false) String sessionId,
                        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                        String authorization) {
        long userId = resolveUser(authorization);
        if (!validSession(sessionId, userId)) {
            return failure(sessionError(sessionId));
        }
        List<ChatTurn> messages = service.history(userId, sessionId);
        return success("Lấy lịch sử thành công", new History(sessionId, messages.size(), messages));
    }

    @GetMapping("/user-insight")
    Response<?> userInsight(@RequestParam(required = false) Long userId,
                            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                            String authorization) {
        long verifiedUserId = resolveUser(authorization);
        verifyUser(verifiedUserId, userId);
        return success("Lấy user insight thành công", service.insight(verifiedUserId));
    }

    @GetMapping("/recommended-courts")
    Response<?> recommendedCourts(@RequestParam(required = false) Long userId,
                                  @RequestParam(defaultValue = "5") int limit,
                                  @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                                  String authorization) {
        long verifiedUserId = resolveUser(authorization);
        verifyUser(verifiedUserId, userId);
        int boundedLimit = limit == 0 ? ChatService.DEFAULT_LIMIT : Math.min(100, Math.max(1, limit));
        ChatService.Recommendations recommendations = service.recommendations(verifiedUserId, boundedLimit);
        String message = recommendations.cached() ? "Lấy sân gợi ý thành công (từ cache)" :
            "Lấy sân gợi ý thành công";
        return success(message, recommendations.courts());
    }

    @GetMapping("/cache-stats")
    Response<?> cacheStats(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                           String authorization) {
        long verifiedUserId = resolveUser(authorization);
        verifyUser(verifiedUserId, null);
        if (!service.isAdministrator(verifiedUserId)) {
            throw new AccessError(HttpStatus.FORBIDDEN, "Bạn không có quyền xem thống kê bộ nhớ đệm");
        }
        return success("Cache stats retrieved", service.stats());
    }

    @ExceptionHandler(AccessError.class)
    ResponseEntity<Response<?>> accessError(AccessError error) {
        Response<?> body = error.status == HttpStatus.UNAUTHORIZED
            ? new Response<>(false, error.getMessage(), new LoginRequired(true))
            : failure(error.getMessage());
        return ResponseEntity.status(error.status).body(body);
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    Response<?> databaseError() {
        LOG.warn("Chatbot request unavailable due to a database error");
        return failure("Lỗi truy cập dữ liệu. Vui lòng thử lại sau.");
    }

    private long resolveUser(String authorization) {
        if (authorization == null || authorization.isBlank() || "null".equalsIgnoreCase(authorization.trim())) {
            return 0;
        }
        try {
            return tokens.parse(authorization).userId();
        } catch (IllegalArgumentException ex) {
            throw new AccessError(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        } catch (IllegalStateException ex) {
            LOG.error("Chatbot authentication is unavailable");
            throw new AccessError(HttpStatus.SERVICE_UNAVAILABLE, "Xác thực tạm thời không khả dụng");
        }
    }

    private void verifyUser(long verifiedUserId, Long requestedUserId) {
        if (verifiedUserId == 0) {
            throw new AccessError(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập để có tư vấn cá nhân hóa");
        }
        if (requestedUserId != null && verifiedUserId != requestedUserId) {
            throw new AccessError(HttpStatus.FORBIDDEN, "Bạn không có quyền xem thông tin của tài khoản này");
        }
    }

    private boolean validSession(String sessionId, long userId) {
        return sessionId != null && SESSION_ID.matcher(sessionId).matches() &&
            (userId > 0 || sessionId.length() >= 20);
    }

    private String sessionError(String sessionId) {
        return sessionId == null || sessionId.isBlank() ? "Thiếu sessionId" : "sessionId không hợp lệ";
    }

    private static final class AccessError extends RuntimeException {
        private final HttpStatus status;

        private AccessError(HttpStatus status, String message) {
            super(message);
            this.status = status;
        }
    }
}
