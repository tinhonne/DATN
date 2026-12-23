package com.goalguard.backend.service.content;

import com.goalguard.backend.dto.request.content.CreateEmailNotificationRequest;
import com.goalguard.backend.dto.request.content.CreateRoleNotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationCreatedResponse;
import com.goalguard.backend.dto.response.content.NotificationResponse;
import com.goalguard.backend.dto.request.content.SearchNotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationDetailResponse;
import com.goalguard.backend.dto.response.content.NotificationListResponse;
import java.util.List;
import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.dto.response.content.RecipientOption;
import com.goalguard.backend.dto.response.content.SentNotificationResponse;
import com.goalguard.backend.base.request.BasePageRequest;
import com.goalguard.backend.dto.request.content.SearchSentNotificationRequest;
import com.goalguard.backend.base.response.BasePageResponse;
import com.goalguard.backend.dto.response.content.SentRecipientResponse;

public interface NotificationService {
    NotificationListResponse inbox(long user, SearchNotificationRequest request);
    NotificationDetailResponse detail(long user, int id);
    long unread(long user);
    void read(long user, int id);
    void readAll(long user);
    void booking(long id, String status);
    void order(long id, String status);
    void court(long id, String approval);
    void cancelled(long court);
    void payment(long id, boolean booking);
    void bookingCancelledByCustomer(long id);
    void paymentFailed(long id, boolean booking, String verifiedAttemptReference);
    // Call only after the payment provider confirms a successful refund.
    void refundSucceeded(long id, boolean booking, String verifiedRefundReference);
    void courtSuspended(long id);
    void reviewCreated(long id);
    void tournamentPendingApproval(long id, String name);
    void tournament(long id, Integer owner, String name, String status);

    List<NotificationResponse> list();

    List<NotificationResponse> byRole(String role);

    List<RecipientOption> search(AccountPrincipal actor, String email);
    BasePageResponse<SentNotificationResponse> sent(AccountPrincipal actor, SearchSentNotificationRequest filter);
    List<RecipientOption> sentEmailSuggestions(AccountPrincipal actor, String email);
    BasePageResponse<SentRecipientResponse> sentRecipients(AccountPrincipal actor, int id, BasePageRequest page);
    NotificationCreatedResponse create(CreateRoleNotificationRequest body, AccountPrincipal actor);

    NotificationCreatedResponse createByEmail(CreateEmailNotificationRequest body, long actor);
}
