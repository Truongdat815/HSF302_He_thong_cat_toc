package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Review;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface CatalogReviewRepository extends Repository<Review, Long> {
    interface RatingTotal {
        Long getBarberId();
        BigDecimal getRatingSum();
        long getReviewCount();
    }

    @Query("""
            select review.appointmentDetail.barber.id as barberId,
                   sum(cast(review.rating as BigDecimal)) as ratingSum,
                   count(review) as reviewCount
            from Review review
            where review.appointmentDetail.barber.id in :barberIds and review.status = 'PUBLISHED'
            group by review.appointmentDetail.barber.id
            """)
    List<RatingTotal> findPublishedRatingTotals(@Param("barberIds") Collection<Long> barberIds);
}
