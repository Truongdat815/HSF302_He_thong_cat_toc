package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ServiceStageRepository extends JpaRepository<ServiceStage, Long> {
    @Query("""
            select b from BarberService bs join bs.barber b join fetch b.account
            where bs.service.id = :serviceId and b.branch = bs.service.branch
            order by b.id
            """)
    List<Barber> findBarbersForService(Long serviceId);

    @Query("""
            select b from ServiceStage s join BarberService bs on bs.service = s.service
            join bs.barber b join fetch b.account a
            where s.id = :stageId and b.branch = s.service.branch and b.status='ACTIVE' and a.status='ACTIVE'
              and (coalesce(s.restrictBarbers, false) = false or b member of s.eligibleBarbers)
            order by b.id
            """)
    List<Barber> findEligibleBarbers(Long stageId);

    List<ServiceStage> findByServiceIdOrderBySequenceOrderAsc(Long serviceId);

    List<ServiceStage> findAllByOrderBySequenceOrderAsc();
    @EntityGraph(attributePaths = "eligibleBarbers")
    List<ServiceStage> findByServiceIdInOrderBySequenceOrderAsc(Collection<Long> serviceIds);
    Optional<ServiceStage> findByServiceIdAndSequenceOrder(Long serviceId, Integer sequenceOrder);
    Optional<ServiceStage> findByIdAndServiceId(Long id, Long serviceId);
    boolean existsByServiceId(Long serviceId);

    @Query("select case when count(r) > 0 then true else false end from BarberPayRate r where r.stage.service.id = :id")
    boolean hasPayrollRates(@Param("id") Long serviceId);
    long countByServiceId(Long serviceId);

    @EntityGraph(attributePaths = "eligibleBarbers")
    @Query("from ServiceStage s where s.service.status='ACTIVE' and s.service.branch.status='ACTIVE' order by s.service.name,s.sequenceOrder")
    List<ServiceStage> findAvailableForSchedule();

    @Query("from ServiceStage st join fetch st.service s join fetch s.branch order by s.name,st.sequenceOrder")
    List<ServiceStage> findPayrollOptions();
}
