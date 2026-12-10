package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

@Repository
public interface ServiceStageRepository extends JpaRepository<ServiceStage, Long> {
    List<ServiceStage> findByServiceIdOrderBySequenceOrderAsc(Long serviceId);

    List<ServiceStage> findAllByOrderBySequenceOrderAsc();
    List<ServiceStage> findByServiceIdInOrderBySequenceOrderAsc(Collection<Long> serviceIds);
    Optional<ServiceStage> findByServiceIdAndSequenceOrder(Long serviceId, Integer sequenceOrder);
    Optional<ServiceStage> findByIdAndServiceId(Long id, Long serviceId);
    boolean existsByServiceId(Long serviceId);
    long countByServiceId(Long serviceId);
}
