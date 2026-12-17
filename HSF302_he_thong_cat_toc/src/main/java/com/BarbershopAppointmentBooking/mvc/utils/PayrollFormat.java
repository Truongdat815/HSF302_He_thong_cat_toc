package com.BarbershopAppointmentBooking.mvc.utils;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class PayrollFormat {
    private static final Locale VI = Locale.forLanguageTag("vi-VN");

    public String money(BigDecimal value) {
        if (value == null) return "—";
        // Cùng quy ước với CatalogFormatter.vnd(): không có phần lẻ, làm tròn đến đồng.
        var format = NumberFormat.getNumberInstance(VI);
        format.setMaximumFractionDigits(0);
        format.setRoundingMode(java.math.RoundingMode.HALF_UP);
        var amount = format.format(value.abs()) + " VNĐ";
        return value.signum() < 0 ? "(" + amount + ")" : amount;
    }

    public String percent(BigDecimal value) {
        return value == null ? "—" : NumberFormat.getNumberInstance(VI).format(value) + "%";
    }

    public String status(String value) {
        return switch (value) {
            case "OPEN" -> "Tạm tính";
            case "CLOSED" -> "Đã chốt";
            case "IMPORTED" -> "Kỳ chuyển đổi";
            case "FUTURE" -> "Kỳ sắp tới";
            case "HISTORY" -> "Kỳ trước";
            case "RANGE" -> "Tra cứu";
            case "DUE" -> "Còn nợ";
            case "EXCESS" -> "Chi dư";
            case "WAITING" -> "Chờ thu";
            case "PAID" -> "Đã chi";
            default -> "Chờ cấu hình";
        };
    }
}
