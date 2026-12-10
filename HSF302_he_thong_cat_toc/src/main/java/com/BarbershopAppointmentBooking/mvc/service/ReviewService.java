package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.BarberPortfolioDto;
import com.BarbershopAppointmentBooking.mvc.dto.ReviewDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ReviewForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.ReviewModerationViews;

import java.util.Collection;
import java.util.Map;

public interface ReviewService {
    ReviewDto createReview(Long authenticatedCustomerId, ReviewForm form);

    Map<Long, ReviewDto> findByAppointmentDetailIds(Collection<Long> detailIds);

    ReviewModerationViews.AdminPageData getModerationPage(
            String tab,
            String statusFilter,
            Long barberId,
            Integer ratingFilter,
            String keyword
    );

    ReviewDto updateReviewStatus(Long reviewId, String status);

    BarberPortfolioDto updatePortfolioStatus(Long portfolioId, String status);
}
