package com.goalguard.backend.repository.content;

import com.goalguard.backend.projection.content.NotificationEventProjection;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.dto.request.content.SearchNotificationRequest;
import com.goalguard.backend.dto.request.content.SearchSentNotificationRequest;
import com.goalguard.backend.base.request.BasePageRequest;
import com.goalguard.backend.base.response.BasePageResponse;
import com.goalguard.backend.dto.response.content.*;
import com.goalguard.backend.auth.AccountPrincipal;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.time.LocalDateTime;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NotificationRecipientRepository {
    private final JdbcTemplate db;
    private static final String FROM = """
         FROM notification_recipients r JOIN notifications n ON n.id=r.notification_id
         WHERE r.user_id=?
        """;
    private static final String FIELDS = """
        SELECT n.id,n.type,n.custom_type_name,n.title,COALESCE(n.summary,LEFT(n.content,120)) AS summary,
               n.reference_type,n.reference_id,r.created_at,r.read_at,
        """;
    private static final RowMapper<NotificationDetailResponse> MAPPER = (rs,i) ->
        new NotificationDetailResponse(rs.getInt("id"), rs.getString("type"), rs.getString("title"),
            rs.getString("summary"), rs.getString("content"), rs.getString("reference_type"),
            rs.getObject("reference_id", Long.class), rs.getObject("created_at", LocalDateTime.class).atOffset(java.time.ZoneOffset.UTC),
            Optional.ofNullable(rs.getObject("read_at", LocalDateTime.class))
                .map(time -> time.atOffset(java.time.ZoneOffset.UTC)).orElse(null), rs.getString("custom_type_name"));

    public void deliver(int id, Collection<Long> users) {
        db.batchUpdate("INSERT INTO notification_recipients(notification_id,user_id,created_at) VALUES (?,?,UTC_TIMESTAMP(6))",
            users, 500, (ps,user) -> { ps.setInt(1,id); ps.setLong(2,user); });
    }

    private static final String ACTIVE = " u.status IN ('active','actived') ";
    private static final String CUSTOMERS = """
         AND u.role='isClient' AND (
             EXISTS (SELECT 1 FROM bookings b JOIN courts c ON c.id=b.court_id
                     WHERE b.user_id=u.id AND c.id_users=:owner)
          OR EXISTS (SELECT 1 FROM orders o JOIN courts c ON c.id=o.court_id
                     WHERE o.user_id=u.id AND c.id_users=:owner))
        """;

    public List<Long> byRole(String role) {
        return db.queryForList("SELECT u.id FROM users u WHERE u.role=? AND " + ACTIVE, Long.class,role);
    }

    public List<Long> byEmail(List<String> emails) {
        return new NamedParameterJdbcTemplate(db).queryForList(
            "SELECT u.id FROM users u WHERE " + ACTIVE + " AND u.email IN (:emails)",
            Map.of("emails",emails), Long.class);
    }

    // Apply the same account scope at lookup and at dispatch, even for manually supplied IDs.
    public List<RecipientOption> audience(AccountPrincipal actor, Set<String> roles, Set<Long> ids, String search) {
        var parameters = new HashMap<String,Object>();
        String sql = "SELECT u.id,u.email FROM users u WHERE " + ACTIVE;
        if (!actor.isAdmin()) {
            sql += CUSTOMERS;
            parameters.put("owner",actor.userId());
        }
        if (search != null) {
            sql += " AND LOCATE(LOWER(:email),LOWER(u.email))>0 ORDER BY u.email,u.id LIMIT 20";
            parameters.put("email",search);
        } else if (!ids.isEmpty()) {
            sql += " AND u.id IN (:ids)";
            parameters.put("ids",ids);
        } else {
            if (roles.isEmpty()) return List.of();
            sql += " AND u.role IN (:roles)";
            parameters.put("roles",roles);
        }
        return new NamedParameterJdbcTemplate(db).query(sql,parameters,
            (rs,i) -> new RecipientOption(rs.getLong(1),rs.getString(2)));
    }

    private static final String SENT_ACCOUNTS = " (n.role IS NULL OR n.role='') ";
    private static final ZoneId VIETNAM_TIME = ZoneId.of("Asia/Ho_Chi_Minh");

    private String sentScope(AccountPrincipal actor, Map<String,Object> params) {
        if (actor.isAdmin()) {
            return "(n.created_by IS NOT NULL OR n.reference_type IS NULL)";
        }
        params.put("owner", actor.userId());
        return "n.created_by=:owner";
    }

    public List<RecipientOption> sentEmailSuggestions(AccountPrincipal actor, String email) {
        var params = new HashMap<String,Object>();
        params.put("email", email);
        String sql = """
            SELECT DISTINCT u.id,u.email FROM notification_recipients r
            JOIN notifications n ON n.id=r.notification_id
            JOIN users u ON u.id=r.user_id
            WHERE
            """ + sentScope(actor, params) + " AND " + SENT_ACCOUNTS + """
             AND LOCATE(LOWER(:email),LOWER(u.email))>0
             ORDER BY u.email,u.id LIMIT 20
            """;
        return new NamedParameterJdbcTemplate(db).query(sql, params,
            (rs, i) -> new RecipientOption(rs.getLong(1), rs.getString(2)));
    }

    public BasePageResponse<SentNotificationResponse> sent(AccountPrincipal actor, SearchSentNotificationRequest filter) {
        var params = new HashMap<String,Object>();
        String where = " FROM notifications n WHERE " + sentScope(actor, params);
        if (filter.getType() != null) {
            where += " AND n.type=:type";
            params.put("type", filter.getType().name());
        }
        if (filter.getAudience() != null) {
            switch (filter.getAudience()) {
                case ACCOUNT -> where += " AND " + SENT_ACCOUNTS +
                    " AND EXISTS (SELECT 1 FROM notification_recipients r WHERE r.notification_id=n.id)";
                case ROLE -> where += " AND n.role IS NOT NULL AND n.role<>''";
                case CLIENT, SELLER, ADMIN -> {
                    String role = switch (filter.getAudience()) {
                        case CLIENT -> "isClient";
                        case SELLER -> "isSeller";
                        case ADMIN -> "isAdmin";
                        default -> throw new IllegalStateException();
                    };
                    where += " AND FIND_IN_SET(:role,n.role)>0";
                    params.put("role", role);
                }
            }
        }
        if (filter.getFromDate() != null) {
            where += " AND n.created_at>=FROM_UNIXTIME(:fromEpoch)";
            params.put("fromEpoch", filter.getFromDate().atStartOfDay(VIETNAM_TIME).toEpochSecond());
        }
        if (filter.getToDate() != null) {
            where += " AND n.created_at<FROM_UNIXTIME(:untilEpoch)";
            params.put("untilEpoch", filter.getToDate().plusDays(1).atStartOfDay(VIETNAM_TIME).toEpochSecond());
        }
        if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
            where += """
                 AND (LOCATE(LOWER(:keyword),LOWER(n.title))>0
                      OR LOCATE(LOWER(:keyword),LOWER(n.content))>0
                      OR (
                """ + SENT_ACCOUNTS + """
                          AND EXISTS (SELECT 1 FROM notification_recipients r JOIN users u ON u.id=r.user_id
                               WHERE r.notification_id=n.id
                                 AND CAST(LOWER(u.email) AS BINARY)=CAST(LOWER(:keyword) AS BINARY))))
                """;
            params.put("keyword", filter.getKeyword().strip());
        }
        var namedDb = new NamedParameterJdbcTemplate(db);
        long total = namedDb.queryForObject("SELECT COUNT(*)" + where, params, Long.class);
        String sql = """
            SELECT n.id,n.title,n.content,n.type,n.role,UNIX_TIMESTAMP(n.created_at) AS sent_epoch,
                   (SELECT COUNT(*) FROM notification_recipients r WHERE r.notification_id=n.id) AS total,n.custom_type_name
            """;
        String order = filter.getSort() == SearchSentNotificationRequest.Sort.OLDEST
            ? " ORDER BY n.created_at ASC,n.id ASC" : " ORDER BY n.created_at DESC,n.id DESC";
        params.put("limit", filter.limit());
        params.put("offset", filter.offset());
        var items = namedDb.query(sql + where + order + " LIMIT :limit OFFSET :offset", params,
            (rs,i) -> new SentNotificationResponse(rs.getInt(1),rs.getString(2),rs.getString(3),
                rs.getString(4),rs.getString(5),Optional.ofNullable(rs.getObject("sent_epoch", Long.class))
                    .map(Instant::ofEpochSecond).orElse(null),rs.getLong(7),rs.getString(8)));
        return new BasePageResponse<>(items, total);
    }

    public boolean canViewSentAccounts(AccountPrincipal actor, int id) {
        var params = new HashMap<String,Object>();
        String where = " FROM notifications n WHERE " + sentScope(actor, params);
        params.put("id", id);
        return Boolean.TRUE.equals(new NamedParameterJdbcTemplate(db).queryForObject(
            "SELECT EXISTS (SELECT 1" + where + " AND n.id=:id AND " + SENT_ACCOUNTS + ")", params, Boolean.class));
    }

    public BasePageResponse<SentRecipientResponse> sentRecipients(int id, BasePageRequest page) {
        String where = " FROM notification_recipients r JOIN users u ON u.id=r.user_id WHERE r.notification_id=?";
        long total = db.queryForObject("SELECT COUNT(*)" + where, Long.class, id);
        var items = db.query("SELECT u.id,u.username,u.email" + where + " ORDER BY u.id LIMIT ? OFFSET ?",
            (rs,i) -> new SentRecipientResponse(rs.getLong(1),rs.getString(2),rs.getString(3)),
            id,page.limit(),page.offset());
        return new BasePageResponse<>(items, total);
    }

    public NotificationListResponse page(long user, SearchNotificationRequest filter) {
        String where = FROM;
        List<Object> args = new ArrayList<>();
        args.add(user);
        if (filter.getRead() != null) where += filter.getRead() ? " AND r.read_at IS NOT NULL" : " AND r.read_at IS NULL";
        if (filter.getType() != null) {
            where += " AND n.type=?";
            args.add(filter.getType().name());
        }
        long total = db.queryForObject("SELECT COUNT(*)" + where, Long.class, args.toArray());
        args.add(filter.limit());
        args.add(filter.offset());
        var items = db.query(FIELDS + " NULL AS content " + where +
            " ORDER BY r.created_at DESC,r.id DESC LIMIT ? OFFSET ?", MAPPER, args.toArray());
        return new NotificationListResponse(items,total,unread(user));
    }

    public long unread(long user) {
        return db.queryForObject("SELECT COUNT(*) FROM notification_recipients WHERE user_id=? AND read_at IS NULL",
            Long.class,user);
    }

    public Optional<NotificationDetailResponse> detail(long user, int id) {
        return db.query(FIELDS + " n.content " + FROM + " AND n.id=?", MAPPER,user,id).stream().findFirst();
    }

    public void read(long user, int id) {
        db.update("UPDATE notification_recipients SET read_at=UTC_TIMESTAMP(6) WHERE user_id=? AND notification_id=? AND read_at IS NULL",user,id);
    }

    public void readAll(long user) {
        db.update("UPDATE notification_recipients SET read_at=UTC_TIMESTAMP(6) WHERE user_id=? AND read_at IS NULL",user);
    }

    private static final RowMapper<NotificationEventProjection> EVENT = (rs,i) -> new NotificationEventProjection(rs.getLong(1),rs.getObject(2,Long.class),
        rs.getObject(3,Long.class),rs.getString(4),rs.getString(5));
    private static final String BOOKING = """
        SELECT b.id,b.user_id,c.id_users,CONCAT(c.name,' · ',DATE_FORMAT(b.booking_date,'%d/%m/%Y'),
          ' · ',LEFT(b.start_time,5),'–',LEFT(b.end_time,5),
          IF(b.status_before_court_cancellation='final','. Lịch đã thanh toán. Vui lòng liên hệ để được hỗ trợ.','')),b.status
        FROM bookings b JOIN courts c ON c.id=b.court_id
        """;

    public Optional<NotificationEventProjection> booking(long id) {
        return db.query(BOOKING + " WHERE b.id=? FOR UPDATE",EVENT,id).stream().findFirst();
    }

    public List<NotificationEventProjection> cancelled(long court) {
        return db.query(BOOKING + " WHERE c.id=? AND b.status='cancelled_by_court'",EVENT,court);
    }

    public List<NotificationEventProjection> reminders(LocalDateTime now, LocalDateTime until) {
        return db.query(BOOKING + """
             WHERE b.booking_date BETWEEN DATE(?) AND DATE(?) AND b.status IN ('approved','final')
             AND c.deleted_at IS NULL AND TIMESTAMP(b.booking_date,b.start_time)>?
             AND TIMESTAMP(b.booking_date,b.start_time)<=?
             AND NOT EXISTS (SELECT 1 FROM notifications n WHERE n.event_key=CONCAT('REMINDER:',b.id))
             ORDER BY b.id LIMIT 200 FOR UPDATE
            """,EVENT,now,until,now,until);
    }

    public Optional<NotificationEventProjection> order(long id) {
        return db.query("""
            SELECT o.id,o.user_id,c.id_users,CONCAT(p.name,' × ',o.quantity,' · ',c.name),o.status
            FROM orders o JOIN courts c ON c.id=o.court_id JOIN products p ON p.id=o.product_id
            WHERE o.id=? FOR UPDATE
            """,EVENT,id).stream().findFirst();
    }

    public Optional<NotificationEventProjection> court(long id) {
        return db.query("SELECT id,NULL,id_users,name,approval_status FROM courts WHERE id=? AND deleted_at IS NULL FOR UPDATE",
            EVENT,id).stream().findFirst();
    }

    public Optional<NotificationEventProjection> courtStatus(long id) {
        return db.query("SELECT id,NULL,id_users,name,status FROM courts WHERE id=? AND deleted_at IS NULL FOR UPDATE",
            EVENT,id).stream().findFirst();
    }

    public List<Long> upcomingCustomers(long courtId, LocalDateTime now) {
        return db.queryForList("""
            SELECT DISTINCT b.user_id FROM bookings b JOIN users u ON u.id=b.user_id
            WHERE b.court_id=? AND b.status IN ('pending','approved','final')
              AND TIMESTAMP(b.booking_date,b.end_time)>? AND u.status IN ('active','actived')
            """, Long.class, courtId, now);
    }

    public Optional<NotificationEventProjection> review(long id) {
        return db.query("""
            SELECT r.id_courts,r.id_customer,c.id_users,
                CONCAT(c.name,' · ',r.rating,' sao'),NULL
            FROM reviews r JOIN courts c ON c.id=r.id_courts WHERE r.id_reviews=?
            """, EVENT, id).stream().findFirst();
    }
}
