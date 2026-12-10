package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BarberLevelRepository extends JpaRepository<BarberLevel, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select level from BarberLevel level where level.id = :id")
    Optional<BarberLevel> findByIdForUpdate(@Param("id") Long id);
    List<BarberLevel> findAllByOrderByRankOrderAscIdAsc();
    List<BarberLevel> findByStatusOrderByRankOrderAscIdAsc(String status);
    boolean existsByName(String name);
    boolean existsByRankOrder(Integer rankOrder);
    boolean existsByNameAndIdNot(String name, Long id);
    boolean existsByRankOrderAndIdNot(Integer rankOrder, Long id);

}
