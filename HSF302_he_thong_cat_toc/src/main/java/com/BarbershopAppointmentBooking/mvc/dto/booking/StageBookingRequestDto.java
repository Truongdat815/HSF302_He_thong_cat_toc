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
public class StageBookingRequestDto {
    private Long serviceId;
    private Long serviceStageId;
    private Long barberId;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private String note;
}
