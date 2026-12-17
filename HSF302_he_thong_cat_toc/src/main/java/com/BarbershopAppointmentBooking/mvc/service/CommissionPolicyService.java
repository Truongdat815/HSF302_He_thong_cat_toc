package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateBatchForm;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface CommissionPolicyService {
    record Tier(int minimum, BigDecimal percent) {}
    record BranchTiers(Long id, String name, List<Tier> tiers) {}
    record Choice(Long id, String label, int eligibleCount, BigDecimal currentPercent) {}
    record ServiceRate(Long id, Long serviceId, String branchName, String serviceName, boolean combo,
                       int barberCount, BigDecimal percent, LocalDate from, LocalDate to, boolean upcoming) {}
    record Settings(List<Choice> services, BranchTiers branch,
                    List<ServiceRate> rates, LocalDate today, BigDecimal maxBase, BigDecimal maxShift,
                    CommissionPolicyBonuses.Bonuses extra, BigDecimal reviewMax) {}

    Settings settings(Long branchId);
    void saveBatch(Long branchId, BarberPayRateBatchForm form);
    void disable(Long branchId, Long id, LocalDate end);
    void changeTier(Long branchId, Integer original, Integer minimum, BigDecimal percent, boolean remove);
    BigDecimal shiftBonus(Long branchId, long count);

    static BigDecimal percent(BigDecimal input) {
        if (input == null || input.signum() < 0 || input.compareTo(BigDecimal.valueOf(100)) > 0
                || input.stripTrailingZeros().scale() > 2) {
            throw new CatalogValidationException("Tỷ lệ phải từ 0 đến 100% và có tối đa 2 chữ số thập phân.");
        }
        return input.setScale(2);
    }

    static BigDecimal total(BigDecimal base, BigDecimal shift, BigDecimal badge, BigDecimal level, BigDecimal review) {
        var sum = percent(base).add(percent(shift)).add(percent(badge)).add(percent(level)).add(percent(review));
        if (sum.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new CatalogValidationException("Tổng tỷ lệ " + sum.toPlainString() + "% vượt giới hạn 100%. Hãy giảm tỷ lệ hoặc mức thưởng.");
        }
        return sum;
    }
}
