package com.BarbershopAppointmentBooking.mvc.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeSlotDto {
    private LocalTime startTime;
    private LocalTime endTime;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private boolean available;
    private String reason;
}
