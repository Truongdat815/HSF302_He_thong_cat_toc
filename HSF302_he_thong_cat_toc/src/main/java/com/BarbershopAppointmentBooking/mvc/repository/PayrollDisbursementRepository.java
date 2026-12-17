package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.PayrollDisbursement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PayrollDisbursementRepository extends JpaRepository<PayrollDisbursement, Long> {
    Optional<PayrollDisbursement> findByBranchIdAndBarberIdAndReference(Long branchId, Long barberId, String reference);
    List<PayrollDisbursement> findByBranchIdAndBarberIdOrderByPaidAtDescIdDesc(Long branchId, Long barberId);
}
