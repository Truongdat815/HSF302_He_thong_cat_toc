package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BranchSchedule;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BranchScheduleRepository extends JpaRepository<BranchSchedule, Long> {
    @Query("SELECT bs FROM BranchSchedule bs WHERE bs.branch.id = :branchId AND bs.status = 'ACTIVE' AND bs.startsAt < :rangeEnd AND bs.endsAt > :rangeStart ORDER BY bs.startsAt ASC")
    List<BranchSchedule> findActiveSchedulesInRange(@Param("branchId") Long branchId,
                                                    @Param("rangeStart") OffsetDateTime rangeStart,
                                                    @Param("rangeEnd") OffsetDateTime rangeEnd);

    @Query("from BranchSchedule s where s.branch.id=:id and s.status='ACTIVE' and s.endsAt>:cutoff")
    List<BranchSchedule> findActiveAfter(@Param("id") Long id, @Param("cutoff") OffsetDateTime cutoff);
}
