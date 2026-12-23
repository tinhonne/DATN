package com.goalguard.backend.chat;

import java.time.LocalDate;
import java.time.LocalTime;

/** A selected court and the information supplied so far; not a reservation. */
public record ChatBookingDraft(long courtId, LocalDate date, LocalTime startTime, LocalTime endTime) {}
