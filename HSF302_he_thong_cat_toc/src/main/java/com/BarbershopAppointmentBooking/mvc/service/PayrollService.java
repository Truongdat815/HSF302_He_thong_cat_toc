package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;

public interface PayrollService {
    record Option(Long id, String name) {}
    record RateView(String barber, String stage, BigDecimal percent, LocalDate from) {}
    record BarberPay(Long barberId, String name, BigDecimal earnedInMonth, BigDecimal paidInMonth,
                     BigDecimal excessPaid, BigDecimal payable, long unconfigured) {}
    record CreditView(String barber, String code, String service, String stage, BigDecimal percent,
                      BigDecimal earned, BigDecimal cleared, BigDecimal paid, OffsetDateTime earnedAt) {}
    record PayoutView(String barber, String reference, BigDecimal amount, OffsetDateTime paidAt) {}
    record Page(List<Option> barbers, List<Option> stages, List<RateView> rates, List<BarberPay> totals,
                List<CreditView> credits, List<PayoutView> payouts) {}

    void saveRate(Long barberId, Long stageId, LocalDate effectiveFrom, @Valid BarberPayRateForm form);
    void creditCompletedParts(Long lineId, OffsetDateTime completedAt);
    Page month(YearMonth month, Long barberId);
    BigDecimal recordPayout(Long barberId, Long adminId, String reference, BigDecimal expectedAmount);
}
