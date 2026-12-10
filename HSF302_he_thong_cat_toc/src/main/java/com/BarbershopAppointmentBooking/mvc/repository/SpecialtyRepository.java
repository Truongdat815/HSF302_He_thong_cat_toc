package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Specialty;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SpecialtyRepository extends JpaRepository<Specialty, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Specialty s where s.id = :id")
    Optional<Specialty> findByIdForUpdate(@Param("id") Long id);
    List<Specialty> findAllByOrderByNameAscIdAsc();
    List<Specialty> findByStatusOrderByNameAscIdAsc(String status);
    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name, Long id);
}
