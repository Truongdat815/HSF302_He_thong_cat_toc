package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BookingHold;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BookingHoldRepository extends JpaRepository<BookingHold, Long> {
    Optional<BookingHold> findByAppointmentId(Long appointmentId);

    List<BookingHold> findByAppointmentIdIn(Collection<Long> appointmentIds);

    @EntityGraph(attributePaths = {"appointment", "appointment.branch", "appointment.customer"})
    List<BookingHold> findByStatusOrderByExpiresAtAsc(String status);

    long countByStatus(String status);

    long countByStatusAndAppointmentBranchId(String status, Long branchId);

    @Query("from BookingHold h where h.appointment.id=:id and h.status='EXPIRED'")
    List<BookingHold> findExpiredForAppointment(@Param("id") Long id);

    @Query("from BookingHold h where h.appointment.branch.id=:id and h.status='WAITING'")
    List<BookingHold> findWaitingForBranch(@Param("id") Long id);
}
