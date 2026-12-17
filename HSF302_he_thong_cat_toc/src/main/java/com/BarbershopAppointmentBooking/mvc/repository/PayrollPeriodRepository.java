package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.PayrollPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PayrollPeriodRepository extends JpaRepository<PayrollPeriod, Long> {
    Optional<PayrollPeriod> findByBranchIdAndStatus(Long branchId, String status);
    Optional<PayrollPeriod> findByBranchIdAndPayrollMonth(Long branchId, java.time.LocalDate month);
    Optional<PayrollPeriod> findFirstByBranchIdOrderByEndsAtDesc(Long branchId);
}
