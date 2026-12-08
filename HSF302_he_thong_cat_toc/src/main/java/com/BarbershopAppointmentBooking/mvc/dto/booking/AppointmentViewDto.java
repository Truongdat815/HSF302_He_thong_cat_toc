package com.BarbershopAppointmentBooking.mvc.dto.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppointmentViewDto {
    private Long appointmentId;
    private String appointmentCode;
    private String status;
    private Long customerId;
    private String contactName;
    private String contactPhone;
    private Long branchId;
    private String branchName;
    private String branchAddress;
    private String note;
    private Integer cancelNoticeMinutes;
    private String cancellationReason;
    private BigDecimal totalPrice;
    private int totalDurationMinutes;
    private boolean canCancelOrReschedule;
    @Builder.Default
    private List<String> serviceNames = new ArrayList<>();
    private String primaryBarberName;
    private Long primaryBarberId;
    private OffsetDateTime firstStartsAt;
    private OffsetDateTime lastEndsAt;
    @Builder.Default
    private List<AppointmentScheduleViewDto> schedules = new ArrayList<>();
    private OffsetDateTime createdAt;
}
