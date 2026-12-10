package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Certification;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CertificationRepository extends JpaRepository<Certification, Long> {
    List<Certification> findByBarberIdOrderByCreatedAtDescIdDesc(Long barberId);
    Optional<Certification> findByIdAndBarberId(Long id, Long barberId);
}
