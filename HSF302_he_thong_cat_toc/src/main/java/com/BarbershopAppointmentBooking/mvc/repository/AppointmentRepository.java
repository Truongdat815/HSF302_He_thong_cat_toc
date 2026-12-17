package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    @Query("""
            select a.id from AppointmentSchedule s
            join s.appointmentService line join line.appointment a
            where a.status in :statuses
            group by a.id
            having max(s.endsAt) <= :cutoff
            order by a.id
            """)
    List<Long> findExpiredIds(@Param("statuses") Collection<String> statuses,
                              @Param("cutoff") OffsetDateTime cutoff);

    @Query("select max(s.endsAt) from AppointmentSchedule s where s.appointmentService.appointment.id = :id")
    OffsetDateTime findLastEnd(@Param("id") Long id);

    interface CustomerVisitProjection {
        Long getCustomerId();
        long getVisitCount();
        OffsetDateTime getLastVisitAt();
    }

    interface AppointmentScheduleWindowProjection {
        Long getAppointmentId();
        OffsetDateTime getFirstStartsAt();
    }

    interface ComboFlagProjection {
        Long getAppointmentId();
        Integer getHasCombo();
    }

    Optional<Appointment> findByAppointmentCode(String appointmentCode);

    boolean existsByAppointmentCode(String appointmentCode);

    List<Appointment> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Appointment> findByIdAndCustomerId(Long id, Long customerId);

    List<Appointment> findByCustomerIdAndStatusOrderByCreatedAtDesc(Long customerId, String status);

    List<Appointment> findByBranchIdOrderByCreatedAtDesc(Long branchId);

    List<Appointment> findByStatusOrderByCreatedAtDesc(String status);

    List<Appointment> findByBranchIdAndStatusOrderByCreatedAtDesc(Long branchId, String status);

    @EntityGraph(attributePaths = {"branch", "customer", "customer.account"})
    List<Appointment> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"branch", "customer", "customer.account"})
    List<Appointment> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            OffsetDateTime from, OffsetDateTime to);

    @EntityGraph(attributePaths = {"branch", "customer", "customer.account"})
    List<Appointment> findByBranchIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            Long branchId, OffsetDateTime from, OffsetDateTime to);

    long countByCustomerIdAndStatus(Long customerId, String status);

    @Query("""
            select a.customer.id as customerId,
                   count(a.id) as visitCount,
                   max(a.updatedAt) as lastVisitAt
            from Appointment a
            where a.customer.id in :customerIds
              and a.status = 'COMPLETED'
            group by a.customer.id
            """)
    List<CustomerVisitProjection> summarizeCompletedVisitsByCustomers(@Param("customerIds") Collection<Long> customerIds);

    @Query("""
            select a.customer.id as customerId,
                   count(a.id) as visitCount,
                   max(a.updatedAt) as lastVisitAt
            from Appointment a
            where a.customer.id in :customerIds
              and a.status = 'COMPLETED'
              and a.createdAt < :cutoff
            group by a.customer.id
            """)
    List<CustomerVisitProjection> summarizeCompletedVisitsByCustomersBefore(@Param("customerIds") Collection<Long> customerIds,
                                                                            @Param("cutoff") OffsetDateTime cutoff);

    @Query("""
            select aps.appointment.id as appointmentId,
                   min(sch.startsAt) as firstStartsAt
            from AppointmentSchedule sch
            join sch.appointmentService aps
            where sch.startsAt >= :from
              and sch.startsAt < :to
            group by aps.appointment.id
            """)
    List<AppointmentScheduleWindowProjection> findFirstStartsAtInRange(@Param("from") OffsetDateTime from,
                                                                       @Param("to") OffsetDateTime to);

    @Query("""
            select aps.appointment.id as appointmentId,
                   min(sch.startsAt) as firstStartsAt
            from AppointmentSchedule sch
            join sch.appointmentService aps
            where sch.startsAt >= :from
              and sch.startsAt < :to
              and aps.appointment.branch.id = :branchId
            group by aps.appointment.id
            """)
    List<AppointmentScheduleWindowProjection> findFirstStartsAtInRangeAndBranch(@Param("from") OffsetDateTime from,
                                                                                @Param("to") OffsetDateTime to,
                                                                                @Param("branchId") Long branchId);

    @Query("""
            select aps.appointment.id as appointmentId,
                   max(case when s.isCombo = true then 1 else 0 end) as hasCombo
            from AppointmentService aps
            join aps.service s
            where aps.appointment.id in :appointmentIds
              and aps.status <> 'CANCELLED'
            group by aps.appointment.id
            """)
    List<ComboFlagProjection> findComboFlagsByAppointmentIds(@Param("appointmentIds") Collection<Long> appointmentIds);
}
