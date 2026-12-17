package com.BarbershopAppointmentBooking.mvc.exception;

import com.BarbershopAppointmentBooking.mvc.dto.response.BarberAppointmentConflictDto;
import lombok.Getter;

import java.util.List;
import java.util.stream.Collectors;

@Getter
public class BarberAppointmentConflictException extends CatalogValidationException {
    private final String summary;
    private final List<BarberAppointmentConflictDto> appointments;

    public BarberAppointmentConflictException(String summary, List<BarberAppointmentConflictDto> appointments) {
        super(summary + " Có " + appointments.size() + " đơn đang vướng: "
                + appointments.stream().map(BarberAppointmentConflictDto::getAppointmentCode)
                .collect(Collectors.joining(", ")) + ".");
        this.summary = summary;
        this.appointments = List.copyOf(appointments);
    }
}
