package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberCommissionPayout;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BarberCommissionPayoutRepository extends JpaRepository<BarberCommissionPayout, Long> {
    List<BarberCommissionPayout> findByCommissionIdIn(List<Long> ids);
    List<BarberCommissionPayout> findByCommissionBarberIdAndReference(Long barber, String reference);

    @Query("""
            from BarberCommissionPayout p join fetch p.commission c join fetch c.barber b join fetch b.account
            join fetch c.line l join fetch l.appointment a join fetch a.branch
            where (:branchId is null or (a.branch.id=:branchId and b.branch.id=:branchId))
              and (:barber is null or b.id=:barber) and p.paidAt >= :from and p.paidAt < :to order by p.paidAt desc,p.id desc
            """)
    List<BarberCommissionPayout> findHistory(Long branchId, Long barber, OffsetDateTime from, OffsetDateTime to);
}
