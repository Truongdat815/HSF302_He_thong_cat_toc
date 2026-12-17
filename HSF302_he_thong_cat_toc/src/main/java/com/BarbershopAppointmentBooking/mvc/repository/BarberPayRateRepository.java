package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberPayRate;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BarberPayRateRepository extends JpaRepository<BarberPayRate, Long> {
    Optional<BarberPayRate> findByBarberIdAndStageIdAndEffectiveFrom(Long barber, Long stage, LocalDate from);
    Optional<BarberPayRate> findFirstByBarberIdAndStageIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
            Long barber, Long stage, LocalDate day);
    Optional<BarberPayRate> findFirstByStageIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
            Long stage, LocalDate day);

    @Query("""
            from BarberPayRate r where r.stage.service.id = :serviceId and r.effectiveFrom = :effectiveFrom
            """)
    List<BarberPayRate> findByStageServiceIdAndEffectiveFrom(Long serviceId, LocalDate effectiveFrom);

    @Query("""
            from BarberPayRate r where r.barber.id in :barbers and r.stage.id in :stages
            and r.effectiveFrom=:day
            """)
    List<BarberPayRate> findBatch(List<Long> barbers, List<Long> stages, LocalDate day);

    @Query("""
            from BarberPayRate r join fetch r.barber b join fetch b.account join fetch r.stage st
            join fetch st.service s join fetch s.branch
            where s.branch.id=:branchId and b.branch.id=:branchId and (r.effectiveTo is null or (r.effectiveTo > :day and r.effectiveTo > r.effectiveFrom))
              and not exists (select 1 from BarberPayRate newer where newer.barber=r.barber
                and newer.stage=r.stage and newer.effectiveFrom <= :day and newer.effectiveFrom > r.effectiveFrom)
            order by b.id, s.id, r.effectiveFrom desc, st.sequenceOrder
            """)
    List<BarberPayRate> findCurrentAndFuture(LocalDate day, Long branchId);

    @Query("""
            from BarberPayRate r join fetch r.barber b join fetch b.account join fetch r.stage st join fetch st.service
            where (:barber is null or b.id=:barber) and r.effectiveFrom <= :until
            and (r.effectiveTo is null or r.effectiveTo > :until)
            and not exists (select 1 from BarberPayRate newer where newer.barber=r.barber and newer.stage=r.stage
                and newer.effectiveFrom <= :until and newer.effectiveFrom > r.effectiveFrom)
            order by b.id,st.id
            """)
    List<BarberPayRate> findLatestRates(Long barber, LocalDate until);
}
