package com.goalguard.backend.projection.chat;

import com.goalguard.backend.dto.response.chat.ChatCourtCard;

public record CourtAdviceProjection(ChatCourtCard court, long areaId, long fieldTypeId, String description) {}
