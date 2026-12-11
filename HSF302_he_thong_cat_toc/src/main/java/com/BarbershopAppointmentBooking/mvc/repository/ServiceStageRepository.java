package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceStageRepository extends JpaRepository<ServiceStage, Long> {
    List<ServiceStage> findByServiceIdOrderBySequenceOrderAsc(Long serviceId);

    List<ServiceStage> findAllByOrderBySequenceOrderAsc();
    List<ServiceStage> findByServiceIdInOrderBySequenceOrderAsc(Collection<Long> serviceIds);
    Optional<ServiceStage> findByServiceIdAndSequenceOrder(Long serviceId, Integer sequenceOrder);
    Optional<ServiceStage> findByIdAndServiceId(Long id, Long serviceId);
    boolean existsByServiceId(Long serviceId);
    long countByServiceId(Long serviceId);

    @Query("from ServiceStage s where s.service.status='ACTIVE' and s.service.branch.status='ACTIVE' order by s.service.name,s.sequenceOrder")
    List<ServiceStage> findAvailableForSchedule();
}
