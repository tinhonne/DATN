package com.goalguard.backend.chat;

import com.goalguard.backend.config.ChatProperties;
import com.goalguard.backend.dto.response.chat.ChatCourtCard;
import com.goalguard.backend.dto.response.chat.ChatCourtCatalog;
import com.goalguard.backend.dto.response.chat.ChatToolResult;
import com.goalguard.backend.dto.response.chat.UserInsight;
import com.goalguard.backend.dto.request.chat.CourtAdviceCriteria;
import com.goalguard.backend.repository.chat.ChatToolRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import lombok.Getter;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/** A request-scoped set of read-only, whitelisted tools. No user ID is supplied by the model. */
public class ChatTools {
    private final ChatToolRepository repository;
    private final ChatProperties properties;
    private final long userId;
    private final UserInsight insight;
    @Getter
    private List<ChatCourtCard> cards = List.of();
    @Getter
    private String fallbackReply;
    @Getter
    private String clarificationReply;
    @Getter
    private ChatBookingDraft bookingDraft;

    public ChatTools(ChatToolRepository repository, ChatProperties properties, long userId, UserInsight insight) {
        this.repository = repository;
        this.properties = properties;
        this.userId = userId;
        this.insight = insight;
    }

    @Tool(description="List ALL sports and areas with approved active bookable courts in GoalGuard, including counts per sport and area, and a limited selection of example courts. Use for broad catalog questions, not for checking availability at a specific date or time.")
    public ChatCourtCatalog browseCourts() {
        var sports = repository.courtCategories();
        var areas = repository.courtAreas();
        cards = sports.isEmpty() ? List.of() : repository.searchCourts(null,null,null,null,null,null,null,null,properties.searchLimit());
        var catalog = new ChatCourtCatalog(sports, areas, cards);
        fallbackReply = ChatCatalogQuestions.answer(catalog);
        return catalog;
    }

    @Tool(description = "Search approved active courts in GoalGuard. To check free courts supply date, startTime and endTime together. Use current request criteria; omit unknown filters. Prices are base VND/hour, not final booking prices.")
    public ChatToolResult<ChatCourtCard> searchCourts(
        @ToolParam(required=false, description="Sport name, e.g. cầu lông") String sport,
        @ToolParam(required=false, description="District/area name") String area,
        @ToolParam(required=false, description="Court name") String name,
        @ToolParam(required=false, description="Exact court ID from prior result") Long courtId,
        @ToolParam(required=false, description="Maximum base hourly price in VND") BigDecimal maxPrice,
        @ToolParam(required=false, description="Date YYYY-MM-DD") String date,
        @ToolParam(required=false, description="Start HH:mm") String startTime,
        @ToolParam(required=false, description="End HH:mm") String endTime) {
        cards = List.of();
        clearFeedback();
        try {
            if (!valid(sport) || !valid(area) || !valid(name) || (courtId != null && courtId <= 0)
                || (maxPrice != null && (maxPrice.signum()<0 || maxPrice.compareTo(UserInsight.MAX_PRICE)>0))) {
                return clarify("INVALID_INPUT","Bộ lọc không hợp lệ. Bạn có thể cung cấp lại thông tin sân muốn tìm không?");
            }
            boolean hasSchedule = present(date) || present(startTime) || present(endTime);
            if (hasSchedule && !(present(date) && present(startTime) && present(endTime))) {
                String missing = !present(date) ? "ngày đặt sân" : !present(startTime) ? "giờ bắt đầu" : "giờ kết thúc hoặc thời lượng muốn thuê";
                return clarify("NEED_TIME","Bạn vui lòng cho biết " + missing + " để tôi kiểm tra lịch trống nhé.");
            }
            LocalDate d = hasSchedule ? LocalDate.parse(date) : null;
            LocalTime s = hasSchedule ? LocalTime.parse(startTime) : null;
            LocalTime e = hasSchedule ? LocalTime.parse(endTime) : null;
            if (hasSchedule && (!e.isAfter(s) || LocalDateTime.of(d,s).isBefore(LocalDateTime.now(properties.zoneId())))) {
                return clarify("INVALID_TIME","Vui lòng chọn thời gian trong tương lai và giờ kết thúc sau giờ bắt đầu.");
            }
            cards = repository.searchCourts(sport,area,name,courtId,maxPrice,d,s,e,properties.searchLimit());
            fallbackReply = cards.isEmpty()
                ? "Tôi chưa tìm thấy sân phù hợp" + (hasSchedule ? " còn trống trong khung giờ bạn chọn" : " với điều kiện của bạn") + ". Bạn muốn đổi khung giờ hoặc bộ lọc không?"
                : "Tôi tìm được " + cards.size() + " sân phù hợp" + (hasSchedule ? " còn trống tại thời điểm tra cứu" : " (chưa kiểm tra lịch trống)")
                    + ". Bạn có thể xem chi tiết các sân bên dưới.";
            return ChatToolResult.ok(cards);
        } catch (DateTimeParseException ex) {
            return clarify("INVALID_TIME","Định dạng ngày hoặc giờ không hợp lệ. Bạn có thể nhập lại ngày, giờ bắt đầu và giờ kết thúc không?");
        }
    }

    @Tool(description="Personalized general court recommendations using the current user's historical preferences; does not check availability. Use adviseCourts for explicit criteria or comparisons.")
    public ChatToolResult<ChatCourtCard> recommendCourts() {
        return recommend(CourtAdviceCriteria.unrestricted());
    }

    @Tool(description="Recommend and compare courts for complex needs, using explicit current requirements as strict filters and prior user preferences only for ranking. Extract all user-provided criteria, do not invent missing ones. The backend explains recommendations and checks real availability if complete. For comparisons use exact known court IDs. Total budget refers to the whole court hire, not each person's share. Do not promise distance or capacity.")
    public ChatToolResult<ChatCourtCard> adviseCourts(
        @ToolParam(required=false,description="Requested sport, e.g. cầu lông") String sport,
        @ToolParam(required=false,description="Requested district/area name") String area,
        @ToolParam(required=false,description="Requested court name, if the user explicitly names one") String name,
        @ToolParam(required=false,description="Landmark to match literally in court name/address, not geographic distance") String landmark,
        @ToolParam(required=false,description="Exact IDs of courts the user requests to compare, only from verified court cards") List<Long> courtIds,
        @ToolParam(required=false,description="Explicit maximum hourly budget VND") BigDecimal maxHourlyPrice,
        @ToolParam(required=false,description="Explicit total court budget VND") BigDecimal totalBudget,
        @ToolParam(required=false,description="Explicit duration in minutes; if a complete start/end time is given it must match the interval") Integer durationMinutes,
        @ToolParam(required=false,description="Number of people in the user's group, if known") Integer players,
        @ToolParam(required=false,description="Date YYYY-MM-DD, if user asks to check availability") String date,
        @ToolParam(required=false,description="Start HH:mm") String startTime,
        @ToolParam(required=false,description="End HH:mm; derive only from explicitly supplied duration") String endTime) {
        resetResults();
        if (!valid(sport)||!valid(area)||!valid(name)||!valid(landmark)||!validPrice(maxHourlyPrice)||!validPrice(totalBudget)
            || (durationMinutes!=null && (durationMinutes<=0||durationMinutes>=1440)) || (players!=null && players<=0)
            || (courtIds!=null && (courtIds.size()>properties.searchLimit() || courtIds.stream().anyMatch(id->id==null||id<=0))))
            return clarify("INVALID_INPUT","Một hoặc nhiều điều kiện tư vấn chưa hợp lệ. Bạn vui lòng kiểm tra lại ngân sách, thời lượng và sân muốn so sánh nhé.");
        try {
            boolean scheduled=present(date)||present(startTime)||present(endTime);
            if (scheduled && !(present(date)&&present(startTime)&&(present(endTime)||durationMinutes!=null))) {
                String missing=!present(date)?"ngày đặt sân":!present(startTime)?"giờ bắt đầu":"giờ kết thúc hoặc thời lượng thuê";
                return clarify("NEED_TIME","Bạn cho tôi biết thêm " + missing + " để kiểm tra lịch trống và tư vấn chính xác nhé.");
            }
            LocalDate d=scheduled?LocalDate.parse(date):null;
            LocalTime start=scheduled?LocalTime.parse(startTime):null;
            LocalTime end=scheduled?(present(endTime)?LocalTime.parse(endTime):start.plusMinutes(durationMinutes)):null;
            if (scheduled) {
                if (!end.isAfter(start)||LocalDateTime.of(d,start).isBefore(LocalDateTime.now(properties.zoneId()))) return clarify("INVALID_TIME","Vui lòng chọn khung giờ hợp lệ trong tương lai, trong cùng một ngày.");
                int actualMinutes=Math.toIntExact(Duration.between(start,end).toMinutes());
                if (durationMinutes!=null && durationMinutes!=actualMinutes) return clarify("INVALID_TIME","Thời lượng thuê chưa khớp giờ bắt đầu và kết thúc. Bạn xác nhận lại nhé.");
                if (actualMinutes<=0 || start.getSecond()!=0 || end.getSecond()!=0) return clarify("INVALID_TIME","Vui lòng chọn giờ và phút hợp lệ.");
                durationMinutes=actualMinutes;
            }
            if (totalBudget!=null && durationMinutes==null) return clarify("NEED_DURATION","Bạn dự định thuê trong bao lâu để tôi tính chi phí sân theo ngân sách đó?");
            if (totalBudget!=null) {
                BigDecimal budgetHourly=totalBudget.multiply(BigDecimal.valueOf(60)).divide(BigDecimal.valueOf(durationMinutes),2,RoundingMode.DOWN);
                maxHourlyPrice=maxHourlyPrice==null?budgetHourly:maxHourlyPrice.min(budgetHourly);
            }
            return recommend(new CourtAdviceCriteria(sport,area,name,landmark,courtIds==null?List.of():courtIds,
                maxHourlyPrice,totalBudget,durationMinutes,players,d,start,end));
        } catch (DateTimeParseException ex) { return clarify("INVALID_TIME","Ngày hoặc giờ chưa hợp lệ, bạn nhập lại giúp tôi nhé."); }
    }

    private ChatToolResult<ChatCourtCard> recommend(CourtAdviceCriteria criteria) {
        resetResults();
        var candidates=repository.adviseCourts(criteria,insight,properties.searchLimit());
        cards=ChatCourtAdvisor.explain(candidates,criteria,insight);
        fallbackReply=ChatCourtAdvisor.response(cards,criteria,insight);
        // The recommendation, including reasons and budget checks, is already complete; no second Gemini request.
        clarificationReply=fallbackReply;
        return new ChatToolResult<>(cards.isEmpty()?"NO_RESULTS":"OK",fallbackReply,cards);
    }

    @Tool(description="Continue a booking conversation for one explicitly selected court using an exact verified court ID. Supply the date and times the user has given so far; leave missing inputs absent. The backend asks for any missing date/start/end and checks availability only once complete. This never creates or holds a booking.")
    public ChatToolResult<ChatCourtCard> prepareCourtBooking(
        @ToolParam(description="Exact ID of the selected court returned by a GoalGuard court tool") long courtId,
        @ToolParam(required=false,description="Booking date YYYY-MM-DD, if known") String date,
        @ToolParam(required=false,description="Start HH:mm, if known") String startTime,
        @ToolParam(required=false,description="End HH:mm, if known; calculate ONLY from an explicitly supplied duration") String endTime) {
        resetResults();
        if (courtId <= 0) return clarify("INVALID_INPUT","Bạn muốn đặt sân nào?");
        try {
            var draft=new ChatBookingDraft(courtId,present(date)?LocalDate.parse(date):null,
                present(startTime)?LocalTime.parse(startTime):null,present(endTime)?LocalTime.parse(endTime):null);
            var result=ChatBookingFlow.respond(draft,this,LocalDateTime.now(properties.zoneId()));
            bookingDraft=result.draft();
            fallbackReply=result.reply();
            clarificationReply=result.reply();
            return new ChatToolResult<>("BOOKING_GUIDANCE",result.reply(),cards);
        } catch (DateTimeParseException ex) {
            return clarify("INVALID_TIME","Ngày hoặc giờ chưa hợp lệ, bạn nhập lại giúp tôi nhé.");
        }
    }

    public void clearFeedback() {
        fallbackReply = null;
        clarificationReply = null;
        bookingDraft = null;
    }

    void resetResults() {
        cards = List.of();
        clearFeedback();
    }

    private ChatToolResult<ChatCourtCard> clarify(String status, String message) {
        clarificationReply = message;
        fallbackReply = message;
        return ChatToolResult.error(status,message);
    }

    @Tool(description="Retrieve GoalGuard's current written system policies (cancellation, payment, rules, privacy, terms). Use a short Vietnamese keyword; if no match, omit keyword to retrieve recent rules. Cite title and never invent rules.")
    public ChatToolResult<Map<String,Object>> readPolicy(@ToolParam(required=false) String keyword) {
        if (!valid(keyword)) return ChatToolResult.error("INVALID_INPUT","Từ khóa quá dài.");
        return evidence(repository.policies(keyword,properties.searchLimit(),properties.policyMaxChars()),
            "Tôi tìm được các trích đoạn quy định sau; bạn nên xem nội dung đầy đủ trong trang Quy định hệ thống:",
            "Tôi chưa tìm thấy quy định khớp nội dung bạn hỏi, nên chưa thể kết luận.",
            row -> row.get("title") + ": " + row.get("content"));
    }

    @Tool(description="Read the current authenticated user's bookings and actual database booking statuses. No user ID is accepted.")
    public ChatToolResult<Map<String,Object>> myBookings() {
        return userId == 0 ? loginRequired() : evidence(repository.bookings(userId,properties.searchLimit()),
            "Đây là các lịch đặt gần đây của bạn theo dữ liệu hệ thống:","Bạn chưa có lịch đặt sân.",
            row->row.get("court")+" · "+row.get("booking_date")+" · "+row.get("start_time")+"–"+row.get("end_time")+" · "+row.get("status"));
    }

    @Tool(description="Read the current authenticated user's service orders and actual order statuses. No user ID is accepted.")
    public ChatToolResult<Map<String,Object>> myOrders() {
        return userId == 0 ? loginRequired() : evidence(repository.orders(userId,properties.searchLimit()),
            "Các đơn dịch vụ gần đây của bạn:","Bạn chưa có đơn dịch vụ.",
            row->row.get("product")+" · số lượng "+row.get("quantity")+" · "+row.get("status"));
    }

    @Tool(description="Search active approved tournaments by name or description. To advise a beginner, use the actual tournament description; do not invent skill requirements, eligibility, or dates.")
    public ChatToolResult<Map<String,Object>> searchTournaments(@ToolParam(required=false) String keyword) {
        if (!valid(keyword)) return ChatToolResult.error("INVALID_INPUT","Từ khóa quá dài.");
        return evidence(repository.tournaments(keyword,properties.searchLimit()),
            "Tôi tìm được các giải đấu đang hoạt động sau; cần xem điều lệ để xác nhận trình độ và điều kiện tham gia:",
            "Tôi chưa tìm được giải đấu phù hợp với từ khóa này.",row->row.get("name")+(row.get("info")==null?"":" — "+row.get("info")));
    }

    @Tool(description="Search available services/products; supply exact court ID to limit to that court owner's services.")
    public ChatToolResult<Map<String,Object>> searchServices(@ToolParam(required=false) String keyword,
            @ToolParam(required=false) Long courtId) {
        if (!valid(keyword) || (courtId != null && courtId<=0)) return ChatToolResult.error("INVALID_INPUT","Bộ lọc không hợp lệ.");
        return evidence(repository.products(keyword,courtId,properties.searchLimit()),
            "Các dịch vụ/sản phẩm còn hàng theo kết quả tra cứu:","Tôi chưa tìm được dịch vụ phù hợp còn hàng.",
            row->row.get("name")+" — "+row.get("price")+" đ, còn "+row.get("quantity"));
    }

    private <T> ChatToolResult<T> loginRequired() {
        return ChatToolResult.error("LOGIN_REQUIRED","Vui lòng đăng nhập để tra cứu thông tin tài khoản của bạn.");
    }
    private ChatToolResult<Map<String,Object>> evidence(List<Map<String,Object>> items,String heading,String empty,Function<Map<String,Object>,String> format) {
        fallbackReply=items.isEmpty()?empty:heading+"\n"+items.stream().map(item->"• "+format.apply(item)).collect(java.util.stream.Collectors.joining("\n"));
        if (fallbackReply.length()>properties.maxReplyChars()) fallbackReply=fallbackReply.substring(0,properties.maxReplyChars()-1)+"…";
        return ChatToolResult.ok(items);
    }
    private boolean valid(String value) { return value == null || value.length() <= 255; }
    private boolean validPrice(BigDecimal value) { return value==null || (value.signum()>=0 && value.compareTo(UserInsight.MAX_PRICE)<=0); }
    private boolean present(String value) { return value != null && !value.isBlank(); }
}
