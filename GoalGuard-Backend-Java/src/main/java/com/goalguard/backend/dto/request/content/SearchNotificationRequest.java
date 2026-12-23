package com.goalguard.backend.dto.request.content;

import com.goalguard.backend.base.request.BasePageRequest;
import com.goalguard.backend.enums.NotificationType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SearchNotificationRequest extends BasePageRequest {

    private Boolean read;
    private NotificationType type;

    public SearchNotificationRequest() {
        super(20);
    }
}
