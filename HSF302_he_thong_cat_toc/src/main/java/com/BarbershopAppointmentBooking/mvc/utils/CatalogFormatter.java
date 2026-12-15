package com.BarbershopAppointmentBooking.mvc.utils;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

@Component
public class CatalogFormatter {
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");

    public String money(BigDecimal amount) {
        if (amount.signum() == 0) return "Miễn phí";
        NumberFormat format = NumberFormat.getNumberInstance(VIETNAMESE);
        format.setMaximumFractionDigits(2);
        return format.format(amount) + " VNĐ";
    }

    public String rating(BigDecimal average) {
        if (average == null) return "-";
        NumberFormat format = NumberFormat.getNumberInstance(VIETNAMESE);
        format.setMinimumFractionDigits(1);
        format.setMaximumFractionDigits(1);
        return format.format(average.setScale(1, RoundingMode.HALF_UP));
    }

    public static BigDecimal formAmount(BigDecimal amount) {
        if (amount == null) return null;
        BigDecimal normalized = amount.stripTrailingZeros();
        return normalized.scale() < 0 ? normalized.setScale(0) : normalized;
    }
}
