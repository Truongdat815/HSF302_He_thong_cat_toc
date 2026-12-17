package com.BarbershopAppointmentBooking.mvc.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Integration point for the review module. Percent points, branch-local [from, to). */
public interface MonthlyReviewBonusService {
    BigDecimal maximum(Long branchId);
    BigDecimal percent(Long branchId, Long barberId, OffsetDateTime from, OffsetDateTime to);
}
