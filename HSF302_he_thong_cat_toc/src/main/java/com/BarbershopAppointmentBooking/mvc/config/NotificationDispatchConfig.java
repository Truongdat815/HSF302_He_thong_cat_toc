package com.BarbershopAppointmentBooking.mvc.config;

import com.BarbershopAppointmentBooking.mvc.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class NotificationDispatchConfig {
    private final NotificationService notificationService;

    @Scheduled(fixedDelayString = "${notification.poll-ms:60000}",
               initialDelayString = "${notification.initial-delay-ms:60000}")
    public void dispatchDueNotifications() {
        try {
            notificationService.processDueNotifications();
        } catch (RuntimeException ex) {
            log.error("Could not dispatch due notifications", ex);
        }
    }
}
