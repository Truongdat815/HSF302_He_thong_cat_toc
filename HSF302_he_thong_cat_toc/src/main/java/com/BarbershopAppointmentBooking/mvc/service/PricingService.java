package com.BarbershopAppointmentBooking.mvc.service;

import java.math.BigDecimal;

public interface PricingService {
    BigDecimal resolvePrice(Long serviceId, Long barberId);
}
