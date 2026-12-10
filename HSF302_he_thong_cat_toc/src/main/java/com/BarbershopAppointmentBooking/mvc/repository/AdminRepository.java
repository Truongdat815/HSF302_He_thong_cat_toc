package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {
    @EntityGraph(attributePaths = "account")
    Optional<Admin> findFirstByAccountStatusOrderByIdAsc(String status);

    @EntityGraph(attributePaths = "account")
    Optional<Admin> findByIdAndAccountStatus(Long id, String status);
}
