package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.PasswordResetToken;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.Objects;

@Getter
@Setter
public class PasswordResetTokenDto {
    private Long id;
    private Long accountId;
    private OffsetDateTime expiresAt;
    private OffsetDateTime usedAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static PasswordResetTokenDto convertToDto(PasswordResetToken entity) {
        if (entity == null) {
            return null;
        }

        PasswordResetTokenDto dto = new PasswordResetTokenDto();
        dto.id = entity.getId();
        dto.accountId = entity.getAccount() == null ? null : entity.getAccount().getId();
        dto.expiresAt = entity.getExpiresAt();
        dto.usedAt = entity.getUsedAt();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    /** The authentication service supplies the stored or newly computed hash. */
    public PasswordResetToken convertToEntity(EntityManager entityManager, String tokenHash) {
        PasswordResetToken entity = new PasswordResetToken();
        entity.setId(id);
        entity.setAccount(DtoReferences.reference(entityManager, Account.class, accountId));
        entity.setTokenHash(Objects.requireNonNull(tokenHash, "tokenHash"));
        entity.setExpiresAt(expiresAt);
        entity.setUsedAt(usedAt);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
