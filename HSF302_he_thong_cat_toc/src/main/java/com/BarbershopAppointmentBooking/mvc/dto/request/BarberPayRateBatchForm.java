package com.BarbershopAppointmentBooking.mvc.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BarberPayRateBatchForm(List<Long> barberIds, Long serviceId, List<Long> stageIds,
                                     List<BigDecimal> percentages, LocalDate effectiveFrom) {}
