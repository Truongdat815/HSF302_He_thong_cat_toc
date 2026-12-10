package com.BarbershopAppointmentBooking.mvc.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public final class ReportViews {

    private ReportViews() {
    }

    public record BranchOption(
            Long id,
            String name,
            String status) {
    }

    public record DailyTrendPoint(
            LocalDate date,
            String dayLabel,
            String weekdayLabel,
            long count,
            int svgX,
            int svgY,
            int barHeightPercent,
            boolean today) {
    }

    public record TopBarberRow(
            Long barberId,
            String barberName,
            String branchName,
            long completedAppointments,
            Double avgRating,
            long reviewCount,
            String badgeName,
            int barPercent) {
    }

    public record RecentAppointmentRow(
            Long appointmentId,
            String appointmentCode,
            String customerName,
            String contactPhone,
            String branchName,
            String servicesSummary,
            String primaryBarberName,
            OffsetDateTime scheduledAt,
            OffsetDateTime createdAt,
            BigDecimal agreedTotal,
            BigDecimal netPaid,
            String status,
            String holdStatus) {

        public RecentAppointmentRow {
            agreedTotal = agreedTotal != null ? agreedTotal : BigDecimal.ZERO;
            netPaid = netPaid != null ? netPaid : BigDecimal.ZERO;
        }
    }

    public record DashboardView(
            Long selectedBranchId,
            String selectedBranchName,
            String timezone,
            LocalDate today,
            String currentMonthLabel,
            List<BranchOption> branches,
            long todayAppointmentsCount,
            long yesterdayAppointmentsCount,
            long todayDelta,
            BigDecimal monthlyNetRevenue,
            BigDecimal prevMonthlyNetRevenue,
            BigDecimal momGrowthPercent,
            long totalAppointments30d,
            long completedAppointments30d,
            long cancelledAppointments30d,
            BigDecimal completionRate30d,
            BigDecimal cancellationRate30d,
            long waitingHoldsCount,
            long unpaidCompletedCount,
            Long firstUnpaidCompletedAppointmentId,
            long draftPortfolioCount,
            long pendingNotificationCount,
            long failedNotificationCount,
            List<DailyTrendPoint> sevenDayTrend,
            long sevenDayTotalCount,
            String trendPolylinePoints,
            long trendMaxTick,
            long trendMidHighTick,
            long trendMidLowTick,
            List<TopBarberRow> topBarbers,
            List<RecentAppointmentRow> recentAppointments) {

        public DashboardView {
            branches = branches != null ? List.copyOf(branches) : List.of();
            monthlyNetRevenue = monthlyNetRevenue != null ? monthlyNetRevenue : BigDecimal.ZERO;
            prevMonthlyNetRevenue = prevMonthlyNetRevenue != null ? prevMonthlyNetRevenue : BigDecimal.ZERO;
            completionRate30d = completionRate30d != null ? completionRate30d : BigDecimal.ZERO;
            cancellationRate30d = cancellationRate30d != null ? cancellationRate30d : BigDecimal.ZERO;
            sevenDayTrend = sevenDayTrend != null ? List.copyOf(sevenDayTrend) : List.of();
            topBarbers = topBarbers != null ? List.copyOf(topBarbers) : List.of();
            recentAppointments = recentAppointments != null ? List.copyOf(recentAppointments) : List.of();
        }
    }

    public record CategoryRevenueRow(
            Long categoryId,
            String categoryName,
            BigDecimal netRevenue,
            long appointmentCount,
            BigDecimal sharePercent,
            int barWidthPercent) {

        public CategoryRevenueRow {
            netRevenue = netRevenue != null ? netRevenue : BigDecimal.ZERO;
            sharePercent = sharePercent != null ? sharePercent : BigDecimal.ZERO;
        }
    }

    public record ServiceRevenueRow(
            Long serviceId,
            String serviceName,
            String categoryName,
            BigDecimal netRevenue,
            long appointmentCount,
            int barWidthPercent) {

        public ServiceRevenueRow {
            netRevenue = netRevenue != null ? netRevenue : BigDecimal.ZERO;
        }
    }

    public record PeakHourBucket(
            int hour,
            String label,
            long appointmentCount,
            int intensityPercent,
            boolean peak) {
    }

    public record TopBarberReportRow(
            Long barberId,
            String barberName,
            String branchName,
            long completedAppointments,
            BigDecimal netRevenue,
            Double avgRating,
            long reviewCount,
            String badgeName) {

        public TopBarberReportRow {
            netRevenue = netRevenue != null ? netRevenue : BigDecimal.ZERO;
        }
    }

    public record ReportView(
            LocalDate from,
            LocalDate to,
            String activePreset,
            Long selectedBranchId,
            String selectedBranchName,
            String timezone,
            List<BranchOption> branches,
            BigDecimal totalCollected,
            BigDecimal totalRefunded,
            BigDecimal netRevenue,
            long paidAppointmentCount,
            BigDecimal averageOrderValue,
            long comboAppointmentCount,
            long nonCancelledAppointmentCount,
            BigDecimal comboSharePercent,
            long totalAppointments,
            long pendingCount,
            long confirmedCount,
            long inProgressCount,
            long completedCount,
            long cancelledCount,
            long noShowCount,
            BigDecimal completionRate,
            BigDecimal cancellationRate,
            long activeCustomerCount,
            long returningCustomerCount,
            BigDecimal returningCustomerRate,
            String peakHourSummary,
            List<CategoryRevenueRow> categoryRevenues,
            List<PeakHourBucket> peakHours,
            List<ServiceRevenueRow> topServices,
            List<TopBarberReportRow> topBarbers) {

        public ReportView {
            branches = branches != null ? List.copyOf(branches) : List.of();
            totalCollected = totalCollected != null ? totalCollected : BigDecimal.ZERO;
            totalRefunded = totalRefunded != null ? totalRefunded : BigDecimal.ZERO;
            netRevenue = netRevenue != null ? netRevenue : BigDecimal.ZERO;
            averageOrderValue = averageOrderValue != null ? averageOrderValue : BigDecimal.ZERO;
            comboSharePercent = comboSharePercent != null ? comboSharePercent : BigDecimal.ZERO;
            completionRate = completionRate != null ? completionRate : BigDecimal.ZERO;
            cancellationRate = cancellationRate != null ? cancellationRate : BigDecimal.ZERO;
            returningCustomerRate = returningCustomerRate != null ? returningCustomerRate : BigDecimal.ZERO;
            categoryRevenues = categoryRevenues != null ? List.copyOf(categoryRevenues) : List.of();
            peakHours = peakHours != null ? List.copyOf(peakHours) : List.of();
            topServices = topServices != null ? List.copyOf(topServices) : List.of();
            topBarbers = topBarbers != null ? List.copyOf(topBarbers) : List.of();
        }
    }
}
