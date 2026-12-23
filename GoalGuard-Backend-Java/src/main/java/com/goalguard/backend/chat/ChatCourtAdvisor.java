package com.goalguard.backend.chat;

import com.goalguard.backend.dto.request.chat.CourtAdviceCriteria;
import com.goalguard.backend.dto.response.chat.ChatCourtCard;
import com.goalguard.backend.dto.response.chat.UserInsight;
import com.goalguard.backend.projection.chat.CourtAdviceProjection;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Generate reasons only from the same facts used to filter/rank the courts. */
public final class ChatCourtAdvisor {
    private ChatCourtAdvisor() {}

    public static List<ChatCourtCard> explain(List<CourtAdviceProjection> candidates, CourtAdviceCriteria criteria, UserInsight insight) {
        return candidates.stream().map(candidate -> {
            var court=candidate.court();
            List<String> reasons=new ArrayList<>();
            boolean avoided=insight._technical().avoidedCourtIds().contains(court.id());
            if (avoided) reasons.add("Bạn từng đánh giá sân này thấp");
            else if (insight.favoriteCourts().stream().anyMatch(rating->rating.id()==court.id())) reasons.add("Bạn từng đánh giá cao sân này");
            if (insight._technical().preferredFieldTypeIds().contains(candidate.fieldTypeId())) reasons.add("Thuộc môn bạn thường chơi");
            if (insight._technical().preferredAreaIds().contains(candidate.areaId())) reasons.add("Khu vực bạn thường đặt sân");
            Long average=insight._technical().priceRange().average();
            if (average!=null && court.hourlyPrice().compareTo(BigDecimal.valueOf(average))<=0) reasons.add("Giá cơ bản không vượt mức đặt sân trung bình mỗi giờ của bạn");
            BigDecimal cost=criteria.durationMinutes()==null?null:court.hourlyPrice().multiply(BigDecimal.valueOf(criteria.durationMinutes()))
                .divide(BigDecimal.valueOf(60),2,RoundingMode.HALF_UP);
            if (criteria.totalBudget()!=null) reasons.add("Chi phí sân ước tính nằm trong ngân sách bạn nêu");
            else if (criteria.maxHourlyPrice()!=null) reasons.add("Đáp ứng giới hạn giá mỗi giờ");
            if (criteria.landmark()!=null && !criteria.landmark().isBlank()) reasons.add("Tên hoặc địa chỉ sân khớp địa điểm bạn nêu");
            if (court.availabilityChecked()) reasons.add("Còn trống theo khung giờ đã tra cứu");
            if (reasons.isEmpty()) {
                if (court.reviewCount()>0) reasons.add("Điểm đánh giá " + court.averageRating().stripTrailingZeros().toPlainString() + "/5 từ " + court.reviewCount() + " lượt");
                else reasons.add("Sân đang mở đặt; chưa có đánh giá để so sánh chất lượng");
            }
            return new ChatCourtCard(court.id(),court.name(),court.area(),court.sport(),court.hourlyPrice(),court.image(),court.averageRating(),
                court.reviewCount(),court.bookingDate(),court.startTime(),court.endTime(),court.availabilityChecked(),reasons,cost);
        }).toList();
    }

    public static String response(List<ChatCourtCard> cards, CourtAdviceCriteria criteria, UserInsight insight) {
        if (cards.isEmpty()) return "Tôi chưa tìm được sân đáp ứng các điều kiện bạn nêu. Bạn muốn điều chỉnh ngân sách, khu vực hay khung giờ không? Tôi chưa tự thay đổi điều kiện của bạn.";
        var first=cards.get(0);
        boolean hasHistory=insight.bookingStats().totalBookings()>0 || !insight.favoriteCourts().isEmpty() || !insight.avoidedCourts().isEmpty();
        var text=new StringBuilder();
        if (hasHistory) text.append("Tôi xếp hạng các sân theo yêu cầu hiện tại và sở thích từ lịch sử của bạn. ");
        else text.append("Tôi ưu tiên đánh giá và giá cơ bản trong phạm vi điều kiện bạn nêu. ");
        text.append("Trong ").append(cards.size()).append(" sân gợi ý, tôi đề xuất ").append(first.name().strip()).append(" trước.");
        if (criteria.courtIds()!=null && criteria.courtIds().stream().distinct().count()>cards.size())
            text.append(" Một số sân bạn yêu cầu so sánh không còn mở đặt hoặc không đáp ứng bộ lọc, nên tôi chỉ so sánh các sân còn phù hợp.");
        var alternative=cards.stream().skip(1).filter(card->card.hourlyPrice().compareTo(first.hourlyPrice())<0)
            .min(java.util.Comparator.comparing(ChatCourtCard::hourlyPrice));
        alternative.ifPresent(card->text.append(" Nếu ưu tiên tiết kiệm, ").append(card.name().strip()).append(" có giá cơ bản thấp hơn: ")
            .append(vnd(card.hourlyPrice())).append("/giờ."));
        if (cards.stream().anyMatch(c->insight._technical().avoidedCourtIds().contains(c.id())))
            text.append(" Một số phương án bạn từng đánh giá thấp được xếp sau; bạn có thể cân nhắc bỏ qua.");
        if (criteria.totalBudget()!=null || criteria.durationMinutes()!=null)
            text.append(" Chi phí hiển thị chỉ là ước tính tiền sân theo giá cơ bản, chưa gồm phụ phí/dịch vụ và giá cao điểm.");
        if (criteria.players()!=null) text.append(" Hệ thống chưa lưu sức chứa của sân, nên tôi chưa thể xác nhận sân đủ chỗ cho nhóm ").append(criteria.players()).append(" người.");
        if (criteria.landmark()!=null && !criteria.landmark().isBlank()) text.append(" Kết quả theo tên/địa chỉ khớp; chưa có dữ liệu khoảng cách để khẳng định sân gần nhất.");
        if (!first.availabilityChecked()) {
            text.append(" Chưa kiểm tra lịch trống.");
            if (insight.bookingStats().totalBookings()>0 && !"Bất kỳ lúc nào".equals(insight.preferredTimeSlot()))
                text.append(" Bạn thường đặt vào ").append(insight.preferredTimeSlot()).append("; bạn muốn kiểm tra khung giờ đó hay thời gian khác?");
            else text.append(" Bạn muốn kiểm tra ngày và khung giờ nào?");
        } else text.append(" Lịch trống được kiểm tra tại thời điểm tra cứu, chưa phải giữ chỗ.");
        return text.toString();
    }

    private static String vnd(BigDecimal value) { return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN")).format(value); }
}
