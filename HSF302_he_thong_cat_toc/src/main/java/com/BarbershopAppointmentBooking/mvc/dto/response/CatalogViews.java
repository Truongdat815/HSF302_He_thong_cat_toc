package com.BarbershopAppointmentBooking.mvc.dto.response;

import java.math.BigDecimal;
import java.util.List;

public final class CatalogViews {
    private CatalogViews() {}

    public record Option(Long id, String name) {}

    public record ServiceCard(Long id, String name, String description, String imageUrl, Long branchId,
                              String branchName, Long categoryId, String categoryName, boolean combo,
                              BigDecimal price, long duration, long bookingCount) {}

    public record BarberCard(Long id, String name, String avatarUrl, String bio, Long branchId, String branchName,
                             Long levelId, String levelName, List<Option> specialties, List<Long> serviceIds,
                             Integer experienceYears, BarberStatsDto stats, long bookingCount) {}

    public record Page<T>(List<T> rows, int number, int totalPages, int totalItems, int start, int end) {}

    public record Home(List<ServiceCard> services, List<BarberCard> barbers,
                       List<ServiceCard> featuredServices, List<BarberCard> featuredBarbers,
                       long reviewCount, Double averageRating) {}
}
