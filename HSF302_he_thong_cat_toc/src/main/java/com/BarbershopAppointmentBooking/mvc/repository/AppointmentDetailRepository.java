package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;

@Repository
public interface AppointmentDetailRepository extends JpaRepository<AppointmentDetail, Long> {
    @Query("""
            from AppointmentDetail d join fetch d.appointmentSchedule s join fetch s.appointmentService l
            where l.id=:line and l.status='COMPLETED' and d.status='COMPLETED'
                and not exists (select 1 from AppointmentSchedule part where part.appointmentService=l
                                and part.status <> 'COMPLETED'
                                and (l.appointment.status <> 'CANCELLED' or part.status <> 'CANCELLED'))
              and d.id = (select min(x.id) from AppointmentDetail x where x.appointmentSchedule=s and x.status='COMPLETED')
              and not exists (select 1 from BarberCommission c where c.detail.appointmentSchedule=s)
            """)
    List<AppointmentDetail> findCompletedUncreditedParts(Long line);

    interface BarberServiceTime {
        Long getBarberId();
        OffsetDateTime getStartsAt();
        OffsetDateTime getEndsAt();
    }

    @Query("""
            select d.barber.id as barberId, d.startsAt as startsAt, d.endsAt as endsAt
            from AppointmentDetail d
            where d.barber.id in :barberIds and d.startsAt < :to and d.endsAt > :from
              and d.status in ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS', 'COMPLETED')
            """)
    List<BarberServiceTime> findBarberServiceTimes(@Param("barberIds") Collection<Long> barberIds,
                                                 @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);


    interface OpenBarberAppointment {
        Long getAppointmentId();
        String getAppointmentCode();
        String getStatus();
        Long getServiceId();
    }

    @Query("""
            select distinct a.id as appointmentId, a.appointmentCode as appointmentCode,
                   a.status as status, stage.service.id as serviceId
            from AppointmentDetail d
            join d.appointmentSchedule s
            join s.serviceStage stage
            join s.appointmentService line
            join line.appointment a
            where d.barber.id = :barberId
              and d.status in :statuses and s.status in :statuses
              and line.status in :statuses and a.status in :statuses
            order by a.appointmentCode, a.id
            """)
    List<OpenBarberAppointment> findOpenAppointmentsForBarber(@Param("barberId") Long barberId,
                                                              @Param("statuses") Collection<String> statuses);

    interface BarberCompletionProjection {
        Long getBarberId();
        long getCompletedAppointments();
    }

    boolean existsByBarberIdAndEndsAtAfterAndStatusIn(Long barberId, OffsetDateTime now,
                                                      java.util.Collection<String> statuses);
    List<AppointmentDetail> findByAppointmentScheduleIdOrderByStartsAtAsc(Long appointmentScheduleId);

    List<AppointmentDetail> findByAppointmentScheduleAppointmentServiceAppointmentIdOrderByStartsAtAsc(Long appointmentId);

    List<AppointmentDetail> findByBarberIdOrderByStartsAtAsc(Long barberId);

    @Query("""
            select d.barber.id as barberId, count(distinct a.id) as completedAppointments
            from AppointmentDetail d
            join d.appointmentSchedule s
            join s.appointmentService aps
            join aps.appointment a
            where d.status = 'COMPLETED'
              and d.startsAt >= :from
              and d.startsAt < :to
            group by d.barber.id
            """)
    List<BarberCompletionProjection> countCompletedAppointmentsByBarberInPeriod(@Param("from") OffsetDateTime from,
                                                                                @Param("to") OffsetDateTime to);

    @Query("""
            select d.barber.id as barberId, count(distinct a.id) as completedAppointments
            from AppointmentDetail d
            join d.appointmentSchedule s
            join s.appointmentService aps
            join aps.appointment a
            where d.status = 'COMPLETED'
              and d.startsAt >= :from
              and d.startsAt < :to
              and a.branch.id = :branchId
            group by d.barber.id
            """)
    List<BarberCompletionProjection> countCompletedAppointmentsByBarberInPeriodAndBranch(@Param("from") OffsetDateTime from,
                                                                                         @Param("to") OffsetDateTime to,
                                                                                         @Param("branchId") Long branchId);

    @Query("from AppointmentDetail d where d.appointmentSchedule.appointmentService.appointment.branch.id=:branch and d.status in ('PENDING','CONFIRMED','IN_PROGRESS') and (d.endsAt>:now or d.status='IN_PROGRESS')")
    List<AppointmentDetail> findLiveForBranch(@Param("branch") Long branch, @Param("now") OffsetDateTime now);

    @Query("from AppointmentDetail d where d.appointmentSchedule.appointmentService.appointment.id=:id")
    List<AppointmentDetail> findForAppointment(@Param("id") Long id);

    @Query("from AppointmentDetail d where d.barber.id=:id and d.startsAt<:end and d.endsAt>:start order by d.startsAt,d.id")
    List<AppointmentDetail> findForBarberInRange(@Param("id") Long id, @Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    @Query("from AppointmentDetail d where d.id=:detail and d.barber.id=:barber")
    List<AppointmentDetail> findOwnedTask(@Param("detail") Long detail, @Param("barber") Long barber);

    @Query("from AppointmentDetail d where d.barber.id=:barber and d.status='IN_PROGRESS' and d.id<>:id")
    List<AppointmentDetail> findOtherInProgress(@Param("barber") Long barber, @Param("id") Long id);

    @Query("from AppointmentDetail d where d.appointmentSchedule.id=:id")
    List<AppointmentDetail> findForVisit(@Param("id") Long id);
}
