package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.springframework.data.repository.query.Param;

@Repository
public interface AppointmentServiceRepository extends JpaRepository<AppointmentService, Long> {
    List<AppointmentService> findByAppointmentIdOrderByLineNoAsc(Long appointmentId);

    @Query("select distinct l.appointment.branch.id from AppointmentService l where l.service.id = :serviceId")
    List<Long> findAppointmentBranchIds(Long serviceId);

    @Query("""
            select l from AppointmentService l join fetch l.appointment a
            join fetch l.pricingBarber b left join fetch b.barberLevel
            where l.service.id = :serviceId and l.status not in ('CANCELLED', 'REJECTED')
              and a.status not in ('CANCELLED', 'REJECTED')
              and not exists (select 1 from Payment p where p.appointment = a
                              and p.type = 'COLLECTION' and p.status = 'SUCCEEDED')
            """)
    List<AppointmentService> findLinesWithoutCollection(Long serviceId);

    interface InvoiceTotal {
        Long getAppointmentId();
        BigDecimal getTotal();
    }

    @Query("""
            select l.appointment.id as appointmentId, sum(l.agreedPrice) as total from AppointmentService l
            where l.appointment.id in :ids and l.status <> 'CANCELLED' group by l.appointment.id
            """)
    List<InvoiceTotal> sumInvoiceTotals(Collection<Long> ids);
    @Query("from AppointmentService s where s.appointment.id=:id")
    List<AppointmentService> findForAppointment(@Param("id") Long id);
}
