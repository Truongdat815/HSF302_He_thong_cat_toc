package com.BarbershopAppointmentBooking.mvc.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public final class BarberProfileViews {
    private BarberProfileViews() {
    }

    public record OfferedService(
            Long id,
            String name,
            String description,
            String categoryName,
            boolean combo,
            BigDecimal price,
            long durationMinutes,
            String imageUrl
    ) {
    }

    public record CertificationItem(
            Long id,
            String name,
            String issuer,
            LocalDate issuedOn,
            LocalDate expiresOn,
            String certificateUrl
    ) {
    }

    public record PortfolioItem(
            Long id,
            String title,
            String imageUrl,
            String caption,
            Integer sortOrder
    ) {
    }

    public record WeeklyDaySchedule(
            int dayOfWeek,
            String dayLabel,
            boolean working,
            String hoursLabel
    ) {
    }

    public record RatingBucket(
            int stars,
            long count,
            int percent
    ) {
    }

    public record ReviewItem(
            Long id,
            String customerName,
            String serviceName,
            String stageName,
            BigDecimal rating,
            String comment,
            OffsetDateTime createdAt
    ) {
    }

    public record DateOption(
            LocalDate date,
            String shortLabel,
            String dayLabel,
            boolean today
    ) {
    }

    public record SlotOption(
            String startTime,
            String endTime,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
    }

    public record SlotLookupResponse(
            Long barberId,
            Long branchId,
            LocalDate date,
            int durationMinutes,
            String timezone,
            String reason,
            String message,
            List<SlotOption> slots
    ) {
    }

    public record ProfilePage(
            CatalogViews.BarberCard barber,
            String branchAddress,
            String branchPhone,
            String branchTimezone,
            String instagramUrl,
            String badgeIconUrl,
            List<OfferedService> services,
            List<CertificationItem> certifications,
            List<PortfolioItem> portfolio,
            List<WeeklyDaySchedule> weeklySchedule,
            List<RatingBucket> ratingDistribution,
            List<ReviewItem> reviews,
            List<DateOption> upcomingDates,
            LocalDate defaultDate
    ) {
    }
}
