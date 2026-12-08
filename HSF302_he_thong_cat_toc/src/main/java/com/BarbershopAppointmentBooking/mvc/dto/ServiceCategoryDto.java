package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class ServiceCategoryDto {
    private Long id;
    private String name;
    private String description;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ServiceCategoryDto convertToDto(ServiceCategory entity) {
        if (entity == null) {
            return null;
        }

        ServiceCategoryDto dto = new ServiceCategoryDto();
        dto.id = entity.getId();
        dto.name = entity.getName();
        dto.description = entity.getDescription();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public ServiceCategory convertToEntity() {
        ServiceCategory entity = new ServiceCategory();
        entity.setId(id);
        entity.setName(name);
        entity.setDescription(description);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
