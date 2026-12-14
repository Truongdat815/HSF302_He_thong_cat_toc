package com.BarbershopAppointmentBooking.mvc.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppointmentScheduleViewDto {
    private Long scheduleId;
    private Long appointmentDetailId;
    private String detailStatus;
    private Long appointmentServiceId;
    private Long serviceId;
    private String serviceName;
    private Long serviceStageId;
    private String stageName;
    private Integer sequenceOrder;
    private Long barberId;
    private String barberName;
    private Boolean barberRequested;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private String status;
    private BigDecimal agreedPrice;
    private Integer durationMinutes;
    private Boolean combo;
    private Boolean comboPrimaryAction;
}
