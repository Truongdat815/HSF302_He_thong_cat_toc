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

    interface Stages {
        Long getBarberId();
        long getCompleted();
    }

    @Query("""
            select d.barber.id as barberId, count(distinct d.appointmentSchedule.id) as completed
            from AppointmentDetail d left join BarberCommission c on c.detail=d
            where d.appointmentSchedule.appointmentService.appointment.branch.id=:branch
              and d.status='COMPLETED'
              and coalesce(d.completedAt,c.earnedAt)>=:start and coalesce(d.completedAt,c.earnedAt)<:finish
            group by d.barber.id
            """)
    List<Stages> stageCounts(Long branch, java.time.OffsetDateTime start, java.time.OffsetDateTime finish);
}
