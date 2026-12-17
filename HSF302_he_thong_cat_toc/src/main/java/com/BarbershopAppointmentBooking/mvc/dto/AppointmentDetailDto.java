package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class AppointmentDetailDto {
    private Long id;
    private OffsetDateTime completedAt;
    private Long appointmentScheduleId;
    private Long barberId;
    private Boolean barberRequested;
    private String taskDescription;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private String status;
    private String note;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static AppointmentDetailDto convertToDto(AppointmentDetail entity) {
        if (entity == null) {
            return null;
        }

        AppointmentDetailDto dto = new AppointmentDetailDto();
        dto.id = entity.getId();
        dto.appointmentScheduleId = entity.getAppointmentSchedule() == null ? null : entity.getAppointmentSchedule().getId();
        dto.barberId = entity.getBarber() == null ? null : entity.getBarber().getId();
        dto.barberRequested = entity.getBarberRequested();
        dto.taskDescription = entity.getTaskDescription();
        dto.startsAt = entity.getStartsAt();
        dto.endsAt = entity.getEndsAt();
        dto.status = entity.getStatus();
        dto.note = entity.getNote();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        dto.completedAt = entity.getCompletedAt();
        return dto;
    }

    public AppointmentDetail convertToEntity(EntityManager entityManager) {
        AppointmentDetail entity = new AppointmentDetail();
        entity.setId(id);
        entity.setAppointmentSchedule(DtoReferences.reference(entityManager, AppointmentSchedule.class, appointmentScheduleId));
        entity.setBarber(DtoReferences.reference(entityManager, Barber.class, barberId));
        entity.setBarberRequested(barberRequested);
        entity.setTaskDescription(taskDescription);
        entity.setStartsAt(startsAt);
        entity.setEndsAt(endsAt);
        entity.setStatus(status);
        entity.setNote(note);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        entity.setCompletedAt(completedAt);
        return entity;
    }
}
