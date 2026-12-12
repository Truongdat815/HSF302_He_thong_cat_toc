package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberServiceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Collection;
import org.springframework.data.repository.query.Param;

@Repository
public interface BarberServiceRepository extends JpaRepository<BarberService, BarberServiceId> {
    @Query("""
            select bs.barber.id from BarberService bs where bs.service.id in :serviceIds
            group by bs.barber.id having count(distinct bs.service.id) = :serviceCount
            """)
    List<Long> findBarberIdsWithAllServices(Collection<Long> serviceIds, long serviceCount);

    boolean existsByIdBarberIdAndIdServiceId(Long barberId, Long serviceId);

    List<BarberService> findByIdServiceId(Long serviceId);

    List<BarberService> findByIdBarberId(Long barberId);

    @EntityGraph(attributePaths = "service")
    List<BarberService> findByIdBarberIdIn(Collection<Long> barberIds);

    @Query("from BarberService b where b.barber.id=:barber and b.service.id=:service")
    List<BarberService> findForBarberAndService(@Param("barber") Long barber, @Param("service") Long service);
}
