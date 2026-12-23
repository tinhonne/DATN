package com.goalguard.backend.dto.request.content;

import com.goalguard.backend.base.request.BasePageRequest;
import com.goalguard.backend.enums.NotificationType;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
public class SearchSentNotificationRequest extends BasePageRequest {

    @Size(max = 255, message = "Từ khóa không được vượt quá 255 ký tự")
    private String keyword;
    private NotificationType type;
    private Audience audience;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;

    private Sort sort;

    public enum Audience { ACCOUNT, ROLE, CLIENT, SELLER, ADMIN }
    public enum Sort { NEWEST, OLDEST }
}
