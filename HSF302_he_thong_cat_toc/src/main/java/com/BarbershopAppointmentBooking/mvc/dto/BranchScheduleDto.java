package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.BranchSchedule;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class BranchScheduleDto {
    private Long id;
    private Long branchId;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private String type;
    private String status;
    private String note;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static BranchScheduleDto convertToDto(BranchSchedule entity) {
        if (entity == null) {
            return null;
        }

        BranchScheduleDto dto = new BranchScheduleDto();
        dto.id = entity.getId();
        dto.branchId = entity.getBranch() == null ? null : entity.getBranch().getId();
        dto.startsAt = entity.getStartsAt();
        dto.endsAt = entity.getEndsAt();
        dto.type = entity.getType();
        dto.status = entity.getStatus();
        dto.note = entity.getNote();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public BranchSchedule convertToEntity(EntityManager entityManager) {
        BranchSchedule entity = new BranchSchedule();
        entity.setId(id);
        entity.setBranch(DtoReferences.reference(entityManager, Branch.class, branchId));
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
