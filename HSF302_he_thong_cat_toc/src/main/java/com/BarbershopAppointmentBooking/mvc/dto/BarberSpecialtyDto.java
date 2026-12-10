package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberSpecialty;
import com.BarbershopAppointmentBooking.mvc.entity.BarberSpecialtyId;
import com.BarbershopAppointmentBooking.mvc.entity.Specialty;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BarberSpecialtyDto {
    private Long barberId;
    private Long specialtyId;

    public static BarberSpecialtyDto convertToDto(BarberSpecialty entity) {
        if (entity == null) {
            return null;
        }

        BarberSpecialtyDto dto = new BarberSpecialtyDto();
        BarberSpecialtyId key = entity.getId();
        dto.barberId = key == null ? null : key.getBarberId();
        if (dto.barberId == null && entity.getBarber() != null) {
            dto.barberId = entity.getBarber().getId();
        }
        dto.specialtyId = key == null ? null : key.getSpecialtyId();
        if (dto.specialtyId == null && entity.getSpecialty() != null) {
            dto.specialtyId = entity.getSpecialty().getId();
        }
        return dto;
    }

    public BarberSpecialty convertToEntity(EntityManager entityManager) {
        BarberSpecialty entity = new BarberSpecialty();
        BarberSpecialtyId key = new BarberSpecialtyId();
        key.setBarberId(barberId);
        entity.setBarber(DtoReferences.reference(entityManager, Barber.class, barberId));
        key.setSpecialtyId(specialtyId);
        entity.setSpecialty(DtoReferences.reference(entityManager, Specialty.class, specialtyId));
        entity.setId(key);
        return entity;
    }
}
