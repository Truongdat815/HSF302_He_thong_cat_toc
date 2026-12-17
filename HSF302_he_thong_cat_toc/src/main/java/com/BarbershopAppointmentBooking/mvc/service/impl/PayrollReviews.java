package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyService;
import com.BarbershopAppointmentBooking.mvc.service.MonthlyReviewBonusService;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.entity.PayrollPeriod;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Optional;
import java.math.BigDecimal;

@Component
record PayrollReviews(@Value("${payroll.review-enabled:false}") boolean enabled,
                      Optional<MonthlyReviewBonusService> provider) {
    private MonthlyReviewBonusService source() {
        return provider.orElseThrow(() -> new CatalogValidationException("Chưa kết nối dịch vụ thưởng đánh giá."));
    }

    BigDecimal maximum(Long branchId) {
        return enabled ? CommissionPolicyService.percent(source().maximum(branchId)) : BigDecimal.ZERO;
    }

    BigDecimal percent(PayrollPeriod period, Long barberId) {
        if (!enabled) return BigDecimal.ZERO;
        var value = CommissionPolicyService.percent(source().percent(period.getBranchId(), barberId,
                period.getStartsAt(), period.getEndsAt()));
        if (value.compareTo(maximum(period.getBranchId())) > 0)
            throw new CatalogValidationException("Thưởng đánh giá vượt trần.");
        return value;
    }
}
