package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
public class ServiceStageDto {
    private Long id;
    private Long serviceId;
    private String name;
    private String description;
    private Integer sequenceOrder;
    private Integer estimatedDurationMinutes;
    private Integer minimumGapMinutes;
    private Boolean isRequired;
    @JsonIgnore
    private BigDecimal commissionBaseAmount;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ServiceStageDto convertToDto(ServiceStage entity) {
        if (entity == null) {
            return null;
        }

        ServiceStageDto dto = new ServiceStageDto();
        dto.id = entity.getId();
        dto.serviceId = entity.getService() == null ? null : entity.getService().getId();
        dto.name = entity.getName();
        dto.description = entity.getDescription();
        dto.sequenceOrder = entity.getSequenceOrder();
        dto.estimatedDurationMinutes = entity.getEstimatedDurationMinutes();
        dto.minimumGapMinutes = entity.getMinimumGapMinutes();
        dto.isRequired = entity.getIsRequired();
        dto.commissionBaseAmount = entity.getCommissionBaseAmount();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public ServiceStage convertToEntity(EntityManager entityManager) {
        ServiceStage entity = new ServiceStage();
        entity.setId(id);
        entity.setService(DtoReferences.reference(entityManager, Service.class, serviceId));
        entity.setName(name);
        entity.setDescription(description);
        entity.setSequenceOrder(sequenceOrder);
        entity.setEstimatedDurationMinutes(estimatedDurationMinutes);
        entity.setMinimumGapMinutes(minimumGapMinutes);
        entity.setIsRequired(isRequired);
        entity.setCommissionBaseAmount(commissionBaseAmount);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
