package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentChangeProposal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AppointmentChangeProposalRepository extends JpaRepository<AppointmentChangeProposal, Long> {
    @Query("""
            from AppointmentChangeProposal p where p.id=:id
            and p.detail.appointmentSchedule.appointmentService.appointment.id=:appointmentId
            and p.detail.appointmentSchedule.appointmentService.appointment.customer.id=:customerId
            """)
    Optional<AppointmentChangeProposal> findForCustomer(Long id, Long appointmentId, Long customerId);

    @Query("""
            from AppointmentChangeProposal p join fetch p.detail d join fetch d.appointmentSchedule s
            join fetch s.serviceStage join fetch p.originalBarber ob join fetch ob.account
            join fetch p.proposedBarber pb join fetch pb.account
            join fetch s.appointmentService l join fetch l.appointment a join fetch a.branch
            where a.id in :ids and not exists (select 1 from AppointmentChangeProposal n where n.detail=d and n.id>p.id)
            order by p.id desc
            """)
    List<AppointmentChangeProposal> findLatestForAppointments(List<Long> ids);

    List<AppointmentChangeProposal> findByDetailIdAndStatus(Long detailId, String status);

    @Query("""
            select count(p) from AppointmentChangeProposal p where p.detail.id=:detailId and p.detail.barber.id=:barberId
            and p.originalBarber.id=:barberId and p.status='PENDING' and p.detail.status in ('PENDING','CONFIRMED')
            """)
    long countPendingForAssignedBarber(Long detailId, Long barberId);
}
