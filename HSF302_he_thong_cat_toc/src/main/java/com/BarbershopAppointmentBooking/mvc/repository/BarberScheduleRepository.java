package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BarberScheduleRepository extends JpaRepository<BarberSchedule, Long> {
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
}
