package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Payment;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    interface AppointmentNetPaidProjection {
        Long getAppointmentId();
        BigDecimal getNetPaid();
    }

    interface CustomerNetSpendProjection {
        Long getCustomerId();
        BigDecimal getNetSpend();
    }

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    List<Payment> findByAppointmentIdOrderByCreatedAtDescIdDesc(Long appointmentId);

    List<Payment> findByAppointmentIdInAndStatus(Collection<Long> appointmentIds, String status);

    List<Payment> findByOriginalPaymentIdAndStatus(Long originalPaymentId, String status);

    @Query("""
            select p from Payment p
            join fetch p.appointment a
            join fetch a.branch b
            join fetch a.customer c
            join fetch c.account acc
            left join fetch p.originalPayment op
            order by p.createdAt desc, p.id desc
            """)
    List<Payment> findAllWithDetailsOrderByCreatedAtDesc();

    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.originalPayment.id = :originalPaymentId
              and p.type = 'REFUND'
              and p.status = 'SUCCEEDED'
            """)
    BigDecimal sumSucceededRefundsForOriginal(@Param("originalPaymentId") Long originalPaymentId);

    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.status = 'SUCCEEDED'
              and p.type = :type
              and p.paidAt >= :from
              and p.paidAt < :to
            """)
    BigDecimal sumSucceededAmountByTypeInPeriod(@Param("type") String type,
                                                @Param("from") OffsetDateTime from,
                                                @Param("to") OffsetDateTime to);

    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.status = 'SUCCEEDED'
              and p.type = :type
              and p.paidAt >= :from
              and p.paidAt < :to
              and p.appointment.branch.id = :branchId
            """)
    BigDecimal sumSucceededAmountByTypeInPeriodAndBranch(@Param("type") String type,
                                                         @Param("from") OffsetDateTime from,
                                                         @Param("to") OffsetDateTime to,
                                                         @Param("branchId") Long branchId);

    @Query("""
            select count(distinct p.appointment.id)
            from Payment p
            where p.status = 'SUCCEEDED'
              and p.type = 'COLLECTION'
              and p.paidAt >= :from
              and p.paidAt < :to
            """)
    long countDistinctCollectedAppointmentsInPeriod(@Param("from") OffsetDateTime from,
                                                    @Param("to") OffsetDateTime to);

    @Query("""
            select count(distinct p.appointment.id)
            from Payment p
            where p.status = 'SUCCEEDED'
              and p.type = 'COLLECTION'
              and p.paidAt >= :from
              and p.paidAt < :to
              and p.appointment.branch.id = :branchId
            """)
    long countDistinctCollectedAppointmentsInPeriodAndBranch(@Param("from") OffsetDateTime from,
                                                             @Param("to") OffsetDateTime to,
                                                             @Param("branchId") Long branchId);

    @Query("""
            select p.appointment.id as appointmentId,
                   sum(case when p.type = 'COLLECTION' then p.amount else -p.amount end) as netPaid
            from Payment p
            where p.appointment.id in :appointmentIds
              and p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
            group by p.appointment.id
            """)
    List<AppointmentNetPaidProjection> summarizeNetPaidByAppointments(@Param("appointmentIds") Collection<Long> appointmentIds);

    @Query("""
            select a.customer.id as customerId,
                   sum(case when p.type = 'COLLECTION' then p.amount else -p.amount end) as netSpend
            from Payment p
            join p.appointment a
            where a.customer.id in :customerIds
              and p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
            group by a.customer.id
            """)
    List<CustomerNetSpendProjection> summarizeNetSpendByCustomers(@Param("customerIds") Collection<Long> customerIds);

    @Query("""
            select sum(case when p.type = 'COLLECTION' then p.amount else -p.amount end)
            from Payment p
            where p.appointment.customer.id = :customerId
              and p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
            """)
    BigDecimal sumCustomerNetSpend(@Param("customerId") Long customerId);

    @Query("from Payment p where p.appointment.id=:id and p.status='SUCCEEDED' and p.type='COLLECTION' and p.amount>0 and p.paidAt>=:created and p.paidAt<:expires and p.paidAt<=:now")
    List<Payment> findOnTimeCollections(@Param("id") Long id, @Param("created") OffsetDateTime created, @Param("expires") OffsetDateTime expires, @Param("now") OffsetDateTime now);

    @Query("""
            select sum(p.amount) from Payment p
            where p.originalPayment.id in :collectionIds
              and p.type = 'REFUND' and p.status = 'SUCCEEDED' and p.paidAt <= :now
            """)
    BigDecimal sumSucceededRefundsForCollections(Collection<Long> collectionIds, OffsetDateTime now);

    default BigDecimal netCollected(List<Payment> collections, OffsetDateTime now) {
        if (collections.isEmpty()) return BigDecimal.ZERO;
        BigDecimal collected = collections.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refunded = sumSucceededRefundsForCollections(collections.stream().map(Payment::getId).toList(), now);
        return refunded == null ? collected : collected.subtract(refunded);
    }
}
