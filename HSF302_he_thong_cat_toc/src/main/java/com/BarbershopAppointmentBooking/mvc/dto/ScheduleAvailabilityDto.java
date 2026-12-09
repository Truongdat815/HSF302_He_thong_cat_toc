package com.BarbershopAppointmentBooking.mvc.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record ScheduleAvailabilityDto(Long barberId, String timezone, String reason, List<Slot> slots) {
    public record Slot(OffsetDateTime start, OffsetDateTime end) {}
}
