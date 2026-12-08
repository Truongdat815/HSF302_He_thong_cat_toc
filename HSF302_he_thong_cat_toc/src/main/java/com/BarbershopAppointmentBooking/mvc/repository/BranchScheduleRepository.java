package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BranchSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface BranchScheduleRepository extends JpaRepository<BranchSchedule, Long> {
    @Query("SELECT bs FROM BranchSchedule bs WHERE bs.branch.id = :branchId AND bs.status = 'ACTIVE' AND bs.startsAt < :rangeEnd AND bs.endsAt > :rangeStart ORDER BY bs.startsAt ASC")
    List<BranchSchedule> findActiveSchedulesInRange(@Param("branchId") Long branchId,
                                                    @Param("rangeStart") OffsetDateTime rangeStart,
                                                    @Param("rangeEnd") OffsetDateTime rangeEnd);
}
