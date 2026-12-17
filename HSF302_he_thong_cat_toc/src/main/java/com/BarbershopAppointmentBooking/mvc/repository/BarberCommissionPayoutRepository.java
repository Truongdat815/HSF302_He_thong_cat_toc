package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberCommissionPayout;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BarberCommissionPayoutRepository extends JpaRepository<BarberCommissionPayout, Long> {
    List<BarberCommissionPayout> findByCommissionIdIn(List<Long> ids);
    List<BarberCommissionPayout> findByPayrollDisbursementId(Long id);
}
