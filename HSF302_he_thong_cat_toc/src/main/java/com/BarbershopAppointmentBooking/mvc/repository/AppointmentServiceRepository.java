package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AppointmentServiceRepository extends JpaRepository<AppointmentService, Long> {
    List<AppointmentService> findByAppointmentIdOrderByLineNoAsc(Long appointmentId);

    @Query("from AppointmentService s where s.appointment.id=:id")
    List<AppointmentService> findForAppointment(@Param("id") Long id);
}
