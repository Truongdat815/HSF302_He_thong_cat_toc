package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.ScheduleTemplate;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

@Getter
@Setter
public class ScheduleTemplateDto {
    private Long id;
    private Long barberId;
    private Short dayOfWeek;
    private LocalTime startsLocal;
    private LocalTime endsLocal;
    private String type;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ScheduleTemplateDto convertToDto(ScheduleTemplate entity) {
        if (entity == null) {
            return null;
        }

        ScheduleTemplateDto dto = new ScheduleTemplateDto();
        dto.id = entity.getId();
        dto.barberId = entity.getBarber() == null ? null : entity.getBarber().getId();
        dto.dayOfWeek = entity.getDayOfWeek();
        dto.startsLocal = entity.getStartsLocal();
        dto.endsLocal = entity.getEndsLocal();
        dto.type = entity.getType();
        dto.effectiveFrom = entity.getEffectiveFrom();
        dto.effectiveTo = entity.getEffectiveTo();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public ScheduleTemplate convertToEntity(EntityManager entityManager) {
        ScheduleTemplate entity = new ScheduleTemplate();
        entity.setId(id);
        entity.setBarber(DtoReferences.reference(entityManager, Barber.class, barberId));
        entity.setDayOfWeek(dayOfWeek);
        entity.setStartsLocal(startsLocal);
        entity.setEndsLocal(endsLocal);
        entity.setType(type);
        entity.setEffectiveFrom(effectiveFrom);
        entity.setEffectiveTo(effectiveTo);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
