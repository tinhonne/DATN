package com.goalguard.backend.dto.response.booking;

public record CourtCancellationNotice(int bookingId, String courtName, String bookingDate,
                                      String startTime, String endTime, boolean paid) {}
