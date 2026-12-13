package com.BarbershopAppointmentBooking.mvc.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RescheduleRequestDto {
    private Long appointmentScheduleId;
    private Long newBarberId;
    private LocalDate newDate;
    private LocalTime newStartTime;
    private String reason;
    private boolean dutySubstitution;
}
