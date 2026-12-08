package com.BarbershopAppointmentBooking.mvc.exception;

import lombok.Getter;

@Getter
public class BookingException extends RuntimeException {
    private final String code;

    public BookingException(String code, String message) {
        super(message);
        this.code = code;
    }

    public BookingException(String message) {
        this("BOOKING_ERROR", message);
    }
}
