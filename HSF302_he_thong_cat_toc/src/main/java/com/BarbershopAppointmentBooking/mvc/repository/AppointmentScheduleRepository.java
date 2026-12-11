package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AppointmentScheduleRepository extends JpaRepository<AppointmentSchedule, Long> {
    boolean existsByServiceStageId(Long serviceStageId);
    List<AppointmentSchedule> findByAppointmentServiceIdOrderByStartsAtAsc(Long appointmentServiceId);

    List<AppointmentSchedule> findByAppointmentServiceAppointmentIdOrderByStartsAtAsc(Long appointmentId);

    @Query("from AppointmentSchedule s where s.appointmentService.appointment.id=:id")
    List<AppointmentSchedule> findForAppointment(@Param("id") Long id);

    @Query("from AppointmentSchedule s where s.appointmentService.id=:line and s.serviceStage.sequenceOrder<:sequence and s.status not in ('COMPLETED','CANCELLED','REJECTED')")
    List<AppointmentSchedule> findIncompletePreviousStages(@Param("line") Long line, @Param("sequence") Integer sequence);

    @Query("from AppointmentSchedule s where s.appointmentService.id=:id")
    List<AppointmentSchedule> findForServiceLine(@Param("id") Long id);
}
