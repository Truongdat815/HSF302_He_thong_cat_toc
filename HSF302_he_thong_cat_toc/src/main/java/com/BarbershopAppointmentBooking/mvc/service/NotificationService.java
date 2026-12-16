package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.NotificationDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.NotificationViews;

import java.time.OffsetDateTime;

/** Service contract for notification outbox enqueue, batch dispatch, and moderation actions. */
public interface NotificationService {
    NotificationDto enqueue(Long appointmentScheduleId, String type);

    NotificationDto enqueue(Long appointmentScheduleId,
                            String type,
                            OffsetDateTime scheduledAt,
                            String idempotencyKey);

    NotificationViews.DispatchSummary processDueNotifications();

    NotificationDto retry(Long notificationId);

    NotificationDto cancel(Long notificationId);

    NotificationViews.AdminPageData getAdminPage(String statusFilter,
                                                 String channelFilter,
                                                 String typeFilter,
                                                 String keyword, int page);
}
