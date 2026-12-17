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

    @Scheduled(fixedDelayString = "${booking.auto-noshow.delay-ms:300000}", initialDelayString = "${booking.auto-noshow.initial-delay-ms:15000}")
    public void expirePastDayNoShows() {
        try {
            int count = bookingService.expirePastDayNoShows();
            if (count > 0) {
                log.info("Auto-marked {} past-day appointment(s) as NO_SHOW", count);
            }
        } catch (RuntimeException ex) {
            log.error("Auto-NO_SHOW sweep failed", ex);
        }
    }
}
