package com.BarbershopAppointmentBooking.mvc.config;

import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AppointmentNoShowScheduler {
    private static final Logger log = LoggerFactory.getLogger(AppointmentNoShowScheduler.class);
    private final BookingService bookingService;

    public AppointmentNoShowScheduler(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${booking.auto-noshow.delay-ms:60000}", initialDelayString = "${booking.auto-noshow.initial-delay-ms:15000}")
    public void cancelExpiredAppointments() {
        // Each call uses its own transaction so one failed cancellation cannot roll back the batch.
        for (Long id : bookingService.findExpiredAppointmentIds()) {
            try {
                if (bookingService.cancelIfExpired(id)) {
                    log.info("Auto-cancelled overdue appointment {}", id);
                }
            } catch (RuntimeException ex) {
                log.error("Could not auto-cancel overdue appointment {}", id, ex);
            }
        }
    }
}
