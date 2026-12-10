package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLeave;
import com.BarbershopAppointmentBooking.mvc.entity.BarberSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.ScheduleTemplate;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class BarberScheduleDto {
    private Long id;
    private Long barberId;
    private Long appointmentDetailId;
    private Long scheduleTemplateId;
    private Long barberLeaveId;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private String type;
    private String status;
    private String note;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static BarberScheduleDto convertToDto(BarberSchedule entity) {
        if (entity == null) {
            return null;
        }

        BarberScheduleDto dto = new BarberScheduleDto();
        dto.id = entity.getId();
        dto.barberId = entity.getBarber() == null ? null : entity.getBarber().getId();
        dto.appointmentDetailId = entity.getAppointmentDetail() == null ? null : entity.getAppointmentDetail().getId();
        dto.scheduleTemplateId = entity.getScheduleTemplate() == null ? null : entity.getScheduleTemplate().getId();
        dto.barberLeaveId = entity.getBarberLeave() == null ? null : entity.getBarberLeave().getId();
        dto.startsAt = entity.getStartsAt();
        dto.endsAt = entity.getEndsAt();
        dto.type = entity.getType();
        dto.status = entity.getStatus();
        dto.note = entity.getNote();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public BarberSchedule convertToEntity(EntityManager entityManager) {
        BarberSchedule entity = new BarberSchedule();
        entity.setId(id);
        entity.setBarber(DtoReferences.reference(entityManager, Barber.class, barberId));
        entity.setAppointmentDetail(DtoReferences.reference(entityManager, AppointmentDetail.class, appointmentDetailId));
        entity.setScheduleTemplate(DtoReferences.reference(entityManager, ScheduleTemplate.class, scheduleTemplateId));
        entity.setBarberLeave(DtoReferences.reference(entityManager, BarberLeave.class, barberLeaveId));
        entity.setStartsAt(startsAt);
        entity.setEndsAt(endsAt);
        entity.setType(type);
        entity.setStatus(status);
        entity.setNote(note);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
