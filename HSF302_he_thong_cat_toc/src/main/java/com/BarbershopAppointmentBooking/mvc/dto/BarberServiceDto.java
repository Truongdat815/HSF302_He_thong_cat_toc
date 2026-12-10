package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberServiceId;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BarberServiceDto {
    private Long barberId;
    private Long serviceId;

    public static BarberServiceDto convertToDto(BarberService entity) {
        if (entity == null) {
            return null;
        }

        BarberServiceDto dto = new BarberServiceDto();
        BarberServiceId key = entity.getId();
        dto.barberId = key == null ? null : key.getBarberId();
        if (dto.barberId == null && entity.getBarber() != null) {
            dto.barberId = entity.getBarber().getId();
        }
        dto.serviceId = key == null ? null : key.getServiceId();
        if (dto.serviceId == null && entity.getService() != null) {
            dto.serviceId = entity.getService().getId();
        }
        return dto;
    }

    public BarberService convertToEntity(EntityManager entityManager) {
        BarberService entity = new BarberService();
        BarberServiceId key = new BarberServiceId();
        key.setBarberId(barberId);
        entity.setBarber(DtoReferences.reference(entityManager, Barber.class, barberId));
        key.setServiceId(serviceId);
        entity.setService(DtoReferences.reference(entityManager, Service.class, serviceId));
        entity.setId(key);
        return entity;
    }
}
