package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;

public interface PayrollService {
    record Period(LocalDateTime from, LocalDateTime to) {
        public Period {
            if (from == null || to == null || !from.isBefore(to)) {
                throw new CatalogValidationException("Chọn đủ hai mốc thời gian. Kết thúc phải sau bắt đầu.");
            }
        }

        public boolean contains(OffsetDateTime instant, String timezone) {
            var local = instant.atZoneSameInstant(ZoneId.of(timezone)).toLocalDateTime();
            return !local.isBefore(from) && local.isBefore(to);
        }
    }
    record Option(Long id, String name) {}
    record BarberPay(Long barberId, String name, BigDecimal earnedInMonth, BigDecimal paidInMonth,
                     BigDecimal excessPaid, BigDecimal payable, long unconfigured) {}
    record CreditView(String barber, String code, String service, String stage, BigDecimal percent,
                      BigDecimal earned, BigDecimal cleared, BigDecimal paid, OffsetDateTime earnedAt,
                      BigDecimal base, BigDecimal shift, BigDecimal badge, BigDecimal level, Boolean combo) {}
    record PayoutView(String barber, String reference, BigDecimal amount, OffsetDateTime paidAt) {}
    record Page(List<Option> barbers, List<BarberPay> totals,
                List<CreditView> credits, List<PayoutView> payouts) {}

    void saveRate(Long branchId, Long barberId, Long stageId, LocalDate effectiveFrom, @Valid BarberPayRateForm form);
    void creditCompletedParts(Long lineId, OffsetDateTime completedAt);
    Page month(YearMonth month, Long barberId);
    Page statement(Long branchId, YearMonth month, Long barberId, Period period);
    BigDecimal recordPayout(Long branchId, Long barberId, Long adminId, String reference, BigDecimal expectedAmount);
    BigDecimal recordPayout(Long branchId, Long barberId, Long adminId, String reference, BigDecimal expectedAmount, Period period);
}
