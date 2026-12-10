package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, Long> {
    List<ServiceCategory> findAllByOrderByNameAscIdAsc();

    List<ServiceCategory> findByStatusOrderByNameAsc(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ServiceCategory c where c.id = :id")
    Optional<ServiceCategory> findByIdForUpdate(@Param("id") Long id);
}
