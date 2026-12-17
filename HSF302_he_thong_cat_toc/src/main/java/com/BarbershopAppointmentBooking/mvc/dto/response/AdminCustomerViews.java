package com.BarbershopAppointmentBooking.mvc.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** Dữ liệu cho trang Admin quản lý khách và hạng (F31). */
public final class AdminCustomerViews {

    private AdminCustomerViews() {
    }

    /** Một dòng trong bảng khách. Số lượt, chi tiêu, lần gần nhất lấy từ CustomerMetricsService của TV5. */
    public record Row(Long customerId, String fullName, String phone, String email,
                      Long favoriteBarberId, String favoriteBarberName,
                      long visitCount, BigDecimal netSpend, OffsetDateTime lastVisitAt,
                      Long tierId, String tierName, boolean tierActive, boolean active) {
    }

    /** Một trang kết quả kèm bộ lọc đang dùng. */
    public record CustomerPage(List<Row> rows, int page, int totalPages, long totalElements,
                               String query, Long tierId, String status) {

        public boolean hasPrevious() {
            return page > 0;
        }

        public boolean hasNext() {
            return page + 1 < totalPages;
        }
    }

    /** Một hạng khách và số khách đang được gán. */
    public record Tier(Long id, String name, String description, boolean active, long customerCount) {
    }
}
