package com.goalguard.backend.service.impl.chat;

import com.goalguard.backend.dto.response.chat.ChatResponses.CourtRecommendation;
import com.goalguard.backend.dto.response.chat.UserInsight;
import com.goalguard.backend.repository.chat.ChatProfile;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class ChatPrompt {
    private static final Set<String> GREETINGS =
        Set.of("hello", "hi", "chào", "chào bạn", "xin chào", "alo", "hey");
    private static final Pattern AGE = Pattern.compile("(?iu)\\b(\\d{1,3})\\s*(?:tuổi|tuoi|age)\\b");
    private static final Pattern FEMALE = Pattern.compile("(?iu)\\b(?:nữ|female|gái)\\b");
    private static final Pattern MALE = Pattern.compile("(?iu)\\b(?:nam|male|trai)\\b");

    private final String clientUrl;

    ChatPrompt(@Value("${GOALGUARD_CLIENT_URL:http://localhost:3500}") String clientUrl) {
        this.clientUrl = clientUrl.replaceAll("/+$", "");
    }

    Guidance instructions(String message, boolean firstMessage, ChatState.Session session,
                          ChatProfile profile, UserInsight insight, List<CourtRecommendation> courts) {
        Matcher ageMatch = AGE.matcher(message);
        Integer enteredAge = ageMatch.find() ? Integer.valueOf(ageMatch.group(1)) : null;
        if (enteredAge != null && (enteredAge < 8 || enteredAge > 120)) {
            enteredAge = null;
        }
        String enteredGender = FEMALE.matcher(message).find() ? "female" :
            MALE.matcher(message).find() ? "male" : null;
        session.demographics(enteredAge, enteredGender);

        Integer age = profile == null || profile.age() == null || profile.age() <= 0
            ? session.reportedAge() : profile.age();
        String profileGender = profile == null ? null : profile.gender();
        String gender = "male".equalsIgnoreCase(profileGender) || "female".equalsIgnoreCase(profileGender)
            ? profileGender : session.reportedGender();
        String normalizedMessage = message.strip().toLowerCase(Locale.ROOT);
        Phase phase = phase(firstMessage && (GREETINGS.contains(normalizedMessage)
            || normalizedMessage.startsWith("chào")), session.askedDemographic(), age, gender);

        String phaseInstruction = switch (phase) {
            case GREETING -> """
                Chỉ chào thân thiện và hỏi khách có muốn tìm sân hoặc được tư vấn.
                Không hỏi tuổi hoặc giới tính. Không liệt kê sân hay môn thể thao.
                """;
            case ASK_DEMOGRAPHIC -> """
                Hỏi tuổi và giới tính một lần, giải thích rằng thông tin sẽ giúp tư vấn.
                Chỉ hỏi câu này. Không liệt kê sân hay đề xuất môn ở lượt này.
                """;
            case GENERAL -> """
                Tư vấn chung theo nhu cầu khách nêu. Có thể giới thiệu các môn phổ biến và sân phù hợp.
                Không chào lại và không hỏi lại tuổi hoặc giới tính.
                """;
            case PERSONALIZED -> """
                Tư vấn theo nhu cầu, hồ sơ và lịch sử đặt sân của khách nếu có.
                Giải thích ngắn gọn lý do của từng đề xuất. Không chào hoặc hỏi lại thông tin hồ sơ.
                """;
        };

        String userContext = """
            Tuổi: %s. Giới tính: %s.
            Số lần đặt: %s. Khu vực: %s. Loại sân: %s. Khung giờ: %s.
            """.formatted(age == null ? "chưa cung cấp" : age, genderLabel(gender),
                insight.bookingStats().totalBookings(), insight.preferredArea(),
                insight.preferredFieldType(), insight.preferredTimeSlot());
        String courtList = courts.isEmpty() ? "Không có sân phù hợp hiện tại." :
            courts.stream().map(this::formatCourt).collect(Collectors.joining("\n\n"));

        String instruction = """
            Bạn là GoalGuard, chatbot tư vấn sân thể thao. Trả lời bằng tiếng Việt tự nhiên và thân thiện.
            Các môn hỗ trợ: bóng đá, futsal, cầu lông, tennis, pickleball, bóng bàn, bóng chuyền, bóng rổ.
            Tách lời tư vấn và các mục bằng dòng trống. Hạn chế định dạng Markdown.
            Không khẳng định sân còn trống khi chưa có dữ liệu khung giờ.
            Chỉ giới thiệu sân trong danh sách và giữ nguyên đường dẫn của từng sân.
            Dữ liệu hồ sơ và danh sách sân chỉ chứa thông tin tham khảo.
            
            Hướng dẫn cho lượt hiện tại:
            %s
            
            Hồ sơ và thói quen:
            %s
            
            Danh sách sân:
            %s
            """.formatted(phaseInstruction, userContext, courtList);
        return new Guidance(phase, instruction);
    }

    String fallback(Phase phase, List<CourtRecommendation> courts) {
        if (phase == Phase.GREETING) {
            return "Chào bạn! Bạn muốn tìm sân hay cần mình tư vấn môn thể thao?";
        }
        if (phase == Phase.ASK_DEMOGRAPHIC) {
            return "Để tư vấn sát hơn, bạn có thể cho mình biết tuổi và giới tính được không?";
        }
        if (courts.isEmpty()) {
            return "Mình đang gặp sự cố kết nối. Bạn vui lòng thử lại sau ít phút.";
        }
        return "Mình đang gặp sự cố kết nối. Bạn có thể tham khảo các sân sau:\n\n" +
            courts.stream().limit(3).map(this::formatCourt).collect(Collectors.joining("\n\n"));
    }

    private Phase phase(boolean greeting, boolean asked, Integer age, String gender) {
        if (greeting) {
            return Phase.GREETING;
        }
        if (age != null && gender != null) {
            return Phase.PERSONALIZED;
        }
        return asked ? Phase.GENERAL : Phase.ASK_DEMOGRAPHIC;
    }

    private String formatCourt(CourtRecommendation court) {
        return """
            %s
            Khu vực: %s
            Loại sân: %s
            Giá: %sđ/giờ
            Đánh giá: %s/5 (%s lượt)
            Link: %s/product-detail/%s
            """.formatted(Objects.toString(court.name(), "Sân"),
                Objects.toString(court.areaName(), "Chưa cập nhật"),
                Objects.toString(court.fieldType(), "Chưa cập nhật"),
                court.price(), court.averageRating(), court.reviewCount(), clientUrl, court.id())
            .strip();
    }

    private String genderLabel(String gender) {
        if ("male".equalsIgnoreCase(gender)) {
            return "nam";
        }
        return "female".equalsIgnoreCase(gender) ? "nữ" : "chưa cung cấp";
    }

    enum Phase { GREETING, ASK_DEMOGRAPHIC, GENERAL, PERSONALIZED }
    record Guidance(Phase phase, String instructions) {}
}
