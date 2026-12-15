package com.BarbershopAppointmentBooking.mvc.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class ReviewModerationViews {
    private ReviewModerationViews() {
    }

    public record BarberOption(Long id, String name) {
    }

    public record ReviewRow(
            Long reviewId,
            Long barberId,
            String barberName,
            String customerName,
            String appointmentCode,
            String serviceName,
            String stageName,
            BigDecimal rating,
            String comment,
            String status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    public record PortfolioRow(
            Long portfolioId,
            Long barberId,
            String barberName,
            String branchName,
            String title,
            String imageUrl,
            String caption,
            Integer sortOrder,
            String status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    public record AdminPageData(
            String activeTab,
            String statusFilter,
            Long barberId,
            Integer ratingFilter,
            String keyword,
            List<ReviewRow> reviews,
            List<PortfolioRow> portfolios,
            List<BarberOption> barbers,
            long publishedReviewCount,
            long hiddenReviewCount,
            long draftPortfolioCount,
            long publishedPortfolioCount,
            long archivedPortfolioCount
    ) {
    }
}
