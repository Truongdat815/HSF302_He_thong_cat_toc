package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class AdminDto {
    /** Shared primary key of the profile and its account. */
    private Long id;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static AdminDto convertToDto(Admin entity) {
        if (entity == null) {
            return null;
        }

        AdminDto dto = new AdminDto();
        dto.id = entity.getId();
        if (dto.id == null && entity.getAccount() != null) {
            dto.id = entity.getAccount().getId();
        }
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Admin convertToEntity(EntityManager entityManager) {
        Admin entity = new Admin();
        entity.setId(id);
        entity.setAccount(DtoReferences.reference(entityManager, Account.class, id));
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
