package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.CustomerTier;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class CustomerTierDto {
    private Long id;
    private String name;
    private String description;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static CustomerTierDto convertToDto(CustomerTier entity) {
        if (entity == null) {
            return null;
        }

        CustomerTierDto dto = new CustomerTierDto();
        dto.id = entity.getId();
        dto.name = entity.getName();
        dto.description = entity.getDescription();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public CustomerTier convertToEntity() {
        CustomerTier entity = new CustomerTier();
        entity.setId(id);
        entity.setName(name);
        entity.setDescription(description);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
