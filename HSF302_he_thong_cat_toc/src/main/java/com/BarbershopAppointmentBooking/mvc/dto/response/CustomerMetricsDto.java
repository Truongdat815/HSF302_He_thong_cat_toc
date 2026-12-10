package com.BarbershopAppointmentBooking.mvc.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CustomerMetricsDto(
        Long customerId,
        long visitCount,
        BigDecimal netSpend,
        OffsetDateTime lastVisitAt) {

    public CustomerMetricsDto {
        netSpend = netSpend != null ? netSpend : BigDecimal.ZERO;
    }
}
