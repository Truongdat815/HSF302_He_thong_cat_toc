package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface ServiceLevelPriceRepository extends JpaRepository<ServiceLevelPrice, Long> {
    Optional<ServiceLevelPrice> findByServiceIdAndBarberLevelIdAndStatus(Long serviceId, Long barberLevelId, String status);

    Optional<ServiceLevelPrice> findByServiceIdAndBarberLevelId(Long serviceId, Long barberLevelId);
    List<ServiceLevelPrice> findByBarberLevelIdAndStatus(Long barberLevelId, String status);

    @EntityGraph(attributePaths = {"service", "barberLevel"})
    List<ServiceLevelPrice> findAllByOrderByIdAsc();

    @Query("select p.barberLevel.id from ServiceLevelPrice p where p.id = :id")
    Optional<Long> findLevelIdById(@Param("id") Long id);
}
