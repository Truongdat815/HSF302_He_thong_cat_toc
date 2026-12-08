package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class NotificationDto {
    private Long id;
    private Long appointmentScheduleId;
    private String channel;
    private String type;
    private String destination;
    private String payload;
    private OffsetDateTime scheduledAt;
    private OffsetDateTime sentAt;
    private String status;
    private Integer attemptCount;
    private String idempotencyKey;
    private String providerReference;
    private String lastError;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static NotificationDto convertToDto(Notification entity) {
        if (entity == null) {
            return null;
        }

        NotificationDto dto = new NotificationDto();
        dto.id = entity.getId();
        dto.appointmentScheduleId = entity.getAppointmentSchedule() == null ? null : entity.getAppointmentSchedule().getId();
        dto.channel = entity.getChannel();
        dto.type = entity.getType();
        dto.destination = entity.getDestination();
        dto.payload = entity.getPayload();
        dto.scheduledAt = entity.getScheduledAt();
        dto.sentAt = entity.getSentAt();
        dto.status = entity.getStatus();
        dto.attemptCount = entity.getAttemptCount();
        dto.idempotencyKey = entity.getIdempotencyKey();
        dto.providerReference = entity.getProviderReference();
        dto.lastError = entity.getLastError();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Notification convertToEntity(EntityManager entityManager) {
        Notification entity = new Notification();
        entity.setId(id);
        entity.setAppointmentSchedule(DtoReferences.reference(entityManager, AppointmentSchedule.class, appointmentScheduleId));
        entity.setChannel(channel);
        entity.setType(type);
        entity.setDestination(destination);
        entity.setPayload(payload);
        entity.setScheduledAt(scheduledAt);
        entity.setSentAt(sentAt);
        entity.setStatus(status);
        entity.setAttemptCount(attemptCount);
        entity.setIdempotencyKey(idempotencyKey);
        entity.setProviderReference(providerReference);
        entity.setLastError(lastError);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
