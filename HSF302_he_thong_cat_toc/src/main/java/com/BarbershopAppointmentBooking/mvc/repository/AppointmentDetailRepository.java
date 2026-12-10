package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface AppointmentDetailRepository extends JpaRepository<AppointmentDetail, Long> {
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
}
