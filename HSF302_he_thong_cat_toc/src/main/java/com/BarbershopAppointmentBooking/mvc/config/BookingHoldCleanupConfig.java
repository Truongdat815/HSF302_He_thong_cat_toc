package com.BarbershopAppointmentBooking.mvc.config;

import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
public class BookingHoldCleanupConfig {
    private static final Logger log = LoggerFactory.getLogger(BookingHoldCleanupConfig.class);
    private final ScheduleService scheduleService;

    public BookingHoldCleanupConfig(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @Scheduled(fixedDelayString = "${schedule.hold-cleanup-ms:60000}", initialDelay = 60000)
    public void cleanUp() {
        for (var branch : scheduleService.getBranches()) {
            try {
                scheduleService.expireBookingHolds(branch.getId());
            } catch (RuntimeException ex) {
                log.error("Could not expire booking holds for branch {}", branch.getId(), ex);
            }
        }
    }
}
