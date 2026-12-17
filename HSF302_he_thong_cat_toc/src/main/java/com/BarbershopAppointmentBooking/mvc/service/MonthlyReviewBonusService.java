package com.BarbershopAppointmentBooking.mvc.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;

/** Integration point for the review module. Percent points, branch-local [from, to). */
public interface MonthlyReviewBonusService {
    BigDecimal maximum(Long branchId);
    BigDecimal percent(Long branchId, Long barberId, OffsetDateTime from, OffsetDateTime to);

    record BranchOption(Long id, String name) {}
    record Tier(int minimum, BigDecimal percent) {}
    record BarberPreview(
            Long barberId,
            String barberName,
            String levelName,
            long publishedReviewCount,
            long qualifiedOrderCount,
            Integer matchedMinimum,
            BigDecimal bonusPercent
    ) {}
    record AdminPreviewPage(
            List<BranchOption> branches,
            Long branchId,
            String branchName,
            YearMonth month,
            LocalDateTime windowFrom,
            LocalDateTime windowTo,
            String periodStatus,
            List<Tier> tiers,
            BigDecimal maxAllowedReviewPercent,
            BigDecimal maxBaseAndShiftPercent,
            BigDecimal maxBadgePercent,
            BigDecimal maxLevelPercent,
            List<BarberPreview> barbers
    ) {}

    AdminPreviewPage preview(Long branchId, YearMonth month);
    void changeTier(Long branchId, Integer original, Integer minimum, BigDecimal percent, boolean remove);
}
