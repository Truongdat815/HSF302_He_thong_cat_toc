package com.BarbershopAppointmentBooking.mvc.service;

import java.math.BigDecimal;

// The catalog integration will supply a single resolved badge and level, not a list of rewards.
public interface CommissionPolicyBonuses {
    record Bonuses(BigDecimal badge, BigDecimal level) {}
    Bonuses maximum();
    Bonuses forBarber(Long barberId);
}
