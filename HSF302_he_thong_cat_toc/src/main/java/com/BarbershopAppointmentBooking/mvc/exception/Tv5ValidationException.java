package com.BarbershopAppointmentBooking.mvc.exception;

public class Tv5ValidationException extends RuntimeException {
    public Tv5ValidationException(String message) {
        super(message);
    }

    public Tv5ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
