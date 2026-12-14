package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateBatchForm;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public interface CommissionPolicyService {
    record Tier(int minimum, BigDecimal percent) {}
    record BranchTiers(Long id, String name, List<Tier> tiers) {}
    record Choice(Long id, String label, Set<Long> eligible) {}
    record Rate(Long id, Long barberId, Long stageId, Long serviceId, boolean combo, String barber, String name,
                BigDecimal percent, LocalDate from, LocalDate to) {}
    record Settings(List<Choice> services, List<Choice> stages, List<BranchTiers> branches,
                    List<Rate> rates, LocalDate today, BigDecimal maxBase, BigDecimal maxShift,
                    CommissionPolicyBonuses.Bonuses extra) {}

    Settings settings();
    void saveBatch(BarberPayRateBatchForm form);
    void disable(Long id, LocalDate end);
    void changeTier(Long branchId, Integer original, Integer minimum, BigDecimal percent, boolean remove);
    BigDecimal shiftBonus(Long branchId, long count);

    static BigDecimal percent(BigDecimal input) {
        if (input == null || input.signum() < 0 || input.compareTo(BigDecimal.valueOf(100)) > 0
                || input.stripTrailingZeros().scale() > 2) {
            throw new CatalogValidationException("Tỷ lệ phải từ 0 đến 100% và có tối đa 2 chữ số thập phân.");
        }
        return input.setScale(2);
    }

    static BigDecimal total(BigDecimal base, BigDecimal shift, BigDecimal badge, BigDecimal level) {
        var sum = percent(base).add(percent(shift)).add(percent(badge)).add(percent(level));
        if (sum.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new CatalogValidationException("Tổng tỷ lệ " + sum.toPlainString() + "% vượt giới hạn 100%. Hãy giảm tỷ lệ hoặc mức thưởng.");
        }
        return sum;
    }
}
