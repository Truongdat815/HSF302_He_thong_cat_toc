package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.response.BarberStatsDto;
import com.BarbershopAppointmentBooking.mvc.repository.ReviewRepository;
import com.BarbershopAppointmentBooking.mvc.service.ReviewQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewQueryServiceImpl implements ReviewQueryService {
    private static final BarberStatsDto NO_REVIEWS = new BarberStatsDto(null, 0L, null);

    private final ReviewRepository reviews;

    @Override
    public BarberStatsDto getBarberStats(Long barberId) {
        return getStatsForBarbers(List.of(barberId)).get(barberId);
    }

    @Override
    public Map<Long, BarberStatsDto> getStatsForBarbers(Collection<Long> barberIds) {
        if (barberIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, BarberStatsDto> statsByBarber = new HashMap<>();
        barberIds.forEach(id -> statsByBarber.put(id, NO_REVIEWS));
        for (var summary : reviews.summarizePublishedReviews(barberIds)) {
            statsByBarber.put(summary.getBarberId(),
                    new BarberStatsDto(summary.getAvgRating(), summary.getReviewCount(), null));
        }
        return Map.copyOf(statsByBarber);
    }
}
