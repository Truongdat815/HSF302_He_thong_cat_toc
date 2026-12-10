package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppointmentScheduleRepository extends JpaRepository<AppointmentSchedule, Long> {
    boolean existsByServiceStageId(Long serviceStageId);
    List<AppointmentSchedule> findByAppointmentServiceIdOrderByStartsAtAsc(Long appointmentServiceId);

    List<AppointmentSchedule> findByAppointmentServiceAppointmentIdOrderByStartsAtAsc(Long appointmentId);
}
