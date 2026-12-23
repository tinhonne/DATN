package com.goalguard.backend.chat;

import com.goalguard.backend.dto.response.chat.ChatCourtCatalog;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Only explicit, unfiltered catalog questions can bypass the AI. Other requests retain conversation context. */
public final class ChatCatalogQuestions {
    private ChatCatalogQuestions() {}

    private static final String CATEGORY = "(?:san(?: the thao)?|mon(?: the thao)?|khu vuc)";
    private static final String SUBJECT = "(?:(?:nhung |cac )?" + CATEGORY + "(?: nao| gi)|(?:may|bao nhieu) " + CATEGORY + ")";
    private static final Pattern QUESTION = Pattern.compile(
        "^(?:(?:ban|he thong|goalguard|o day) )?(?:hien tai )?co " + SUBJECT
            + "(?: va (?:co )?" + SUBJECT + ")?(?: vay| a| nhi)?$");
    private static final Pattern RECOMMENDATION = Pattern.compile("^(?:hay |ban )?(?:goi y|de xuat|tu van) (?:mot so )?san(?: cho (?:toi|minh|em))?(?: nhe| a)?$");

    public static boolean matches(String message) {
        return QUESTION.matcher(normalize(message)).matches();
    }

    public static boolean recommends(String message) {
        return RECOMMENDATION.matcher(normalize(message)).matches();
    }

    static String normalize(String message) {
        return Normalizer.normalize(message, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT).replace('đ', 'd').strip().replaceAll("[?!.,]+$", "")
            .strip().replaceAll("\\s+", " ");
    }

    public static String answer(ChatCourtCatalog catalog) {
        if (catalog.sports().isEmpty()) return "Hiện tại hệ thống chưa có sân nào đang mở đặt. Bạn có thể kiểm tra lại sau nhé.";
        long total = catalog.sports().stream().mapToLong(ChatCourtCatalog.SportCategory::courtCount).sum();
        String list = catalog.sports().stream().map(sport -> "• " + sport.sport().strip() + " — " + sport.courtCount() + " sân")
            .collect(Collectors.joining("\n"));
        String areas = catalog.areas().stream().map(area -> "• " + area.area().strip() + " — " + area.courtCount() + " sân")
            .collect(Collectors.joining("\n"));
        return "Hiện tại GoalGuard có " + total + " sân đang mở đặt, thuộc " + catalog.sports().size() + " môn thể thao:\n"
            + list + "\n\nCó " + catalog.areas().size() + " khu vực có sân đang mở đặt:\n" + areas
            + "\n\n" + (catalog.suggestedCourts().isEmpty() ? "" : "Một số sân gợi ý được hiển thị bên dưới.\n")
            + "Bạn muốn tìm sân ở khu vực nào, chơi môn gì và vào khung giờ nào để tôi kiểm tra lịch trống cho bạn?";
    }
}
