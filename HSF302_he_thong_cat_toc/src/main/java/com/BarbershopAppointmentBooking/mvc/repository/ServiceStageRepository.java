package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceStageRepository extends JpaRepository<ServiceStage, Long> {
    List<ServiceStage> findByServiceIdOrderBySequenceOrderAsc(Long serviceId);
}
