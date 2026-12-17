package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import org.springframework.data.repository.query.Param;

@Repository
public interface AppointmentScheduleRepository extends JpaRepository<AppointmentSchedule, Long> {
    List<AppointmentSchedule> findByAppointmentServiceIdIn(List<Long> lineIds);

    @Modifying
    @Query("update AppointmentSchedule s set s.commissionBaseAmount=:amount where s.serviceStage.id=:stageId and s.commissionBaseAmount is null")
    int fillMissingCommissionBase(Long stageId, java.math.BigDecimal amount);
    boolean existsByServiceStageId(Long serviceStageId);
    List<AppointmentSchedule> findByAppointmentServiceIdOrderByStartsAtAsc(Long appointmentServiceId);

    List<AppointmentSchedule> findByAppointmentServiceAppointmentIdOrderByStartsAtAsc(Long appointmentId);

    @Query("from AppointmentSchedule s where s.appointmentService.appointment.id=:id")
    List<AppointmentSchedule> findForAppointment(@Param("id") Long id);

    @Query("from AppointmentSchedule s where s.appointmentService.id=:line and s.serviceStage.sequenceOrder<:sequence and s.status not in ('COMPLETED','CANCELLED','REJECTED')")
    List<AppointmentSchedule> findIncompletePreviousStages(@Param("line") Long line, @Param("sequence") Integer sequence);

    @Query("from AppointmentSchedule s where s.appointmentService.id=:id")
    List<AppointmentSchedule> findForServiceLine(@Param("id") Long id);

    @Query("""
            select count(s) > 0 from AppointmentSchedule s
            join s.appointmentService aps
            join aps.appointment a
            where a.customer.id = :customerId
              and (:excludeAppointmentId is null or a.id <> :excludeAppointmentId)
              and a.status in ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS')
              and s.status not in ('COMPLETED', 'CANCELLED', 'REJECTED')
              and s.startsAt < :endsAt
              and s.endsAt > :startsAt
            """)
    boolean existsActiveCustomerOverlap(
            @Param("customerId") Long customerId,
            @Param("excludeAppointmentId") Long excludeAppointmentId,
            @Param("startsAt") java.time.OffsetDateTime startsAt,
            @Param("endsAt") java.time.OffsetDateTime endsAt);
}
