package com.goalguard.backend.service.content;

import com.goalguard.backend.dto.request.content.CreateEmailNotificationRequest;
import com.goalguard.backend.dto.request.content.CreateRoleNotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationCreatedResponse;
import com.goalguard.backend.dto.response.content.NotificationResponse;
import com.goalguard.backend.entity.content.NotificationEntity;
import com.goalguard.backend.repository.content.NotificationRepository;
import com.goalguard.backend.dto.request.content.SearchNotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationDetailResponse;
import com.goalguard.backend.dto.response.content.NotificationListResponse;
import com.goalguard.backend.repository.content.NotificationRecipientRepository;
import com.goalguard.backend.enums.NotificationType;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.NotificationError;
import com.goalguard.backend.auth.AppRole;

import java.util.List;
import java.util.Set;
import java.util.LinkedHashSet;

import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.dto.response.content.RecipientOption;
import com.goalguard.backend.dto.response.content.SentNotificationResponse;
import com.goalguard.backend.base.request.BasePageRequest;
import com.goalguard.backend.dto.request.content.SearchSentNotificationRequest;
import com.goalguard.backend.base.response.BasePageResponse;
import com.goalguard.backend.dto.response.content.SentRecipientResponse;

import java.util.Objects;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.scheduling.annotation.Scheduled;

import static com.goalguard.backend.enums.NotificationType.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {
    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository notifications;
    private final ObjectProvider<JavaMailSender> mailProvider;
    private final String from;
    private final NotificationRecipientRepository recipients;
    @Value("${goalguard.notifications.reminder-minutes}")
    private int reminderMinutes;

    public NotificationServiceImpl(NotificationRepository notifications, ObjectProvider<JavaMailSender> mailProvider,
                                   @Value("${GOALGUARD_MAIL_FROM:}") String from, NotificationRecipientRepository recipients) {
        this.recipients = recipients;
        this.notifications = notifications;
        this.mailProvider = mailProvider;
        this.from = from;
    }

    @Override
    public List<NotificationResponse> list() {
        return notifications.findAllByCreatedByIsNotNullOrReferenceTypeIsNullOrderByIdDesc().stream().map(NotificationServiceImpl::toResponse).toList();
    }

    @Override
    public List<NotificationResponse> byRole(String role) {
        return notifications.findByRoleOrderByIdDesc(role).stream().map(NotificationServiceImpl::toResponse).toList();
    }

    @Override
    public List<RecipientOption> search(AccountPrincipal actor, String email) {
        String term = email.strip();
        if (term.length() < 2 || term.length() > 255) return List.of();
        return recipients.audience(actor, Set.of(), Set.of(), term);
    }

    @Override
    @Transactional(readOnly = true)
    public BasePageResponse<SentNotificationResponse> sent(AccountPrincipal actor, SearchSentNotificationRequest filter) {
        if (filter.getFromDate() != null && filter.getToDate() != null && filter.getFromDate().isAfter(filter.getToDate())) {
            throw new AppException(NotificationError.INVALID_DATE_RANGE);
        }
        return recipients.sent(actor, filter);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecipientOption> sentEmailSuggestions(AccountPrincipal actor, String email) {
        String term = email.strip();
        if (term.length() < 2 || term.length() > 255) return List.of();
        return recipients.sentEmailSuggestions(actor, term);
    }

    @Override
    @Transactional(readOnly = true)
    public BasePageResponse<SentRecipientResponse> sentRecipients(AccountPrincipal actor, int id, BasePageRequest page) {
        if (!recipients.canViewSentAccounts(actor, id)) {
            throw new AppException(NotificationError.NOTIFICATION_NOT_FOUND);
        }
        return recipients.sentRecipients(id, page);
    }

    @Override
    public NotificationCreatedResponse create(CreateRoleNotificationRequest body, AccountPrincipal actor) {
        var roles = new LinkedHashSet<String>();
        if (body.role() != null) roles.add(body.role());
        if (body.roles() != null) roles.addAll(body.roles());
        Set<Long> ids = body.userIds() == null ? Set.of() : new LinkedHashSet<>(body.userIds());
        if (roles.isEmpty() == ids.isEmpty()) throw new AppException(NotificationError.INVALID_RECIPIENTS);
        if (roles.stream().anyMatch(role -> AppRole.fromCode(role).isEmpty())) {
            throw new AppException(NotificationError.INVALID_NOTIFICATION_ROLE);
        }
        var type = body.type() == null ? SYSTEM : NotificationType.valueOf(body.type());
        if (!actor.isAdmin() && (type == SYSTEM || roles.stream().anyMatch(role -> !"isClient".equals(role)))) {
            throw new AppException(CommonError.FORBIDDEN);
        }
        String customTypeName = body.customTypeName() == null ? null : body.customTypeName().strip();
        if (type == CUSTOM_NOTI ? customTypeName == null || customTypeName.isBlank() : customTypeName != null) {
            throw new AppException(NotificationError.INVALID_CUSTOM_TYPE);
        }
        var targets = recipients.audience(actor, roles, ids, null);
        if (!ids.isEmpty() && targets.size() != ids.size()) {
            throw new AppException(NotificationError.INVALID_RECIPIENTS);
        }
        if (targets.isEmpty()) throw new AppException(NotificationError.NO_ACTIVE_RECIPIENTS);
        String role = roles.isEmpty() ? null : String.join(",", roles);
        var users = targets.stream().map(RecipientOption::id).toList();
        publish(type, body.title(), body.content(), role, null, null, actor.userId(), null, users, customTypeName);
        if (actor.isAdmin()) {
            afterCommit(body.title(), body.content(), targets.stream().map(RecipientOption::email).distinct().toList());
        }
        return success(users.size());
    }

    @Override
    public NotificationCreatedResponse createByEmail(CreateEmailNotificationRequest body, long actor) {
        var emails = body.emails().stream().map(e -> e.toLowerCase(java.util.Locale.ROOT)).distinct().toList();
        var users = recipients.byEmail(emails);
        if (users.size() != emails.size()) throw new AppException(NotificationError.INVALID_RECIPIENTS);
        publish(SYSTEM, body.title(), body.content(), null, null, null, actor, null, users);
        afterCommit(body.title(), body.content(), emails);
        return success(users.size());
    }

    private void afterCommit(String title, String content, List<String> emails) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                send(title, content, emails);
            }
        });
    }

    private void publish(NotificationType type, String title, String content, String role, String ref, Long id,
                         Long actor, String key, List<Long> users) {
        publish(type, title, content, role, ref, id, actor, key, users, null);
    }

    private void publish(NotificationType type, String title, String content, String role, String ref, Long id,
                         Long actor, String key, List<Long> users, String customTypeName) {
        if (key != null && notifications.existsByEventKey(key)) return;
        if (users.isEmpty() && actor == null) return;
        var notification = new NotificationEntity(type.name(), title, content, role, ref, id, actor, key);
        notification.setCustomTypeName(customTypeName);
        var saved = notifications.saveAndFlush(notification);
        if (!users.isEmpty()) recipients.deliver(saved.getId(), users);
    }

    private void personal(NotificationType type, String title, String label, String ref, long id, Long user, String key) {
        if (user != null) publish(type, title, title + ". " + label, null, ref, id, null, key, List.of(user));
    }

    @Override
    public NotificationListResponse inbox(long user, SearchNotificationRequest request) {
        return recipients.page(user, request);
    }

    @Override
    public NotificationDetailResponse detail(long user, int id) {
        return recipients.detail(user, id).orElseThrow(() -> new AppException(NotificationError.NOTIFICATION_NOT_FOUND));
    }

    @Override
    public long unread(long user) {
        return recipients.unread(user);
    }

    @Override
    public void read(long user, int id) {
        detail(user, id);
        recipients.read(user, id);
    }

    @Override
    public void readAll(long user) {
        recipients.readAll(user);
    }

    // Read the locked original state before a transition, including destructive rejection.
    @Override
    public void booking(long id, String status) {
        recipients.booking(id).ifPresent(row -> {
            if (Objects.equals(row.status(), status) || "cancelled_by_court".equals(row.status()) || "cancelled_by_customer".equals(row.status()))
                return;
            String prefix = "Lịch #" + id;
            switch (status) {
                case "created" ->
                        personal(BOOKING_CREATED, "Có lịch đặt sân mới #" + id, row.label(), "BOOKING", id, row.owner(), null);
                case "approved" ->
                        personal(BOOKING_CONFIRMED, prefix + " đã được xác nhận", row.label(), "BOOKING", id, row.customer(), null);
                case "rejected" ->
                        personal(BOOKING_REJECTED, prefix + " đã bị từ chối", row.label(), "BOOKING", id, row.customer(), null);
                case "final" -> payment(id, true);
            }
        });
    }

    @Override
    public void cancelled(long court) {
        for (var row : recipients.cancelled(court)) {
            personal(BOOKING_CANCELLED, "Lịch #" + row.id() + " đã bị hủy", "Sân ngừng hoạt động. " + row.label(),
                    "BOOKING", row.id(), row.customer(), "COURT_CANCEL:" + row.id());
        }
    }

    @Override
    public void order(long id, String status) {
        recipients.order(id).ifPresent(row -> {
            if (Objects.equals(row.status(), status)) return;
            if ("created".equals(status)) {
                personal(ORDER_CREATED, "Có đơn dịch vụ mới #" + id, row.label(), "ORDER", id, row.owner(), null);
            } else if ("final".equals(status)) {
                payment(id, false);
            } else {
                String text = switch (status) {
                    case "approved" -> "đã được xác nhận";
                    case "rejected" -> "đã bị từ chối";
                    default -> "đang chờ xác nhận";
                };
                personal(ORDER_STATUS_CHANGED, "Đơn dịch vụ #" + id + " " + text, row.label(), "ORDER", id, row.customer(), null);
            }
        });
    }

    @Override
    public void payment(long id, boolean booking) {
        String ref = booking ? "BOOKING" : "ORDER";
        (booking ? recipients.booking(id) : recipients.order(id)).ifPresent(row ->
                personal(PAYMENT_SUCCESS, "Thanh toán thành công " + (booking ? "lịch #" : "đơn #") + id,
                        row.label(), ref, id, row.customer(), "PAID:" + ref + ":" + id));
    }

    @Override
    public void bookingCancelledByCustomer(long id) {
        recipients.booking(id).filter(row -> "cancelled_by_customer".equals(row.status())).ifPresent(row -> {
            var users = new LinkedHashSet<Long>();
            if (row.customer() != null) users.add(row.customer());
            if (row.owner() != null) users.add(row.owner());
            publish(BOOKING_CANCELLED_BY_CUSTOMER, "Khách hàng đã hủy lịch #" + id,
                    "Lịch đặt sân đã được khách hàng hủy. " + row.label(), null, "BOOKING", id, null,
                    "CUSTOMER_CANCEL:" + id, List.copyOf(users));
        });
    }

    @Override
    public void paymentFailed(long id, boolean booking, String verifiedAttemptReference) {
        paymentNotice(PAYMENT_FAILED, "Thanh toán thất bại", id, booking, verifiedAttemptReference);
    }

    @Override
    public void refundSucceeded(long id, boolean booking, String verifiedRefundReference) {
        paymentNotice(REFUND_SUCCESS, "Hoàn tiền thành công", id, booking, verifiedRefundReference);
    }

    private void paymentNotice(NotificationType type, String title, long id, boolean booking, String verifiedReference) {
        if (verifiedReference == null || verifiedReference.isBlank()) return;
        String ref = booking ? "BOOKING" : "ORDER";
        String key = type.name() + ":" + ref + ":" + id + ":" +
                java.util.UUID.nameUUIDFromBytes(verifiedReference.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        (booking ? recipients.booking(id) : recipients.order(id)).ifPresent(row ->
                personal(type, title + " " + (booking ? "lịch #" : "đơn #") + id, row.label(), ref, id, row.customer(), key));
    }

    // Called under the court update transaction before the status changes.
    @Override
    public void courtSuspended(long id) {
        recipients.courtStatus(id).filter(row -> !"inactive".equals(row.status())).ifPresent(row -> {
            var users = new LinkedHashSet<>(recipients.upcomingCustomers(id, LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))));
            if (row.owner() != null) users.add(row.owner());
            publish(COURT_SUSPENDED, "Sân tạm ngừng hoạt động",
                    row.label() + " tạm ngừng nhận lịch mới. Vui lòng liên hệ chủ sân để xác nhận các lịch đã đặt.",
                    null, "COURT", id, null, null, List.copyOf(users));
        });
    }

    @Override
    public void reviewCreated(long id) {
        recipients.review(id).ifPresent(row ->
                personal(REVIEW_CREATED, "Sân có đánh giá mới", row.label(), "COURT", row.id(), row.owner(), "REVIEW:" + id));
    }

    @Override
    public void tournamentPendingApproval(long id, String name) {
        publish(TOURNAMENT_PENDING_APPROVAL, "Có giải đấu mới chờ duyệt", name, null, "TOURNAMENT", id,
                null, "TOURNAMENT_PENDING:" + id, recipients.byRole("isAdmin"));
    }

    @Override
    public void court(long id, String approval) {
        recipients.court(id).ifPresent(row -> {
            if ("created".equals(approval)) {
                publish(COURT_PENDING_APPROVAL, "Có sân mới chờ duyệt", row.label(), null, "COURT", id, null, null, recipients.byRole("isAdmin"));
            } else if (!Objects.equals(row.status(), approval)) {
                boolean ok = "approved".equals(approval);
                personal(ok ? COURT_APPROVED : COURT_REJECTED, ok ? "Sân đã được duyệt" : "Sân chưa được duyệt",
                        row.label(), "COURT", id, row.owner(), null);
            }
        });
    }

    @Override
    public void tournament(long id, Integer owner, String name, String status) {
        if (owner != null)
            personal(TOURNAMENT, "approved".equals(status) ? "Giải đấu đã được duyệt" : "Giải đấu chưa được duyệt",
                    name, "TOURNAMENT", id, owner.longValue(), null);
    }

    @Scheduled(fixedDelayString = "${goalguard.notifications.poll-ms}")
    public void reminders() {
        var now = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        for (var row : recipients.reminders(now, now.plusMinutes(reminderMinutes))) {
            personal(BOOKING_REMINDER, "Sắp đến giờ chơi · Lịch #" + row.id(), row.label(),
                    "BOOKING", row.id(), row.customer(), "REMINDER:" + row.id());
        }
    }

    private void send(String title, String content, List<String> recipients) {
        JavaMailSender sender = mailProvider.getIfAvailable();
        if (sender == null || from.isBlank()) {
            if (!recipients.isEmpty()) {
                LOG.warn("SMTP is unavailable for notification delivery");
            }
            return;
        }

        for (String recipient : recipients) {
            if (recipient == null || recipient.isBlank()) {
                continue;
            }

            var mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(recipient);
            mail.setSubject(title);
            mail.setText(content);
            try {
                sender.send(mail);
            } catch (MailException exception) {
                LOG.warn("Notification delivery failed ({})", exception.getClass().getSimpleName());
            }
        }
    }

    private NotificationCreatedResponse success(int count) {
        return new NotificationCreatedResponse("Đã tạo thông báo", true, count);
    }

    private static NotificationResponse toResponse(NotificationEntity notification) {
        return new NotificationResponse(notification.getId(), notification.getTitle(), notification.getContent(),
                notification.getCreatedAt(), notification.getUpdatedAt(), notification.getRole());
    }
}
