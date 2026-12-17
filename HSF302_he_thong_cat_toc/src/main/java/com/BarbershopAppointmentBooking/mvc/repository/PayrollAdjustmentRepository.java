package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.PayrollAdjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PayrollAdjustmentRepository extends JpaRepository<PayrollAdjustment, Long> {
    List<PayrollAdjustment> findByBarberCommissionIdIn(List<Long> ids);
    boolean existsByPayrollDisbursementId(Long disbursementId);
}
