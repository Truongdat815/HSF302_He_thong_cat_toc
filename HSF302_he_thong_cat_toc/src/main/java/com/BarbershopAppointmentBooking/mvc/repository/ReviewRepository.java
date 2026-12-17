package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Review;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    interface BarberReviewSummary {
        Long getBarberId();
        Double getAvgRating();
        long getReviewCount();
        BigDecimal getRatingSum();
    }

    interface BarberOrderRatingSummary {
        Long getBarberId();
        Long getAppointmentId();
        long getReviewCount();
        BigDecimal getRatingSum();
    }

    interface RatingBucketCount {
        BigDecimal getRating();
        long getTotal();
    }

    @Query("""
            select d.barber.id as barberId,
                   a.id as appointmentId,
                   count(r) as reviewCount,
                   sum(r.rating) as ratingSum
            from Review r
            join r.appointmentDetail d
            join d.appointmentSchedule s
            join s.appointmentService aps
            join aps.appointment a
            where a.branch.id = :branchId
              and d.barber.id = :barberId
              and r.status = 'PUBLISHED'
              and d.status = 'COMPLETED'
              and r.createdAt >= :from
              and r.createdAt < :to
            group by d.barber.id, a.id
            """)
    List<BarberOrderRatingSummary> summarizePeriodOrdersForBarber(
            @Param("branchId") Long branchId,
            @Param("barberId") Long barberId,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query("""
            select d.barber.id as barberId,
                   a.id as appointmentId,
                   count(r) as reviewCount,
                   sum(r.rating) as ratingSum
            from Review r
            join r.appointmentDetail d
            join d.appointmentSchedule s
            join s.appointmentService aps
            join aps.appointment a
            where a.branch.id = :branchId
              and r.status = 'PUBLISHED'
              and d.status = 'COMPLETED'
              and r.createdAt >= :from
              and r.createdAt < :to
            group by d.barber.id, a.id
            """)
    List<BarberOrderRatingSummary> summarizePeriodOrdersForBranch(
            @Param("branchId") Long branchId,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query("""
            select detail.barber.id as barberId,
                   avg(review.rating) as avgRating,
                   count(review) as reviewCount,
                   sum(review.rating) as ratingSum
            from Review review
            join review.appointmentDetail detail
            where detail.barber.id in :barberIds and review.status = 'PUBLISHED'
            group by detail.barber.id
            """)
    List<BarberReviewSummary> summarizePublishedReviews(@Param("barberIds") Collection<Long> barberIds);

    boolean existsByAppointmentDetailId(Long appointmentDetailId);

    Optional<Review> findByAppointmentDetailId(Long appointmentDetailId);

    @EntityGraph(attributePaths = {"appointmentDetail"})
    List<Review> findByAppointmentDetailIdIn(Collection<Long> appointmentDetailIds);

    @Query("""
            select r from Review r
            join fetch r.appointmentDetail d
            join fetch d.appointmentSchedule s
            join fetch s.serviceStage st
            join fetch s.appointmentService aps
            join fetch aps.appointment a
            join fetch a.customer c
            join fetch c.account ca
            where d.barber.id = :barberId
              and r.status = 'PUBLISHED'
            order by r.createdAt desc, r.id desc
            """)
    List<Review> findPublishedWithDetailsByBarberId(@Param("barberId") Long barberId);

    @Query("""
            select r.rating as rating, count(r) as total
            from Review r
            join r.appointmentDetail d
            where d.barber.id = :barberId
              and r.status = 'PUBLISHED'
            group by r.rating
            """)
    List<RatingBucketCount> countPublishedRatingsByBarber(@Param("barberId") Long barberId);

    @Query("""
            select r from Review r
            join fetch r.appointmentDetail d
            join fetch d.barber b
            join fetch b.account ba
            join fetch d.appointmentSchedule s
            join fetch s.serviceStage st
            join fetch s.appointmentService aps
            join fetch aps.appointment a
            join fetch a.customer c
            join fetch c.account ca
            order by r.createdAt desc, r.id desc
            """)
    List<Review> findAllWithContextOrderByCreatedAtDesc();

    long countByStatus(String status);

    boolean existsByAppointmentDetailAppointmentScheduleAppointmentServiceId(Long appointmentServiceId);
}
