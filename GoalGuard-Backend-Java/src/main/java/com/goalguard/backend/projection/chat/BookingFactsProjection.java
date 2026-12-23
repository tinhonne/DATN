package com.goalguard.backend.projection.chat;

import java.math.BigDecimal;

public record BookingFactsProjection(BigDecimal price, long fieldTypeId, String fieldType, long areaId, String area,
                                     int hour) {
}
