package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class PricingServiceImpl implements PricingService {
    private final BookingService booking;

    @Override
    public BigDecimal resolvePrice(Long serviceId, Long barberId) {
        return booking.resolveServicePrice(serviceId, barberId);
    }
}
