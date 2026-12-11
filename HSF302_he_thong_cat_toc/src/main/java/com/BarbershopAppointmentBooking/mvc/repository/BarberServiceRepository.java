package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberServiceId;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BarberServiceRepository extends JpaRepository<BarberService, BarberServiceId> {
    boolean existsByIdBarberIdAndIdServiceId(Long barberId, Long serviceId);

    List<BarberService> findByIdServiceId(Long serviceId);

    List<BarberService> findByIdBarberId(Long barberId);

    @EntityGraph(attributePaths = "service")
    List<BarberService> findByIdBarberIdIn(Collection<Long> barberIds);

    @Query("from BarberService b where b.barber.id=:barber and b.service.id=:service")
    List<BarberService> findForBarberAndService(@Param("barber") Long barber, @Param("service") Long service);
}
