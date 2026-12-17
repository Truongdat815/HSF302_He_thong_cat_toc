package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberCommission;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BarberCommissionRepository extends JpaRepository<BarberCommission, Long> {
    @Query("""
            from BarberCommission c where c.barber.id=:barber and c.detail.appointmentSchedule.serviceStage.id=:stage
              and c.commissionPercent is null and c.earnedMonth >= :from
            """)
    List<BarberCommission> findUnconfigured(Long barber, Long stage, LocalDate from);

    @Query("""
            from BarberCommission c join fetch c.barber b join fetch b.account
            join fetch c.line l join fetch l.service join fetch l.appointment a join fetch a.branch
            join fetch c.detail d join fetch d.appointmentSchedule s join fetch s.serviceStage
            where (:branchId is null or a.branch.id=:branchId)
              and (:barber is null or b.id=:barber) order by c.earnedAt,c.id
            """)
    List<BarberCommission> findCredits(Long branchId, Long barber);

    @Query("select distinct c.line.appointment.branch.id from BarberCommission c where c.barber.id=:barber")
    List<Long> findCreditBranches(Long barber);

    @Query("select min(c.earnedAt) from BarberCommission c where c.line.appointment.branch.id=:branch")
    java.time.OffsetDateTime firstEarned(Long branch);

    List<BarberCommission> findByPayrollPeriodId(Long payrollPeriodId);

    @Query("""
            select max(c.commissionPercent - coalesce(c.reviewBonusPercent, 0))
            from BarberCommission c
            where c.commissionPercent is not null
              and c.payrollPeriodId in (
                  select p.id from PayrollPeriod p where p.branchId = :branchId and p.status = 'OPEN'
              )
            """)
    BigDecimal findMaxOpenCommissionPercentWithoutReview(@Param("branchId") Long branchId);
}
