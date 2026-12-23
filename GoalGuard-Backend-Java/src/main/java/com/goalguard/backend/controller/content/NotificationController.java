package com.goalguard.backend.controller.content;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.content.CreateEmailNotificationRequest;
import com.goalguard.backend.dto.request.content.CreateRoleNotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationCreatedResponse;
import com.goalguard.backend.dto.response.content.NotificationResponse;
import com.goalguard.backend.service.content.NotificationService;
import jakarta.validation.Valid;
import com.goalguard.backend.dto.request.content.SearchNotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationDetailResponse;
import com.goalguard.backend.dto.response.content.NotificationListResponse;
import com.goalguard.backend.auth.AccountPrincipal;
import java.util.List;
import com.goalguard.backend.dto.response.content.RecipientOption;
import com.goalguard.backend.dto.response.content.SentNotificationResponse;
import com.goalguard.backend.base.request.BasePageRequest;
import com.goalguard.backend.dto.request.content.SearchSentNotificationRequest;
import com.goalguard.backend.base.response.BasePageResponse;
import com.goalguard.backend.dto.response.content.SentRecipientResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notifications;

    @GetMapping(ApiRoutes.INBOX)
    BaseResponse<NotificationListResponse> inbox(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor, @Valid @ModelAttribute SearchNotificationRequest filter) {
        return BaseResponse.success(notifications.inbox(actor.userId(), filter));
    }

    @GetMapping(ApiRoutes.NOTICE_COUNT)
    BaseResponse<Long> unread(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor) {
        return BaseResponse.success(notifications.unread(actor.userId()));
    }

    @GetMapping(ApiRoutes.NOTICE_DETAIL)
    BaseResponse<NotificationDetailResponse> detail(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor, @PathVariable int id) {
        return BaseResponse.success(notifications.detail(actor.userId(), id));
    }

    @PatchMapping(ApiRoutes.NOTICE_READ)
    BaseResponse<Void> read(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor, @PathVariable int id) {
        notifications.read(actor.userId(), id);
        return BaseResponse.success(null);
    }

    @PatchMapping(ApiRoutes.NOTICE_READ_ALL)
    BaseResponse<Void> readAll(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor) {
        notifications.readAll(actor.userId());
        return BaseResponse.success(null);
    }

    @GetMapping(ApiRoutes.NOTIFICATION_RECIPIENTS)
    BaseResponse<List<RecipientOption>> search(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor,
                                 @RequestParam String email) {
        return BaseResponse.success(notifications.search(actor, email));
    }

    @GetMapping(ApiRoutes.NOTIFICATION_SENT)
    BaseResponse<BasePageResponse<SentNotificationResponse>> sent(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor,
                                                @Valid @ModelAttribute SearchSentNotificationRequest filter) {
        return BaseResponse.success(notifications.sent(actor, filter));
    }

    @GetMapping(ApiRoutes.NOTIFICATION_SENT_EMAILS)
    BaseResponse<List<RecipientOption>> sentEmailSuggestions(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor,
                                               @RequestParam String email) {
        return BaseResponse.success(notifications.sentEmailSuggestions(actor, email));
    }

    @GetMapping(ApiRoutes.NOTIFICATION_SENT_RECIPIENTS)
    BaseResponse<BasePageResponse<SentRecipientResponse>> sentRecipients(@RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor,
                                                       @PathVariable int id,
                                                       @Valid @ModelAttribute BasePageRequest page) {
        return BaseResponse.success(notifications.sentRecipients(actor, id, page));
    }

    @GetMapping(ApiRoutes.NOTIFICATION_LIST)
    BaseResponse<List<NotificationResponse>> list() {
        return BaseResponse.success(notifications.list());
    }

    @GetMapping(ApiRoutes.NOTIFICATION_BY_ROLE)
    BaseResponse<List<NotificationResponse>> byRole(@PathVariable String role) {
        return BaseResponse.success(notifications.byRole(role));
    }

    @PostMapping({ApiRoutes.NOTIFICATION_CREATE, ApiRoutes.AUTH_NOTIFY})
    @ResponseStatus(HttpStatus.CREATED)
    BaseResponse<NotificationCreatedResponse> create(@Valid @RequestBody CreateRoleNotificationRequest body, @RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor) {
        return BaseResponse.success(notifications.create(body, actor));
    }

    @PostMapping(ApiRoutes.NOTIFICATION_CREATE_BY_EMAIL)
    @ResponseStatus(HttpStatus.CREATED)
    BaseResponse<NotificationCreatedResponse> createByEmail(@Valid @RequestBody CreateEmailNotificationRequest body, @RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor) {
        return BaseResponse.success(notifications.createByEmail(body, actor.userId()));
    }
}
