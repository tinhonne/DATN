package com.goalguard.backend.repository.chat;

import com.goalguard.backend.dto.response.chat.ChatCourtCard;
import com.goalguard.backend.dto.response.chat.ChatCourtCatalog.SportCategory;
import com.goalguard.backend.dto.response.chat.ChatCourtCatalog.AreaCategory;
import com.goalguard.backend.dto.request.chat.CourtAdviceCriteria;
import com.goalguard.backend.dto.response.chat.UserInsight;
import com.goalguard.backend.projection.chat.CourtAdviceProjection;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatToolRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private static final String PUBLIC_COURTS = """
        c.deleted_at IS NULL AND c.status='active' AND c.approval_status='approved'
        AND a.status='active' AND f.status='active' AND c.price IS NOT NULL
        """;

    public List<SportCategory> courtCategories() {
        return jdbc.query("""
            SELECT f.type AS sport, COUNT(c.id) AS court_count
            FROM courts c
            JOIN areas a ON a.id=c.id_areas
            JOIN field_types f ON f.id=c.id_field_types
            WHERE
            """ + PUBLIC_COURTS + """
            GROUP BY f.type ORDER BY f.type
            """, Map.of(), (rs,n) -> new SportCategory(rs.getString("sport"),rs.getLong("court_count")));
    }

    public List<AreaCategory> courtAreas() {
        return jdbc.query("""
            SELECT a.id, a.name AS area, COUNT(c.id) AS court_count
            FROM courts c
            JOIN areas a ON a.id=c.id_areas
            JOIN field_types f ON f.id=c.id_field_types
            WHERE
            """ + PUBLIC_COURTS + """
            GROUP BY a.id,a.name ORDER BY a.name,a.id
            """, Map.of(), (rs,n) -> new AreaCategory(rs.getLong("id"),rs.getString("area"),rs.getLong("court_count")));
    }

    public List<ChatCourtCard> searchCourts(String sport, String area, String name, Long courtId,
            BigDecimal maxPrice, LocalDate date, LocalTime start, LocalTime end, int limit) {
        var criteria=new CourtAdviceCriteria(sport,area,name,null,courtId==null?List.of():List.of(courtId),maxPrice,null,null,null,date,start,end);
        return findCourts(criteria,null,limit).stream().map(CourtAdviceProjection::court).toList();
    }

    public List<CourtAdviceProjection> adviseCourts(CourtAdviceCriteria criteria, UserInsight insight, int limit) {
        return findCourts(criteria,insight,limit);
    }

    private List<CourtAdviceProjection> findCourts(CourtAdviceCriteria criteria, UserInsight insight, int limit) {
        String sport=criteria.sport(), area=criteria.area(), name=criteria.name();
        BigDecimal maxPrice=criteria.maxHourlyPrice();
        LocalDate date=criteria.date(); LocalTime start=criteria.startTime(), end=criteria.endTime();
        var p = new MapSqlParameterSource("limit", limit);
        StringBuilder sql = new StringBuilder("""
            SELECT c.id, c.name, a.name AS area, f.type AS sport, c.price, c.image,
                   c.id_areas, c.id_field_types, c.description,
                   COALESCE(ROUND(AVG(r.rating),2),0) AS avg_rating, COUNT(r.id_reviews) AS review_count
            FROM courts c
            JOIN areas a ON a.id=c.id_areas
            JOIN field_types f ON f.id=c.id_field_types
            LEFT JOIN reviews r ON r.id_courts=c.id
            WHERE
            """ + PUBLIC_COURTS);
        if (sport != null && !sport.isBlank()) { sql.append(" AND f.type LIKE :sport"); p.addValue("sport", like(sport)); }
        if (area != null && !area.isBlank()) { sql.append(" AND a.name LIKE :area"); p.addValue("area", like(area)); }
        if (name != null && !name.isBlank()) { sql.append(" AND c.name LIKE :name"); p.addValue("name", like(name)); }
        if (criteria.courtIds()!=null && !criteria.courtIds().isEmpty()) { sql.append(" AND c.id IN (:courtIds)"); p.addValue("courtIds",criteria.courtIds()); }
        if (criteria.landmark()!=null && !criteria.landmark().isBlank()) {
            sql.append(" AND (c.name LIKE :landmark OR c.description LIKE :landmark)"); p.addValue("landmark",like(criteria.landmark()));
        }
        if (maxPrice != null) { sql.append(" AND c.price <= :price"); p.addValue("price", maxPrice); }
        if (date != null && start != null && end != null) {
            // Same conflict predicate as the booking service, but without write locks.
            sql.append("""
                 AND NOT EXISTS (
                  SELECT 1 FROM bookings b WHERE b.court_id=c.id AND b.booking_date=:date
                  AND b.start_time < :end AND b.end_time > :start
                  AND NOT (b.status <=> 'cancelled_by_court')
                  AND NOT (b.status <=> 'cancelled_by_customer')
                )
                """);
            p.addValue("date", java.sql.Date.valueOf(date)).addValue("start", java.sql.Time.valueOf(start))
                .addValue("end", java.sql.Time.valueOf(end));
        }
        sql.append(" GROUP BY c.id,c.name,a.name,f.type,c.price,c.image,c.id_areas,c.id_field_types,c.description ORDER BY ");
        if (insight!=null) {
            var avoided=insight._technical().avoidedCourtIds();
            var favorites=insight.favoriteCourts().stream().map(UserInsight.RatedCourt::id).toList();
            // A low personal rating demotes rather than silently excludes an explicitly requested court.
            appendMatch(sql,p,"c.id", "avoided", avoided, "ASC");
            appendMatch(sql,p,"c.id", "favorites", favorites, "DESC");
            var matches=new ArrayList<String>();
            if (!insight._technical().preferredFieldTypeIds().isEmpty()) {
                p.addValue("sports",insight._technical().preferredFieldTypeIds());
                matches.add("CASE WHEN c.id_field_types IN (:sports) THEN 1 ELSE 0 END");
            }
            if (!insight._technical().preferredAreaIds().isEmpty()) {
                p.addValue("areas",insight._technical().preferredAreaIds());
                matches.add("CASE WHEN c.id_areas IN (:areas) THEN 1 ELSE 0 END");
            }
            if (insight._technical().priceRange().average()!=null) {
                p.addValue("typicalPrice",insight._technical().priceRange().average());
                matches.add("CASE WHEN c.price <= :typicalPrice THEN 1 ELSE 0 END");
            }
            if (!matches.isEmpty()) sql.append('(').append(String.join(" + ",matches)).append(") DESC, ");
        }
        sql.append("avg_rating DESC, review_count DESC, c.price ASC, c.id ASC LIMIT :limit");
        return jdbc.query(sql.toString(), p, (rs,n) -> new CourtAdviceProjection(new ChatCourtCard(rs.getLong("id"),rs.getString("name"),
            rs.getString("area"),rs.getString("sport"),rs.getBigDecimal("price"),rs.getString("image"),
            rs.getBigDecimal("avg_rating"),rs.getLong("review_count"),date,start,end,date!=null && start!=null && end!=null),
            rs.getLong("id_areas"),rs.getLong("id_field_types"),rs.getString("description")));
    }

    private void appendMatch(StringBuilder sql, MapSqlParameterSource p,String column,String parameter,List<Long> ids,String direction) {
        if (!ids.isEmpty()) {
            p.addValue(parameter,ids);
            sql.append("CASE WHEN ").append(column).append(" IN (:").append(parameter).append(") THEN 1 ELSE 0 END ").append(direction).append(", ");
        }
    }

    public List<Map<String,Object>> policies(String keyword, int limit, int maxChars) {
        var p = new MapSqlParameterSource("limit",limit).addValue("maxChars",maxChars);
        String condition = "";
        String excerpt = "LEFT(content,:maxChars)";
        if (keyword != null && !keyword.isBlank()) {
            p.addValue("keyword",like(keyword));
            p.addValue("term",keyword.strip());
            condition = " WHERE title LIKE :keyword OR content LIKE :keyword";
            // Keep the matching passage even if it occurs late in a long policy.
            excerpt = "SUBSTRING(content,GREATEST(1,LOCATE(:term,content)-FLOOR(:maxChars/3)),:maxChars)";
        }
        return jdbc.queryForList("SELECT id,title," + excerpt + " AS content, updated_at FROM residence_rules"
            + condition + " ORDER BY updated_at DESC,id DESC LIMIT :limit", p);
    }
    public List<Map<String,Object>> bookings(long userId, int limit) {
        return jdbc.queryForList("""
            SELECT b.id,c.name AS court,b.booking_date,b.start_time,b.end_time,b.total_amount,b.status
            FROM bookings b JOIN courts c ON c.id=b.court_id
            WHERE b.user_id=:userId ORDER BY b.booking_date DESC,b.start_time DESC LIMIT :limit
            """,Map.of("userId",userId,"limit",limit));
    }
    public List<Map<String,Object>> orders(long userId, int limit) {
        return jdbc.queryForList("""
            SELECT o.id,p.name AS product,o.quantity,o.total_price,o.status,o.created_at
            FROM orders o JOIN products p ON p.id=o.product_id
            WHERE o.user_id=:userId ORDER BY o.created_at DESC,o.id DESC LIMIT :limit
            """,Map.of("userId",userId,"limit",limit));
    }
    public List<Map<String,Object>> tournaments(String keyword, int limit) {
        return jdbc.queryForList("""
            SELECT id,name,LEFT(info,500) AS info,teams,status FROM tournaments
            WHERE approval_status='approved' AND status='active' AND (name LIKE :keyword OR info LIKE :keyword)
            ORDER BY id DESC LIMIT :limit
            """,Map.of("keyword",like(keyword),"limit",limit));
    }
    public List<Map<String,Object>> products(String keyword, Long courtId, int limit) {
        var p = new MapSqlParameterSource("keyword",like(keyword)).addValue("limit",limit);
        String scope = "";
        if (courtId != null) {
            p.addValue("courtId",courtId);
            scope = " AND EXISTS (SELECT 1 FROM courts c WHERE c.id=:courtId AND c.id_users=p.id_user AND c.deleted_at IS NULL AND c.status='active' AND c.approval_status='approved')";
        }
        return jdbc.queryForList("SELECT p.id,p.name,p.price,p.quantity FROM products p WHERE p.status='active' AND p.quantity>0 AND p.name LIKE :keyword"
            + scope + " ORDER BY p.price,p.id LIMIT :limit",p);
    }
    private String like(String s) {
        // Treat user arguments literally, not as wildcard syntax.
        return "%" + (s == null ? "" : s.strip().replace("\\","\\\\").replace("%","\\%").replace("_","\\_")) + "%";
    }
}
