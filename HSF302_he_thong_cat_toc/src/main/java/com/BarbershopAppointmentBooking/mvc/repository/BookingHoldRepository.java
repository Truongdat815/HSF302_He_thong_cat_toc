package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BookingHold;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingHoldRepository extends JpaRepository<BookingHold, Long> {
    Optional<BookingHold> findByAppointmentId(Long appointmentId);

    List<BookingHold> findByAppointmentIdIn(Collection<Long> appointmentIds);

    @EntityGraph(attributePaths = {"appointment", "appointment.branch", "appointment.customer"})
    List<BookingHold> findByStatusOrderByExpiresAtAsc(String status);

    long countByStatus(String status);

    long countByStatusAndAppointmentBranchId(String status, Long branchId);
}
