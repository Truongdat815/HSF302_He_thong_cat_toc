package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberLeave;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface BarberLeaveRepository extends JpaRepository<BarberLeave, Long> {
    List<BarberLeave> findAllByOrderByCreatedAtDesc();
    List<BarberLeave> findByBarberIdOrderByCreatedAtDesc(Long barberId);
}
