package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.Objects;

@Getter
@Setter
public class AccountDto {
    private Long id;
    private String phone;
    private String fullName;
    private String email;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static AccountDto convertToDto(Account entity) {
        if (entity == null) {
            return null;
        }

        AccountDto dto = new AccountDto();
        dto.id = entity.getId();
        dto.phone = entity.getPhone();
        dto.fullName = entity.getFullName();
        dto.email = entity.getEmail();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    /** The authentication service supplies the stored or newly computed hash. */
    public Account convertToEntity(String passwordHash) {
        Account entity = new Account();
        entity.setId(id);
        entity.setPhone(phone);
        entity.setPasswordHash(Objects.requireNonNull(passwordHash, "passwordHash"));
        entity.setFullName(fullName);
        entity.setEmail(email);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
