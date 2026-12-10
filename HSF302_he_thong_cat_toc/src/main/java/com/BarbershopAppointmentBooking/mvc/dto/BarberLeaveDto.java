package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLeave;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class BarberLeaveDto {
    private Long id;
    private Long barberId;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private String reason;
    private String status;
    private Long reviewedById;
    private OffsetDateTime reviewedAt;
    private String decisionNote;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static BarberLeaveDto convertToDto(BarberLeave entity) {
        if (entity == null) {
            return null;
        }

        BarberLeaveDto dto = new BarberLeaveDto();
        dto.id = entity.getId();
        dto.barberId = entity.getBarber() == null ? null : entity.getBarber().getId();
        dto.startsAt = entity.getStartsAt();
        dto.endsAt = entity.getEndsAt();
        dto.reason = entity.getReason();
        dto.status = entity.getStatus();
        dto.reviewedById = entity.getReviewedBy() == null ? null : entity.getReviewedBy().getId();
        dto.reviewedAt = entity.getReviewedAt();
        dto.decisionNote = entity.getDecisionNote();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public BarberLeave convertToEntity(EntityManager entityManager) {
        BarberLeave entity = new BarberLeave();
        entity.setId(id);
        entity.setBarber(DtoReferences.reference(entityManager, Barber.class, barberId));
        entity.setStartsAt(startsAt);
        entity.setEndsAt(endsAt);
        entity.setReason(reason);
        entity.setStatus(status);
        entity.setReviewedBy(DtoReferences.reference(entityManager, Admin.class, reviewedById));
        entity.setReviewedAt(reviewedAt);
        entity.setDecisionNote(decisionNote);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
