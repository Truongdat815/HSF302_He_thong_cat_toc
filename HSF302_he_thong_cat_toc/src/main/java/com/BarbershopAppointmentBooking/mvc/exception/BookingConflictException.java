package com.BarbershopAppointmentBooking.mvc.exception;

import com.BarbershopAppointmentBooking.mvc.dto.booking.TimeSlotDto;
import lombok.Getter;

import java.util.Collections;
import java.util.List;

@Getter
public class BookingConflictException extends BookingException {
    private final List<TimeSlotDto> refreshedSlots;

    public BookingConflictException(String message, List<TimeSlotDto> refreshedSlots) {
        super("SLOT_CONFLICT", message);
        this.refreshedSlots = refreshedSlots == null ? Collections.emptyList() : refreshedSlots;
    }
}
