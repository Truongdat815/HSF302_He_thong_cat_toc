package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
public class ServiceLevelPriceDto {
    private Long id;
    private Long serviceId;
    private Long barberLevelId;
    private BigDecimal price;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ServiceLevelPriceDto convertToDto(ServiceLevelPrice entity) {
        if (entity == null) {
            return null;
        }

        ServiceLevelPriceDto dto = new ServiceLevelPriceDto();
        dto.id = entity.getId();
        dto.serviceId = entity.getService() == null ? null : entity.getService().getId();
        dto.barberLevelId = entity.getBarberLevel() == null ? null : entity.getBarberLevel().getId();
        dto.price = entity.getPrice();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public ServiceLevelPrice convertToEntity(EntityManager entityManager) {
        ServiceLevelPrice entity = new ServiceLevelPrice();
        entity.setId(id);
        entity.setService(DtoReferences.reference(entityManager, Service.class, serviceId));
        entity.setBarberLevel(DtoReferences.reference(entityManager, BarberLevel.class, barberLevelId));
        entity.setPrice(price);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
