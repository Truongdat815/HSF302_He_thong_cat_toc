package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceLevelPriceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class PricingServiceImpl implements PricingService {
    private final ServiceRepository serviceRepository;
    private final BarberRepository barberRepository;
    private final ServiceLevelPriceRepository serviceLevelPriceRepository;

    @Override
    @Transactional(readOnly = true)
    public BigDecimal resolvePrice(Long serviceId, Long barberId) {
        com.BarbershopAppointmentBooking.mvc.entity.Service service = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new BookingException("SERVICE_NOT_FOUND", "Service not found: " + serviceId));
        if (barberId == null) {
            return service.getBasePrice();
        }
        return barberRepository.findById(barberId)
                .filter(barber -> barber.getBarberLevel() != null)
                .flatMap(barber -> serviceLevelPriceRepository
                        .findByServiceIdAndBarberLevelIdAndStatus(service.getId(), barber.getBarberLevel().getId(), "ACTIVE")
                        .map(ServiceLevelPrice::getPrice))
                .orElseGet(service::getBasePrice);
    }
}
