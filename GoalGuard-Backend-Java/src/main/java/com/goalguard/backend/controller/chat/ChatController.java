package com.goalguard.backend.controller.chat;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.exception.error.UserError;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.AuthenticationError;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.ChatError;
import com.goalguard.backend.config.ApiRoutes;
import jakarta.validation.Valid;

import static com.goalguard.backend.base.response.BaseResponse.success;

import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.dto.request.chat.ChatRequests.ClearHistoryRequest;
import com.goalguard.backend.dto.request.chat.ChatRequests.SendRequest;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatReply;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.History;
import com.goalguard.backend.dto.response.chat.ChatResponses.LoginRequired;
import com.goalguard.backend.dto.response.chat.ChatResponses.RateLimit;
import com.goalguard.backend.service.chat.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class ChatController {
    private static final Logger LOG = LoggerFactory.getLogger(ChatController.class);
    private static final Pattern SESSION_ID = Pattern.compile("[a-zA-Z0-9_-]{10,128}");
    private final ChatService service;
    private final LegacyToken tokens;

    @PostMapping(ApiRoutes.CHAT_SEND)
    BaseResponse<?> send(@Valid @RequestBody SendRequest body,
                     @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                     HttpServletRequest request) {
        if (!service.isConfigured()) {
            throw new AppException(ChatError.CHAT_UNAVAILABLE);
        }
        long userId = resolveUser(authorization);
        if (body.userId() != null) {
            verifyUser(userId, body.userId());
        }
        if (!validSession(body.sessionId(), userId)) {
            throw new AppException(ChatError.INVALID_SESSION);
        }
        String rateKey = userId == 0 ? "guest:" + request.getRemoteAddr() : "user:" + userId;
        ChatService.RateResult rate = service.checkRate(rateKey);
        if (rate.retryAfter() > 0) {
            throw new AppException(ChatError.RATE_LIMITED, new RateLimit(rate.retryAfter()));
        }

        ChatReply reply = service.send(userId, body.sessionId(),
            body.message(), rate.remaining());
        if (reply == null) {
            throw new AppException(UserError.USER_NOT_FOUND);
        }
        return success("Gửi tin nhắn thành công", reply);
    }

    @PostMapping(ApiRoutes.CHAT_CLEAR_HISTORY)
    BaseResponse<?> clearHistory(@Valid @RequestBody ClearHistoryRequest body,
                             @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                             String authorization) {
        long userId = resolveUser(authorization);
        if (!validSession(body.sessionId(), userId)) {
            throw new AppException(ChatError.INVALID_SESSION);
        }
        service.clear(userId, body.sessionId());
        return success("Xóa lịch sử trò chuyện thành công", null);
    }

    @GetMapping(ApiRoutes.CHAT_HISTORY)
    BaseResponse<?> history(@RequestParam(required = false) String sessionId,
                        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                        String authorization) {
        long userId = resolveUser(authorization);
        if (!validSession(sessionId, userId)) {
            throw new AppException(ChatError.INVALID_SESSION);
        }
        List<ChatTurn> messages = service.history(userId, sessionId);
        return success("Lấy lịch sử thành công", new History(sessionId, messages.size(), messages));
    }

    @GetMapping(ApiRoutes.CHAT_USER_INSIGHT)
    BaseResponse<?> userInsight(@RequestParam(required = false) Long userId,
                            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                            String authorization) {
        long verifiedUserId = resolveUser(authorization);
        verifyUser(verifiedUserId, userId);
        return success("Lấy user insight thành công", service.insight(verifiedUserId));
    }

    @GetMapping(ApiRoutes.CHAT_RECOMMENDED_COURTS)
    BaseResponse<?> recommendedCourts(@RequestParam(required = false) Long userId,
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

    @GetMapping(ApiRoutes.CHAT_CACHE_STATS)
    BaseResponse<?> cacheStats(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                           String authorization) {
        long verifiedUserId = resolveUser(authorization);
        verifyUser(verifiedUserId, null);
        if (!service.isAdministrator(verifiedUserId)) {
            throw new AppException(CommonError.FORBIDDEN);
        }
        return success("Cache stats retrieved", service.stats());
    }

    private long resolveUser(String authorization) {
        if (authorization == null || authorization.isBlank() || "null".equalsIgnoreCase(authorization.trim())) {
            return 0;
        }
        try {
            long userId = tokens.parse(authorization).userId();
            if (!service.isEnabledAccount(userId)) {
                throw new AppException(CommonError.FORBIDDEN);
            }
            return userId;
        } catch (IllegalArgumentException ex) {
            throw new AppException(AuthenticationError.UNAUTHENTICATED, new LoginRequired(true));
        } catch (IllegalStateException ex) {
            LOG.error("Chatbot authentication is unavailable");
            throw new AppException(ChatError.CHAT_UNAVAILABLE);
        }
    }

    private void verifyUser(long verifiedUserId, Long requestedUserId) {
        if (verifiedUserId == 0) {
            throw new AppException(AuthenticationError.UNAUTHENTICATED, new LoginRequired(true));
        }
        if (requestedUserId != null && verifiedUserId != requestedUserId) {
            throw new AppException(CommonError.FORBIDDEN);
        }
    }

    private boolean validSession(String sessionId, long userId) {
        return sessionId != null && SESSION_ID.matcher(sessionId).matches() &&
            (userId > 0 || sessionId.length() >= 20);
    }
}
