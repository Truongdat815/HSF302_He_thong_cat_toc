package com.BarbershopAppointmentBooking.mvc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class BarberAppointmentConflictDto {
    private final Long appointmentId;
    private final String appointmentCode;
    private final String status;
    private final List<Long> serviceIds;

    public String getStatusLabel() {
        return switch (status) {
            case "PENDING" -> "Chờ xác nhận";
            case "CONFIRMED" -> "Đã xác nhận";
            case "IN_PROGRESS" -> "Đang phục vụ";
            default -> status;
        };
    }
}
