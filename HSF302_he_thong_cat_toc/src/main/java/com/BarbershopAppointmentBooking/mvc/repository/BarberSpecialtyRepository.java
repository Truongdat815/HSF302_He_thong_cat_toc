package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberSpecialty;
import com.BarbershopAppointmentBooking.mvc.entity.BarberSpecialtyId;
import java.util.Collection;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BarberSpecialtyRepository extends JpaRepository<BarberSpecialty, BarberSpecialtyId> {
    @EntityGraph(attributePaths = "specialty")
    List<BarberSpecialty> findByIdBarberIdIn(Collection<Long> barberIds);
    List<BarberSpecialty> findByIdBarberId(Long barberId);
}
