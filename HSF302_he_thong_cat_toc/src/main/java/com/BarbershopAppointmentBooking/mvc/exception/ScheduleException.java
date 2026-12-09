package com.BarbershopAppointmentBooking.mvc.exception;

import java.util.List;

public class ScheduleException extends RuntimeException {
    private final List<Long> affectedDetailIds;
    public ScheduleException(String message) { this(message, List.of()); }
    public ScheduleException(String message, List<Long> affectedDetailIds) {
        super(message);
        this.affectedDetailIds = List.copyOf(affectedDetailIds);
    }
    public List<Long> getAffectedDetailIds() { return affectedDetailIds; }
}
