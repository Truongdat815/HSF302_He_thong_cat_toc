package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberSchedule;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BarberScheduleRepository extends JpaRepository<BarberSchedule, Long> {
    @Query("""
            from BarberSchedule s where s.barber.branch.id=:branchId and s.type='BOOKING' and s.status='ACTIVE'
              and s.startsAt<:end and s.endsAt>:start
            """)
    List<BarberSchedule> findActiveBookingsForBranch(Long branchId, OffsetDateTime start, OffsetDateTime end);

    Optional<BarberSchedule> findByAppointmentDetailId(Long appointmentDetailId);

    @Query("SELECT bs FROM BarberSchedule bs WHERE bs.barber.id = :barberId AND bs.status = 'ACTIVE' AND bs.type = 'WORKING' AND bs.startsAt < :rangeEnd AND bs.endsAt > :rangeStart ORDER BY bs.startsAt ASC")
    List<BarberSchedule> findActiveWorkingSchedules(@Param("barberId") Long barberId,
                                                    @Param("rangeStart") OffsetDateTime rangeStart,
                                                    @Param("rangeEnd") OffsetDateTime rangeEnd);

    @Query("SELECT bs FROM BarberSchedule bs WHERE bs.barber.id = :barberId AND bs.status = 'ACTIVE' AND bs.type IN :blockingTypes AND bs.startsAt < :endsAt AND bs.endsAt > :startsAt")
    List<BarberSchedule> findOverlappingBlockingSchedules(@Param("barberId") Long barberId,
                                                          @Param("blockingTypes") Collection<String> blockingTypes,
                                                          @Param("startsAt") OffsetDateTime startsAt,
                                                          @Param("endsAt") OffsetDateTime endsAt);

    @Query("SELECT bs FROM BarberSchedule bs WHERE bs.barber.id = :barberId AND bs.status = 'ACTIVE' AND bs.type IN :blockingTypes AND bs.startsAt < :endsAt AND bs.endsAt > :startsAt AND (bs.appointmentDetail IS NULL OR bs.appointmentDetail.id <> :excludeDetailId)")
    List<BarberSchedule> findOverlappingBlockingSchedulesExcludingDetail(@Param("barberId") Long barberId,
                                                                         @Param("blockingTypes") Collection<String> blockingTypes,
                                                                         @Param("startsAt") OffsetDateTime startsAt,
                                                                         @Param("endsAt") OffsetDateTime endsAt,
                                                                         @Param("excludeDetailId") Long excludeDetailId);

    @Query("from BarberSchedule s where s.scheduleTemplate.id=:id and s.startsAt=:start")
    List<BarberSchedule> findByTemplateAndStart(@Param("id") Long id, @Param("start") OffsetDateTime start);

    @Query("from BarberSchedule s where s.barber.branch.id=:id and s.status='ACTIVE' and s.type in ('WORKING','BOOKING') and s.endsAt>:cutoff")
    List<BarberSchedule> findActiveWorkingAndBookingsForBranchAfter(@Param("id") Long id, @Param("cutoff") OffsetDateTime cutoff);

    @Query("from BarberSchedule s where s.barber.id=:id and s.status='ACTIVE' and s.scheduleTemplate is not null and s.endsAt>:from")
    List<BarberSchedule> findGeneratedAfter(@Param("id") Long id, @Param("from") OffsetDateTime from);

    @Query("from BarberSchedule s where s.barber.id=:id and s.status='ACTIVE' and s.type='BOOKING' and s.endsAt>:from")
    List<BarberSchedule> findActiveBookingsAfter(@Param("id") Long id, @Param("from") OffsetDateTime from);

    @Query("from BarberSchedule s where s.barberLeave.id=:id and s.status='ACTIVE'")
    List<BarberSchedule> findActiveByLeave(@Param("id") Long id);

    @Query("from BarberSchedule s where s.barber.id=:barber and s.type='BOOKING' and s.status='ACTIVE' and s.appointmentDetail.id<>:detail and s.endsAt=:start and s.appointmentDetail.appointmentSchedule.appointmentService.appointment.id=:appointment")
    List<BarberSchedule> findPreviousBooking(@Param("barber") Long barber, @Param("detail") Long detail, @Param("start") OffsetDateTime start, @Param("appointment") Long appointment);

    @Query("from BarberSchedule s where s.appointmentDetail.appointmentSchedule.appointmentService.appointment.id=:id and s.type='BOOKING' and s.status='ACTIVE'")
    List<BarberSchedule> findActiveBookingsForAppointment(@Param("id") Long id);

    @Query("from BarberSchedule s where s.appointmentDetail.id=:id and s.type='BOOKING' and s.status='ACTIVE'")
    List<BarberSchedule> findActiveBookingByDetail(@Param("id") Long id);

    @Query("from BarberSchedule s where s.barber.id=:id and s.status='ACTIVE' and s.startsAt<:end and s.endsAt>:start order by s.startsAt")
    List<BarberSchedule> findActiveInRange(@Param("id") Long id, @Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);
}
