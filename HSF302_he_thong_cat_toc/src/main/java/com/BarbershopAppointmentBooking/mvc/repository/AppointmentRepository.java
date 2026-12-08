package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    Optional<Appointment> findByAppointmentCode(String appointmentCode);

    boolean existsByAppointmentCode(String appointmentCode);

    List<Appointment> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Appointment> findByCustomerIdAndStatusOrderByCreatedAtDesc(Long customerId, String status);

    List<Appointment> findByBranchIdOrderByCreatedAtDesc(Long branchId);

    List<Appointment> findByStatusOrderByCreatedAtDesc(String status);

    List<Appointment> findByBranchIdAndStatusOrderByCreatedAtDesc(Long branchId, String status);

    List<Appointment> findAllByOrderByCreatedAtDesc();
}
