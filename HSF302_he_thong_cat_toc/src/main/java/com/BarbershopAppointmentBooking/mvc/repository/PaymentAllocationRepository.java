package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.PaymentAllocation;
import com.BarbershopAppointmentBooking.mvc.entity.PaymentAllocationId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation, PaymentAllocationId> {
    interface ServiceLineAmountProjection {
        Long getAppointmentServiceId();
        BigDecimal getAmount();
    }

    interface CategoryRevenueProjection {
        Long getCategoryId();
        String getCategoryName();
        BigDecimal getNetRevenue();
        long getAppointmentCount();
    }

    interface ServiceRevenueProjection {
        Long getServiceId();
        String getServiceName();
        String getCategoryName();
        BigDecimal getNetRevenue();
        long getAppointmentCount();
    }

    interface BarberRevenueProjection {
        Long getBarberId();
        BigDecimal getNetRevenue();
    }

    @EntityGraph(attributePaths = {"appointmentService", "appointmentService.service"})
    List<PaymentAllocation> findByPaymentIdIn(Collection<Long> paymentIds);

    @EntityGraph(attributePaths = {"appointmentService", "appointmentService.service"})
    List<PaymentAllocation> findByPaymentIdOrderByAppointmentServiceLineNoAsc(Long paymentId);

    @Query("""
            select pa.appointmentService.id as appointmentServiceId,
                   sum(case when p.type = 'COLLECTION' then pa.amount else -pa.amount end) as amount
            from PaymentAllocation pa
            join pa.payment p
            where pa.appointmentService.appointment.id = :appointmentId
              and p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
            group by pa.appointmentService.id
            """)
    List<ServiceLineAmountProjection> summarizeNetPaidByServiceLine(@Param("appointmentId") Long appointmentId);

    @Query("""
            select pa.appointmentService.id as appointmentServiceId,
                   sum(case when p.type = 'COLLECTION' then pa.amount else -pa.amount end) as amount
            from PaymentAllocation pa join pa.payment p
            where pa.appointmentService.id in :lineIds and p.status='SUCCEEDED' and p.type in ('COLLECTION','REFUND')
            group by pa.appointmentService.id
            """)
    List<ServiceLineAmountProjection> summarizeNetPaidByServiceLines(Collection<Long> lineIds);

    @Query("""
            select pa.appointmentService.id as appointmentServiceId,
                   sum(pa.amount) as amount
            from PaymentAllocation pa
            join pa.payment p
            where p.originalPayment.id = :originalPaymentId
              and p.type = 'REFUND'
              and p.status = 'SUCCEEDED'
            group by pa.appointmentService.id
            """)
    List<ServiceLineAmountProjection> summarizeSucceededRefundsByOriginalLine(@Param("originalPaymentId") Long originalPaymentId);

    @Query("""
            select sc.id as categoryId,
                   sc.name as categoryName,
                   sum(case when p.type = 'COLLECTION' then pa.amount else -pa.amount end) as netRevenue,
                   count(distinct p.appointment.id) as appointmentCount
            from PaymentAllocation pa
            join pa.payment p
            join pa.appointmentService aps
            join aps.service s
            join s.serviceCategory sc
            where p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
              and p.paidAt >= :from
              and p.paidAt < :to
            group by sc.id, sc.name
            order by netRevenue desc, sc.id asc
            """)
    List<CategoryRevenueProjection> summarizeNetRevenueByCategory(@Param("from") OffsetDateTime from,
                                                                  @Param("to") OffsetDateTime to);

    @Query("""
            select sc.id as categoryId,
                   sc.name as categoryName,
                   sum(case when p.type = 'COLLECTION' then pa.amount else -pa.amount end) as netRevenue,
                   count(distinct p.appointment.id) as appointmentCount
            from PaymentAllocation pa
            join pa.payment p
            join pa.appointmentService aps
            join aps.service s
            join s.serviceCategory sc
            where p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
              and p.paidAt >= :from
              and p.paidAt < :to
              and p.appointment.branch.id = :branchId
            group by sc.id, sc.name
            order by netRevenue desc, sc.id asc
            """)
    List<CategoryRevenueProjection> summarizeNetRevenueByCategoryAndBranch(@Param("from") OffsetDateTime from,
                                                                           @Param("to") OffsetDateTime to,
                                                                           @Param("branchId") Long branchId);

    @Query("""
            select s.id as serviceId,
                   s.name as serviceName,
                   sc.name as categoryName,
                   sum(case when p.type = 'COLLECTION' then pa.amount else -pa.amount end) as netRevenue,
                   count(distinct p.appointment.id) as appointmentCount
            from PaymentAllocation pa
            join pa.payment p
            join pa.appointmentService aps
            join aps.service s
            join s.serviceCategory sc
            where p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
              and p.paidAt >= :from
              and p.paidAt < :to
            group by s.id, s.name, sc.name
            order by netRevenue desc, s.id asc
            """)
    List<ServiceRevenueProjection> summarizeNetRevenueByService(@Param("from") OffsetDateTime from,
                                                                @Param("to") OffsetDateTime to);

    @Query("""
            select s.id as serviceId,
                   s.name as serviceName,
                   sc.name as categoryName,
                   sum(case when p.type = 'COLLECTION' then pa.amount else -pa.amount end) as netRevenue,
                   count(distinct p.appointment.id) as appointmentCount
            from PaymentAllocation pa
            join pa.payment p
            join pa.appointmentService aps
            join aps.service s
            join s.serviceCategory sc
            where p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
              and p.paidAt >= :from
              and p.paidAt < :to
              and p.appointment.branch.id = :branchId
            group by s.id, s.name, sc.name
            order by netRevenue desc, s.id asc
            """)
    List<ServiceRevenueProjection> summarizeNetRevenueByServiceAndBranch(@Param("from") OffsetDateTime from,
                                                                         @Param("to") OffsetDateTime to,
                                                                         @Param("branchId") Long branchId);

    @Query("""
            select b.id as barberId,
                   sum(case when p.type = 'COLLECTION' then pa.amount else -pa.amount end) as netRevenue
            from PaymentAllocation pa
            join pa.payment p
            join pa.appointmentService aps
            join aps.pricingBarber b
            where p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
              and p.paidAt >= :from
              and p.paidAt < :to
            group by b.id
            """)
    List<BarberRevenueProjection> summarizeNetRevenueByPricingBarber(@Param("from") OffsetDateTime from,
                                                                     @Param("to") OffsetDateTime to);

    @Query("""
            select b.id as barberId,
                   sum(case when p.type = 'COLLECTION' then pa.amount else -pa.amount end) as netRevenue
            from PaymentAllocation pa
            join pa.payment p
            join pa.appointmentService aps
            join aps.pricingBarber b
            where p.status = 'SUCCEEDED'
              and p.type in ('COLLECTION', 'REFUND')
              and p.paidAt >= :from
              and p.paidAt < :to
              and p.appointment.branch.id = :branchId
            group by b.id
            """)
    List<BarberRevenueProjection> summarizeNetRevenueByPricingBarberAndBranch(@Param("from") OffsetDateTime from,
                                                                              @Param("to") OffsetDateTime to,
                                                                              @Param("branchId") Long branchId);

    @Query("""
            select pa from PaymentAllocation pa join fetch pa.payment p
            where pa.appointmentService.id in :lines and p.status='SUCCEEDED'
              and p.type in ('COLLECTION','REFUND') order by p.paidAt, p.id
            """)
    List<PaymentAllocation> payrollEvents(Collection<Long> lines);
}
