package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface CommissionPolicyRepository extends Repository<Branch, Long> {
    interface Eligibility {
        Long getStageId();
        Long getBarberId();
    }

    @Query("""
            select s.id as stageId, b.id as barberId
            from ServiceStage s, BarberService bs join bs.barber b
            where b.branch.id=:branchId and bs.service=s.service and b.branch=s.service.branch and b.status='ACTIVE'
                and b.account.status='ACTIVE' and s.service.status='ACTIVE' and s.service.branch.status='ACTIVE'
            """)
    List<Eligibility> eligibleBarbers(Long branchId);

    @Query("""
            select count(distinct s.id) from BarberCommission c join c.detail.appointmentSchedule s
            join c.line l join l.appointment a
            where c.barber.id=:barber and c.earnedMonth=:month and a.branch.id=:branch
                and a.status <> 'CANCELLED' and l.status='COMPLETED' and s.status='COMPLETED'
                and c.detail.status='COMPLETED' and l.id<>:line
                and not exists (select 1 from AppointmentSchedule x where x.appointmentService=l and x.status<>'COMPLETED')
            """)
    long completedStages(Long barber, Long branch, java.time.LocalDate month, Long line);
}
