package com.goalguard.backend.chat;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/** Deterministic booking validation for an explicitly selected court. Ambiguous requests stay with Spring AI. */
public final class ChatBookingFlow {
    private ChatBookingFlow() {}

    private static final Pattern SELECT = Pattern.compile("(?iu)^(?:(?:tôi|toi|mình|minh|em|anh|chị|chi)\\s+)?(?:(?:muốn|muon)\\s+)?(?:đặt|dat|chọn|chon)\\s+(?:(?:sân|san)\\s+)?(.+?)$");
    private static final Pattern RELATIVE_DATE = Pattern.compile("^(hom nay|ngay mai|mai|ngay kia|kia)(?: |$)");
    private static final Pattern EXACT_DATE = Pattern.compile("^(?:ngay )?(?:(\\d{4}-\\d{2}-\\d{2})|(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?)(?: |$)");
    private static final String TIME = "\\d{1,2}(?:\\s*(?:h|gio)\\s*(?:\\d{1,2}(?:\\s*(?:p|phut))?)?|:\\d{2})";
    private static final Pattern CLOCK = Pattern.compile("^(\\d{1,2})(?:\\s*(?:h|gio)\\s*(?:(\\d{1,2})(?:\\s*(?:p|phut))?)?|:(\\d{2}))$");
    private static final Pattern RANGE = Pattern.compile("^(?:tu )?("+TIME+")\\s*(?:den|toi|-)\\s*("+TIME+")$");
    private static final Pattern SINGLE = Pattern.compile("^(?:(luc|tu|den|toi) )?("+TIME+")$");
    private static final Pattern DURATION = Pattern.compile("^(?:trong )?(\\d{1,2})\\s*(?:tieng|gio)(?:\\s*(\\d{1,2})\\s*(?:phut|p))?$");
    private static final Pattern EXPLICIT_DURATION = Pattern.compile("^trong (\\d{1,2})\\s*h(?:\\s*(\\d{1,2})\\s*p?)?$");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    public record Result(String reply, ChatBookingDraft draft) {}

    public static Result handle(String message, ChatBookingDraft previous, ChatTools tools, LocalDateTime now) {
        var selection = SELECT.matcher(message.strip().replaceAll("[?!.,]+$", "").strip());
        if (selection.matches() && selection.group(1).length() <= 255) {
            String name = selection.group(1).strip();
            if (ChatCatalogQuestions.normalize(name).equals("san")) return null;
            var candidates = tools.searchCourts(null,null,name,null,null,null,null,null).items();
            String canonicalName = courtName(name);
            var exact = candidates.stream().filter(c -> courtName(c.name()).equals(canonicalName)).toList();
            if (exact.size() == 1) {
                var selected = new ChatBookingDraft(exact.get(0).id(),null,null,null);
                return respond(selected,tools,now);
            }
            // Never pick a fuzzy match or infer a specific court from a sport name alone.
            if (exact.size() > 1) return new Result("Có nhiều sân cùng tên. Bạn chọn sân theo khu vực hoặc mở sân tương ứng bên dưới nhé.",null);
            tools.resetResults();
            return null;
        }
        if (previous == null) return null;
        if (ChatCatalogQuestions.normalize(message).matches("(?:huy|bo|khong) (?:chon|dat)(?: san)?(?: nua)?")) {
            return new Result("Tôi đã bỏ lựa chọn sân đang tư vấn. Chưa có lịch đặt sân nào được tạo.",null);
        }
        ChatBookingDraft updated;
        try {
            updated = parseSchedule(message,previous,now.toLocalDate());
        } catch (DateTimeException | ArithmeticException ex) {
            return new Result("Ngày hoặc giờ chưa hợp lệ. Bạn nhập lại, ví dụ ngày mai từ 20h đến 22h nhé.",previous);
        }
        return updated == null ? null : respond(updated,tools,now);
    }

    static ChatBookingDraft parseSchedule(String message, ChatBookingDraft previous, LocalDate today) {
        String text = ChatCatalogQuestions.normalize(message);
        LocalDate date = previous.date();
        LocalTime start = previous.startTime();
        LocalTime end = previous.endTime();
        boolean suppliedDate = false;
        var relative = RELATIVE_DATE.matcher(text);
        var exact = EXACT_DATE.matcher(text);
        if (relative.find()) {
            date = today.plusDays(switch (relative.group(1)) { case "hom nay" -> 0; case "ngay mai", "mai" -> 1; default -> 2; });
            text = text.substring(relative.end()).strip();
            suppliedDate = true;
        } else if (exact.find()) {
            date = exact.group(1)!=null ? LocalDate.parse(exact.group(1)) : LocalDate.of(
                exact.group(4)==null ? today.getYear() : Integer.parseInt(exact.group(4)), Integer.parseInt(exact.group(3)), Integer.parseInt(exact.group(2)));
            text = text.substring(exact.end()).strip();
            suppliedDate = true;
        }
        if (text.isEmpty()) return suppliedDate ? new ChatBookingDraft(previous.courtId(),date,start,end) : null;
        var range = RANGE.matcher(text);
        if (range.matches()) return new ChatBookingDraft(previous.courtId(),date,clock(range.group(1)),clock(range.group(2)));
        var duration = DURATION.matcher(text);
        var explicitDuration = EXPLICIT_DURATION.matcher(text);
        if (start != null && !suppliedDate && (duration.matches() || explicitDuration.matches())) {
            var match = duration.matches() ? duration : explicitDuration;
            int hours = Integer.parseInt(match.group(1));
            int minutes = match.group(2)==null ? 0 : Integer.parseInt(match.group(2));
            long totalMinutes = hours * 60L + minutes;
            if (minutes >= 60 || totalMinutes <= 0 || start.toSecondOfDay()/60 + totalMinutes >= 24*60) {
                // "22 giờ" can be an end time, while "trong 22 giờ" is explicitly a duration.
                if (!text.startsWith("trong ") && !text.contains("tieng") && CLOCK.matcher(text).matches()) {
                    return new ChatBookingDraft(previous.courtId(),date,start,clock(text));
                }
                throw new DateTimeException("Invalid duration");
            }
            return new ChatBookingDraft(previous.courtId(),date,start,start.plusMinutes(totalMinutes));
        }
        var single = SINGLE.matcher(text);
        if (!single.matches()) return null;
        LocalTime time = clock(single.group(2));
        boolean ending = "den".equals(single.group(1)) || "toi".equals(single.group(1))
            || (!suppliedDate && single.group(1)==null && start!=null && end==null);
        return ending ? new ChatBookingDraft(previous.courtId(),date,start,time)
            : new ChatBookingDraft(previous.courtId(),date,time,null);
    }

    private static LocalTime clock(String value) {
        var match = CLOCK.matcher(value);
        if (!match.matches()) throw new DateTimeException("Invalid time");
        String minutes=match.group(2)!=null?match.group(2):match.group(3);
        return LocalTime.of(Integer.parseInt(match.group(1)), minutes==null?0:Integer.parseInt(minutes));
    }

    static Result respond(ChatBookingDraft draft, ChatTools tools, LocalDateTime now) {
        var current = tools.searchCourts(null,null,null,draft.courtId(),null,null,null,null).items();
        if (current.isEmpty()) return new Result("Sân đã chọn hiện không còn mở đặt. Bạn muốn tôi gợi ý sân khác không?",null);
        String name = current.get(0).name().strip();
        LocalDate date=draft.date(); LocalTime start=draft.startTime(); LocalTime end=draft.endTime();
        if (date!=null && date.isBefore(now.toLocalDate())) return new Result("Ngày bạn chọn đã qua. Bạn muốn đặt " + name + " vào ngày nào?",new ChatBookingDraft(draft.courtId(),null,start,end));
        if (date!=null && start!=null && LocalDateTime.of(date,start).isBefore(now)) return new Result("Giờ bắt đầu đã qua. Bạn chọn giờ bắt đầu khác cho " + name + " nhé.",new ChatBookingDraft(draft.courtId(),date,null,null));
        if (start!=null && end!=null && !end.isAfter(start)) return new Result("Giờ kết thúc phải sau giờ bắt đầu. Bạn muốn chơi đến mấy giờ?",new ChatBookingDraft(draft.courtId(),date,start,null));
        if (date==null) return new Result("Bạn muốn đặt " + name + " vào ngày nào" + (start==null?", bắt đầu lúc mấy giờ và trong bao lâu":"") + "?",draft);
        if (start==null) return new Result("Bạn muốn bắt đầu chơi tại " + name + " ngày " + DATE_FORMAT.format(date) + " lúc mấy giờ?",draft);
        if (end==null) return new Result("Bạn chọn " + name + " ngày " + DATE_FORMAT.format(date) + " lúc " + TIME_FORMAT.format(start) + ". Bạn muốn chơi đến mấy giờ, hoặc thuê trong bao lâu (ví dụ 1 tiếng)?",draft);
        var result=tools.searchCourts(null,null,null,draft.courtId(),null,date.toString(),start.toString(),end.toString());
        String range=DATE_FORMAT.format(date)+", "+TIME_FORMAT.format(start)+"–"+TIME_FORMAT.format(end);
        if (result.items().isEmpty()) {
            if (!"NO_RESULTS".equals(result.status())) return new Result(result.message(),draft);
            return new Result(name+" không còn trống trong khung giờ "+range+". Bạn muốn chọn giờ khác không?",draft);
        }
        return new Result(name+" còn trống lúc tra cứu trong khung giờ "+range+". Bạn có thể mở thẻ sân bên dưới để kiểm tra giá và xác nhận đặt lịch. Đây chưa phải là lịch đặt đã xác nhận.",draft);
    }

    private static String courtName(String name) {
        return ChatCatalogQuestions.normalize(name).replaceFirst("^san ", "");
    }
}
