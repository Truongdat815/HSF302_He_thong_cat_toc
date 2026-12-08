package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberServiceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BarberServiceRepository extends JpaRepository<BarberService, BarberServiceId> {
    boolean existsByIdBarberIdAndIdServiceId(Long barberId, Long serviceId);

    List<BarberService> findByIdServiceId(Long serviceId);

    List<BarberService> findByIdBarberId(Long barberId);
}
