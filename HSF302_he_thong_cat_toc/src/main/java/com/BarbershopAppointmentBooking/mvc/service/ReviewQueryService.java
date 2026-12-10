package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.response.BarberStatsDto;

import java.util.Collection;
import java.util.Map;

public interface ReviewQueryService {
    BarberStatsDto getBarberStats(Long barberId);

    Map<Long, BarberStatsDto> getStatsForBarbers(Collection<Long> barberIds);
}
