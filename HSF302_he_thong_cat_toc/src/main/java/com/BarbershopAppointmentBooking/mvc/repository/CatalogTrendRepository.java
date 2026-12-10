package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface CatalogTrendRepository extends Repository<AppointmentService, Long> {
    interface Count {
        Long getItemId();
        long getTotal();
    }

    @Query("""
            select line.service.id as itemId, count(distinct line.appointment.id) as total
            from AppointmentService line
            where line.appointment.createdAt between :since and :now
                and line.appointment.status <> 'CANCELLED' and line.status <> 'CANCELLED'
            group by line.service.id
            """)
    List<Count> services(@Param("since") OffsetDateTime since, @Param("now") OffsetDateTime now);

    @Query("""
            select detail.barber.id as itemId, count(distinct line.appointment.id) as total
            from AppointmentDetail detail join detail.appointmentSchedule schedule join schedule.appointmentService line
            where line.appointment.createdAt between :since and :now and line.appointment.status <> 'CANCELLED'
                and line.status <> 'CANCELLED' and schedule.status <> 'CANCELLED' and detail.status <> 'CANCELLED'
            group by detail.barber.id
            """)
    List<Count> barbers(@Param("since") OffsetDateTime since, @Param("now") OffsetDateTime now);
}
