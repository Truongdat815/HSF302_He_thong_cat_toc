package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ServiceLevelPriceRepository extends JpaRepository<ServiceLevelPrice, Long> {
    Optional<ServiceLevelPrice> findByServiceIdAndBarberLevelIdAndStatus(Long serviceId, Long barberLevelId, String status);
}
