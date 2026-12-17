package com.BarbershopAppointmentBooking.mvc.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

/** Read-only view DTOs for the notification outbox and batch dispatch summary. */
public final class NotificationViews {
    private NotificationViews() {}

    public record DispatchSummary(
            int processedCount,
            int sentCount,
            int cancelledCount,
            int requeuedCount,
            int failedCount
    ) {}

    public record NotificationRow(
            Long id,
            Long appointmentId,
            String appointmentCode,
            String contactName,
            Long appointmentScheduleId,
            String serviceName,
            OffsetDateTime scheduleStartsAt,
            String scheduleStatus,
            String channel,
            String type,
            String destination,
            String payload,
            OffsetDateTime scheduledAt,
            OffsetDateTime sentAt,
            String status,
            int attemptCount,
            String idempotencyKey,
            String providerReference,
            String lastError,
            OffsetDateTime createdAt
    ) {}

    public record AdminPageData(
            long pendingCount,
            long sentCount,
            long failedCount,
            long cancelledCount,
            List<NotificationRow> notifications,
            int page,
            int totalPages,
            long totalNotifications
    ) {}
}
