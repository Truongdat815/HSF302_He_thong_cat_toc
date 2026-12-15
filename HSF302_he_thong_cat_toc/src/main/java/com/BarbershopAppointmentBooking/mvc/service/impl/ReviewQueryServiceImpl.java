package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.response.BarberStatsDto;
import com.BarbershopAppointmentBooking.mvc.entity.BadgeRule;
import com.BarbershopAppointmentBooking.mvc.repository.BadgeRuleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ReviewRepository;
import com.BarbershopAppointmentBooking.mvc.service.ReviewQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewQueryServiceImpl implements ReviewQueryService {
    private static final String ACTIVE = "ACTIVE";
    private static final BarberStatsDto NO_REVIEWS = new BarberStatsDto(null, 0L, null);

    private final ReviewRepository reviews;
    private final BadgeRuleRepository badgeRules;

    @Override
    public BarberStatsDto getBarberStats(Long barberId) {
        if (barberId == null) {
            return NO_REVIEWS;
        }
        return getStatsForBarbers(List.of(barberId)).getOrDefault(barberId, NO_REVIEWS);
    }

    @Override
    public Map<Long, BarberStatsDto> getStatsForBarbers(Collection<Long> barberIds) {
        if (barberIds == null || barberIds.isEmpty()) {
            return Map.of();
        }

        List<BadgeRule> activeRules = badgeRules.findByStatusOrderByRankOrderAscIdAsc(ACTIVE);
        Map<Long, BarberStatsDto> statsByBarber = new HashMap<>();
        for (Long id : barberIds) {
            if (id != null) {
                statsByBarber.put(id, NO_REVIEWS);
            }
        }
        if (statsByBarber.isEmpty()) {
            return Map.of();
        }

        for (var summary : reviews.summarizePublishedReviews(statsByBarber.keySet())) {
            long reviewCount = summary.getReviewCount();
            BigDecimal ratingSum = summary.getRatingSum();
            Double avgRating = (reviewCount > 0 && ratingSum != null)
                    ? ratingSum.divide(BigDecimal.valueOf(reviewCount), 1, RoundingMode.HALF_UP).doubleValue()
                    : null;
            String badgeName = (reviewCount > 0 && ratingSum != null)
                    ? resolveBadgeName(activeRules, reviewCount, ratingSum)
                    : null;
            statsByBarber.put(summary.getBarberId(),
                    new BarberStatsDto(avgRating, reviewCount, badgeName));
        }
        return Map.copyOf(statsByBarber);
    }

    private static String resolveBadgeName(List<BadgeRule> activeRules, long reviewCount, BigDecimal ratingSum) {
        BigDecimal count = BigDecimal.valueOf(reviewCount);
        for (BadgeRule rule : activeRules) {
            if (rule.getMinimumReviewCount() == null || rule.getMinimumAverageRating() == null) {
                continue;
            }
            if (reviewCount >= rule.getMinimumReviewCount()
                    && ratingSum.compareTo(rule.getMinimumAverageRating().multiply(count)) >= 0) {
                return rule.getName();
            }
        }
        return null;
    }
}
