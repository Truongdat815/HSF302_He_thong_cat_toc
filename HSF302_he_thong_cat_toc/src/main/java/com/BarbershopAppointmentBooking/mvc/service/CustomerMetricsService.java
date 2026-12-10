package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerMetricsDto;

import java.util.Collection;
import java.util.Map;

public interface CustomerMetricsService {
    CustomerMetricsDto getVisitAndSpend(Long customerId);

    Map<Long, CustomerMetricsDto> getVisitAndSpendForCustomers(Collection<Long> customerIds);
}
