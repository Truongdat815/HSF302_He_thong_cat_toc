package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BranchDailyRoster;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchDailyRosterRepository extends JpaRepository<BranchDailyRoster, Long> {
    List<BranchDailyRoster> findByBranchIdAndDateBetweenOrderByDate(Long branchId, LocalDate from, LocalDate to);
}
