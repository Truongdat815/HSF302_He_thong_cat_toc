package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    interface BarberReviewSummary {
        Long getBarberId();
        Double getAvgRating();
        long getReviewCount();
    }

    @Query("""
            select detail.barber.id as barberId, avg(review.rating) as avgRating, count(review) as reviewCount
            from Review review
            join review.appointmentDetail detail
            where detail.barber.id in :barberIds and review.status = 'PUBLISHED'
            group by detail.barber.id
            """)
    List<BarberReviewSummary> summarizePublishedReviews(@Param("barberIds") Collection<Long> barberIds);
}
