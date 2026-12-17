package com.BarbershopAppointmentBooking.mvc.utils;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

@Component
public class CatalogFormatter {
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");

    /** Giá dịch vụ niêm yết: như vnd(), riêng giá 0 hiển thị "Miễn phí". */
    public String money(BigDecimal amount) {
        if (amount == null) return "—";
        if (amount.signum() == 0) return "Miễn phí";
        return vnd(amount);
    }

    /**
     * Định dạng tiền dùng chung toàn hệ thống: "180.000 VNĐ".
     * Dấu chấm ngăn nghìn, không có phần lẻ (làm tròn đến đồng); null hiển thị "0 VNĐ".
     */
    public String vnd(BigDecimal amount) {
        NumberFormat format = NumberFormat.getNumberInstance(VIETNAMESE);
        format.setMaximumFractionDigits(0);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount == null ? BigDecimal.ZERO : amount) + " VNĐ";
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
