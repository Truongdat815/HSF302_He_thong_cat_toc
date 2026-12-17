package com.BarbershopAppointmentBooking.mvc.utils;

import com.BarbershopAppointmentBooking.mvc.service.PayrollService.CreditView;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService.Cycle;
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

    public String review(CreditView credit, Cycle cycle) {
        if (credit.review() != null) return percent(credit.review());
        if (credit.percent() == null) return "Chờ cấu hình";
        // A prior period's credit may appear here because of a later payment or refund.
        if ("OPEN".equals(cycle.status()) && !credit.earnedAt().toLocalDateTime().isBefore(cycle.window().from())) {
            return "Chờ chốt kỳ";
        }
        return "Chưa có dữ liệu";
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
