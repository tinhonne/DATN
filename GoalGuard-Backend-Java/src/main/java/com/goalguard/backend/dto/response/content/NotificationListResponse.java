package com.goalguard.backend.dto.response.content;

import com.goalguard.backend.base.response.BasePageResponse;
import java.util.List;
import lombok.Getter;

@Getter
public class NotificationListResponse extends BasePageResponse<NotificationDetailResponse> {

    private final long unreadCount;

    public NotificationListResponse(List<NotificationDetailResponse> items, long total, long unreadCount) {
        super(items, total);
        this.unreadCount = unreadCount;
    }
}
