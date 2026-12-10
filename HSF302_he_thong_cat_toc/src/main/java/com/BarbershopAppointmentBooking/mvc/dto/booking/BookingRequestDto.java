package com.BarbershopAppointmentBooking.mvc.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingRequestDto {
    private Long branchId;
    private Long customerId;
    @Builder.Default
    private List<Long> serviceIds = new ArrayList<>();
    private Long barberId;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate appointmentDate;
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime startTime;
    @Builder.Default
    private List<StageBookingRequestDto> stageBookings = new ArrayList<>();
    private String contactName;
    private String contactPhone;
    private String note;
    private BigDecimal depositAmount;
    private boolean policyAccepted;
}
