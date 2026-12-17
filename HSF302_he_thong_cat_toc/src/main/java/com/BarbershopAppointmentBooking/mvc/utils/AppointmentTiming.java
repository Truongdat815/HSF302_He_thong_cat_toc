package com.BarbershopAppointmentBooking.mvc.utils;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Set;

public final class AppointmentTiming {
    private AppointmentTiming() {}

    public static final Duration AUTO_CANCEL_DELAY = Duration.ofHours(2);
    public static final Set<String> OPEN = Set.of("PENDING", "CONFIRMED", "CHECKED_IN", "IN_PROGRESS");

    public static boolean overdue(String status, OffsetDateTime lastEnd, OffsetDateTime now) {
        return status != null && OPEN.contains(status) && lastEnd != null && !now.isBefore(lastEnd);
    }
}
