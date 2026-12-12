package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BranchOpeningHour;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


@Repository
public interface BranchOpeningHourRepository extends JpaRepository<BranchOpeningHour, Long> {

    @Query("from BranchOpeningHour h where h.branch.id=:id order by h.effectiveFrom desc,h.dayOfWeek,h.opensAt")
    List<BranchOpeningHour> findHistoryByBranch(@Param("id") Long id);

    @Query("from BranchOpeningHour h where h.branch.id=:id and h.status='ACTIVE' and h.effectiveFrom<=:to and (h.effectiveTo is null or h.effectiveTo>=:from)")
    List<BranchOpeningHour> findActiveInRange(@Param("id") Long id, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
