package com.goalguard.backend.dto.response.chat;

import java.util.List;

public record ChatCourtCatalog(List<SportCategory> sports, List<AreaCategory> areas, List<ChatCourtCard> suggestedCourts) {
    public record SportCategory(String sport, long courtCount) {}
    public record AreaCategory(long id, String area, long courtCount) {}
}
