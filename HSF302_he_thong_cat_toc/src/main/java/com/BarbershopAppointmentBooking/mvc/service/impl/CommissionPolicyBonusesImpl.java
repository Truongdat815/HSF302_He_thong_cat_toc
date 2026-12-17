package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.entity.BadgeRule;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.repository.BadgeRuleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberLevelRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyBonuses;
import com.BarbershopAppointmentBooking.mvc.service.ReviewQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommissionPolicyBonusesImpl implements CommissionPolicyBonuses {
    private static final String ACTIVE = "ACTIVE";

    private final BadgeRuleRepository badgeRuleRepository;
    private final BarberLevelRepository barberLevelRepository;
    private final BarberRepository barberRepository;
    private final ReviewQueryService reviewQueryService;

    @Override
    public Bonuses maximum() {
        BigDecimal maxBadge = badgeRuleRepository.findByStatusOrderByRankOrderAscIdAsc(ACTIVE).stream()
                .map(BadgeRule::getCommissionBonusPercent)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        BigDecimal maxLevel = barberLevelRepository.findByStatusOrderByRankOrderAscIdAsc(ACTIVE).stream()
                .map(BarberLevel::getCommissionBonusPercent)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        return new Bonuses(maxBadge, maxLevel);
    }

    @Override
    public Bonuses forBarber(Long barberId) {
        BigDecimal levelBonus = barberRepository.findById(barberId)
                .map(barber -> barber.getBarberLevel())
                .filter(level -> ACTIVE.equalsIgnoreCase(level.getStatus()))
                .map(BarberLevel::getCommissionBonusPercent)
                .orElse(BigDecimal.ZERO);

        String badgeName = reviewQueryService.getBarberStats(barberId).badgeName();
        BigDecimal badgeBonus = BigDecimal.ZERO;
        if (badgeName != null && !badgeName.isBlank()) {
            badgeBonus = badgeRuleRepository.findByStatusOrderByRankOrderAscIdAsc(ACTIVE).stream()
                    .filter(rule -> badgeName.equalsIgnoreCase(rule.getName()))
                    .map(BadgeRule::getCommissionBonusPercent)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(BigDecimal.ZERO);
        }
        return new Bonuses(badgeBonus, levelBonus);
    }
}
