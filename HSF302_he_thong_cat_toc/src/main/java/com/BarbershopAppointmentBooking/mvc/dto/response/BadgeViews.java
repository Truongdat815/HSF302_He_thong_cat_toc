package com.BarbershopAppointmentBooking.mvc.dto.response;

import com.BarbershopAppointmentBooking.mvc.dto.BadgeRuleDto;

import java.util.List;

public final class BadgeViews {
    private BadgeViews() {
    }

    public record BarberQualificationPreview(
            Long barberId,
            String barberName,
            String branchName,
            String levelName,
            long reviewCount,
            Double avgRating,
            String qualifiedBadgeName
    ) {
    }

    public record AdminPageData(
            List<BadgeRuleDto> rules,
            List<BarberQualificationPreview> previews,
            long activeRuleCount,
            long qualifiedBarberCount
    ) {
    }
}
