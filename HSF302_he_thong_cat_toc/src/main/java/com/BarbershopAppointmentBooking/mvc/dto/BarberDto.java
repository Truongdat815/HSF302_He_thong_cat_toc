package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
public class BarberDto {
    /** Shared primary key of the profile and its account. */
    private Long id;
    private Long branchId;
    private Long barberLevelId;
    private String avatarUrl;
    private String bio;
    private LocalDate careerStartedOn;
    private String instagramUrl;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static BarberDto convertToDto(Barber entity) {
        if (entity == null) {
            return null;
        }

        BarberDto dto = new BarberDto();
        dto.id = entity.getId();
        if (dto.id == null && entity.getAccount() != null) {
            dto.id = entity.getAccount().getId();
        }
        dto.branchId = entity.getBranch() == null ? null : entity.getBranch().getId();
        dto.barberLevelId = entity.getBarberLevel() == null ? null : entity.getBarberLevel().getId();
        dto.avatarUrl = entity.getAvatarUrl();
        dto.bio = entity.getBio();
        dto.careerStartedOn = entity.getCareerStartedOn();
        dto.instagramUrl = entity.getInstagramUrl();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Barber convertToEntity(EntityManager entityManager) {
        Barber entity = new Barber();
        entity.setId(id);
        entity.setAccount(DtoReferences.reference(entityManager, Account.class, id));
        entity.setBranch(DtoReferences.reference(entityManager, Branch.class, branchId));
        entity.setBarberLevel(DtoReferences.reference(entityManager, BarberLevel.class, barberLevelId));
        entity.setAvatarUrl(avatarUrl);
        entity.setBio(bio);
        entity.setCareerStartedOn(careerStartedOn);
        entity.setInstagramUrl(instagramUrl);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
