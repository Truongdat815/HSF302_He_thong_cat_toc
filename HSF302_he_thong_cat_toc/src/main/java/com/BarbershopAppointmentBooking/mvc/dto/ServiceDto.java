package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
public class ServiceDto {
    private Long id;
    private Long branchId;
    private Long serviceCategoryId;
    private String name;
    private String description;
    private BigDecimal basePrice;
    private String imageUrl;
    private Boolean isCombo;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ServiceDto convertToDto(Service entity) {
        if (entity == null) {
            return null;
        }

        ServiceDto dto = new ServiceDto();
        dto.id = entity.getId();
        dto.branchId = entity.getBranch() == null ? null : entity.getBranch().getId();
        dto.serviceCategoryId = entity.getServiceCategory() == null ? null : entity.getServiceCategory().getId();
        dto.name = entity.getName();
        dto.description = entity.getDescription();
        dto.basePrice = entity.getBasePrice();
        dto.imageUrl = entity.getImageUrl();
        dto.isCombo = entity.getIsCombo();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Service convertToEntity(EntityManager entityManager) {
        Service entity = new Service();
        entity.setId(id);
        entity.setBranch(DtoReferences.reference(entityManager, Branch.class, branchId));
        entity.setServiceCategory(DtoReferences.reference(entityManager, ServiceCategory.class, serviceCategoryId));
        entity.setName(name);
        entity.setDescription(description);
        entity.setBasePrice(basePrice);
        entity.setImageUrl(imageUrl);
        entity.setIsCombo(isCombo);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
