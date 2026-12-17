package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberPayroll;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BarberPayrollRepository extends JpaRepository<BarberPayroll, Long> {
    List<BarberPayroll> findByPayrollPeriodId(Long periodId);
}
