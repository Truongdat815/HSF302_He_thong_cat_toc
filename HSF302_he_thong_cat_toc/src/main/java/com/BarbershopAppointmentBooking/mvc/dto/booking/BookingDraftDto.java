package com.BarbershopAppointmentBooking.mvc.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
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
public class BookingDraftDto implements Serializable {
    private Long branchId;
    @Builder.Default
    private List<Long> serviceIds = new ArrayList<>();
    private Long barberId;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private String contactName;
    private String contactPhone;
    private String note;
    private BigDecimal depositAmount;
    private boolean reviewPending;
    @Builder.Default
    private List<StageBookingRequestDto> stageBookings = new ArrayList<>();
}
