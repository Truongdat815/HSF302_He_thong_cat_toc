package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.response.BarberStatsDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.ReportViews;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BookingHold;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentDetailRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberPortfolioRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BookingHoldRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.NotificationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentAllocationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentRepository;
import com.BarbershopAppointmentBooking.mvc.service.ReportService;
import com.BarbershopAppointmentBooking.mvc.service.ReviewQueryService;
import com.BarbershopAppointmentBooking.mvc.utils.AppointmentTiming;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final String DEFAULT_ZONE_ID = "Asia/Ho_Chi_Minh";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    private static final String STATUS_COMPLETED = "COMPLETED";
    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final String STATUS_NO_SHOW = "NO_SHOW";
    private static final String STATUS_WAITING = "WAITING";
    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_FAILED = "FAILED";
    private static final String TYPE_COLLECTION = "COLLECTION";
    private static final String TYPE_REFUND = "REFUND";

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MM/yyyy");

    private final Clock clock;
    private final BranchRepository branchRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentServiceRepository appointmentServiceRepository;
    private final AppointmentScheduleRepository appointmentScheduleRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentAllocationRepository paymentAllocationRepository;
    private final BookingHoldRepository bookingHoldRepository;
    private final BarberRepository barberRepository;
    private final BarberPortfolioRepository barberPortfolioRepository;
    private final NotificationRepository notificationRepository;
    private final ReviewQueryService reviewQueryService;

    @Override
    public ReportViews.DashboardView getDashboard(Long branchId) {
        BranchContext context = resolveBranchContext(branchId);
        ZoneId zone = context.zone();
        OffsetDateTime now = OffsetDateTime.now(clock).atZoneSameInstant(zone).toOffsetDateTime();
        LocalDate today = now.toLocalDate();

        OffsetDateTime todayStart = startOfDay(today, zone);
        OffsetDateTime todayEnd = startOfDay(today.plusDays(1), zone);
        OffsetDateTime yesterdayStart = startOfDay(today.minusDays(1), zone);

        LocalDate monthStartDate = today.withDayOfMonth(1);
        OffsetDateTime monthStart = startOfDay(monthStartDate, zone);
        OffsetDateTime nextMonthStart = startOfDay(monthStartDate.plusMonths(1), zone);
        OffsetDateTime prevMonthStart = startOfDay(monthStartDate.minusMonths(1), zone);

        OffsetDateTime thirtyDaysStart = now.minusDays(30);
        OffsetDateTime sevenDaysStart = startOfDay(today.minusDays(6), zone);

        List<AppointmentRepository.AppointmentScheduleWindowProjection> todayWindows =
                findFirstStartsAtInRange(todayStart, todayEnd, branchId);
        long todayCount = todayWindows.size();
        if (!todayWindows.isEmpty()) {
            List<Long> todayIds = todayWindows.stream()
                    .map(AppointmentRepository.AppointmentScheduleWindowProjection::getAppointmentId)
                    .toList();
            appointmentRepository.findAllById(todayIds);
        }
        long yesterdayCount = findFirstStartsAtInRange(yesterdayStart, todayStart, branchId).size();

        BigDecimal monthlyNetRevenue = computeNetRevenue(monthStart, nextMonthStart, branchId);
        BigDecimal prevMonthlyNetRevenue = computeNetRevenue(prevMonthStart, monthStart, branchId);
        BigDecimal momGrowthPercent = computeGrowthPercent(monthlyNetRevenue, prevMonthlyNetRevenue);

        List<Appointment> appts30d = findAppointmentsCreatedInRange(thirtyDaysStart, todayEnd, branchId);
        long total30d = appts30d.size();
        long completed30d = countByStatus(appts30d, STATUS_COMPLETED);
        long cancelled30d = countByStatus(appts30d, STATUS_CANCELLED);

        long waitingHoldsCount = branchId == null
                ? bookingHoldRepository.countByStatus(STATUS_WAITING)
                : bookingHoldRepository.countByStatusAndAppointmentBranchId(STATUS_WAITING, branchId);

        UnpaidCompletedSummary unpaidSummary = computeUnpaidCompletedSummary(branchId);

        long draftPortfolioCount = barberPortfolioRepository.countByStatus(STATUS_DRAFT);
        long pendingNotificationCount = notificationRepository.countByStatus(STATUS_PENDING);
        long failedNotificationCount = notificationRepository.countByStatus(STATUS_FAILED);

        TrendChart trendChart = buildSevenDayTrend(today, sevenDaysStart, todayEnd, zone, branchId);
        List<ReportViews.TopBarberRow> topBarbers = buildDashboardTopBarbers(monthStart, nextMonthStart, branchId);
        List<ReportViews.RecentAppointmentRow> recentAppointments = buildRecentAppointments(branchId);

        return new ReportViews.DashboardView(
                context.selectedBranchId(),
                context.selectedBranchName(),
                zone.getId(),
                today,
                "Tháng " + today.format(MONTH_FMT),
                context.branches(),
                todayCount,
                yesterdayCount,
                todayCount - yesterdayCount,
                monthlyNetRevenue,
                prevMonthlyNetRevenue,
                momGrowthPercent,
                total30d,
                completed30d,
                cancelled30d,
                toPercent(completed30d, total30d),
                toPercent(cancelled30d, total30d),
                waitingHoldsCount,
                unpaidSummary.count(),
                unpaidSummary.firstAppointmentId(),
                draftPortfolioCount,
                pendingNotificationCount,
                failedNotificationCount,
                trendChart.points(),
                trendChart.totalCount(),
                trendChart.polylinePoints(),
                trendChart.maxTick(),
                trendChart.midHighTick(),
                trendChart.midLowTick(),
                topBarbers,
                recentAppointments);
    }

    @Override
    public ReportViews.ReportView getReport(LocalDate from, LocalDate to, String preset, Long branchId) {
        BranchContext context = resolveBranchContext(branchId);
        ZoneId zone = context.zone();
        LocalDate today = LocalDate.now(clock.withZone(zone));

        ResolvedRange range = resolveRange(from, to, preset, today);
        OffsetDateTime periodStart = startOfDay(range.from(), zone);
        OffsetDateTime periodEnd = startOfDay(range.to().plusDays(1), zone);

        BigDecimal totalCollected = sumPaymentByType(TYPE_COLLECTION, periodStart, periodEnd, branchId);
        BigDecimal totalRefunded = sumPaymentByType(TYPE_REFUND, periodStart, periodEnd, branchId);
        BigDecimal netRevenue = totalCollected.subtract(totalRefunded);

        long paidAppointmentCount = branchId == null
                ? paymentRepository.countDistinctCollectedAppointmentsInPeriod(periodStart, periodEnd)
                : paymentRepository.countDistinctCollectedAppointmentsInPeriodAndBranch(periodStart, periodEnd, branchId);

        BigDecimal averageOrderValue = paidAppointmentCount > 0
                ? netRevenue.divide(BigDecimal.valueOf(paidAppointmentCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<Appointment> periodAppointments = findAppointmentsCreatedInRange(periodStart, periodEnd, branchId);
        long totalAppointments = periodAppointments.size();
        long pendingCount = countByStatus(periodAppointments, STATUS_PENDING);
        long confirmedCount = countByStatus(periodAppointments, STATUS_CONFIRMED);
        long inProgressCount = countByStatus(periodAppointments, STATUS_IN_PROGRESS);
        long completedCount = countByStatus(periodAppointments, STATUS_COMPLETED);
        long cancelledCount = countByStatus(periodAppointments, STATUS_CANCELLED);
        long noShowCount = countByStatus(periodAppointments, STATUS_NO_SHOW);

        List<Appointment> nonCancelled = periodAppointments.stream()
                .filter(a -> !STATUS_CANCELLED.equalsIgnoreCase(a.getStatus()))
                .toList();
        long comboAppointmentCount = countComboAppointments(nonCancelled);
        BigDecimal comboSharePercent = toPercent(comboAppointmentCount, nonCancelled.size());

        ReturningCustomerSummary returningSummary = computeReturningCustomers(nonCancelled, periodEnd);
        List<ReportViews.CategoryRevenueRow> categoryRevenues = buildCategoryRevenues(periodStart, periodEnd, netRevenue, branchId);
        PeakHoursResult peakHours = buildPeakHours(periodStart, periodEnd, zone, branchId);
        List<ReportViews.ServiceRevenueRow> topServices = buildTopServices(periodStart, periodEnd, branchId);
        List<ReportViews.TopBarberReportRow> topBarbers = buildReportTopBarbers(periodStart, periodEnd, branchId);

        return new ReportViews.ReportView(
                range.from(),
                range.to(),
                range.activePreset(),
                context.selectedBranchId(),
                context.selectedBranchName(),
                zone.getId(),
                context.branches(),
                totalCollected,
                totalRefunded,
                netRevenue,
                paidAppointmentCount,
                averageOrderValue,
                comboAppointmentCount,
                nonCancelled.size(),
                comboSharePercent,
                totalAppointments,
                pendingCount,
                confirmedCount,
                inProgressCount,
                completedCount,
                cancelledCount,
                noShowCount,
                toPercent(completedCount, totalAppointments),
                toPercent(cancelledCount, totalAppointments),
                returningSummary.activeCustomerCount(),
                returningSummary.returningCustomerCount(),
                toPercent(returningSummary.returningCustomerCount(), returningSummary.activeCustomerCount()),
                peakHours.summary(),
                categoryRevenues,
                peakHours.buckets(),
                topServices,
                topBarbers);
    }

    private BranchContext resolveBranchContext(Long branchId) {
        List<Branch> activeBranches = branchRepository.findByStatusOrderByIdAsc(STATUS_ACTIVE);
        Branch selected = null;
        if (branchId != null) {
            selected = branchRepository.findById(branchId)
                    .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy chi nhánh được chọn."));
        }
        String rawZone = selected != null
                ? selected.getTimezone()
                : (!activeBranches.isEmpty() ? activeBranches.get(0).getTimezone() : DEFAULT_ZONE_ID);
        ZoneId zone = parseZone(rawZone);

        List<ReportViews.BranchOption> options = new ArrayList<>();
        boolean selectedPresent = false;
        for (Branch branch : activeBranches) {
            options.add(new ReportViews.BranchOption(branch.getId(), branch.getName(), branch.getStatus()));
            if (selected != null && Objects.equals(branch.getId(), selected.getId())) {
                selectedPresent = true;
            }
        }
        if (selected != null && !selectedPresent) {
            options.add(new ReportViews.BranchOption(selected.getId(), selected.getName(), selected.getStatus()));
        }
        return new BranchContext(
                selected != null ? selected.getId() : null,
                selected != null ? selected.getName() : "Tất cả chi nhánh",
                zone,
                options);
    }

    private ZoneId parseZone(String zoneId) {
        if (zoneId == null || zoneId.isBlank()) {
            return ZoneId.of(DEFAULT_ZONE_ID);
        }
        try {
            return ZoneId.of(zoneId.trim());
        } catch (RuntimeException ex) {
            return ZoneId.of(DEFAULT_ZONE_ID);
        }
    }

    private ResolvedRange resolveRange(LocalDate from, LocalDate to, String preset, LocalDate today) {
        if (from != null || to != null) {
            LocalDate resolvedFrom = from != null ? from : to.withDayOfMonth(1);
            LocalDate resolvedTo = to != null ? to : today;
            if (resolvedFrom.isAfter(resolvedTo)) {
                throw new Tv5ValidationException("Ngày bắt đầu không được sau ngày kết thúc.");
            }
            return new ResolvedRange(resolvedFrom, resolvedTo, "custom");
        }

        String normalizedPreset = preset == null || preset.isBlank()
                ? "month"
                : preset.trim().toLowerCase(Locale.ROOT);
        return switch (normalizedPreset) {
            case "today" -> new ResolvedRange(today, today, "today");
            case "7d" -> new ResolvedRange(today.minusDays(6), today, "7d");
            case "30d" -> new ResolvedRange(today.minusDays(29), today, "30d");
            default -> new ResolvedRange(today.withDayOfMonth(1), today, "month");
        };
    }

    private OffsetDateTime startOfDay(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toOffsetDateTime();
    }

    private BigDecimal computeNetRevenue(OffsetDateTime from, OffsetDateTime to, Long branchId) {
        BigDecimal collected = sumPaymentByType(TYPE_COLLECTION, from, to, branchId);
        BigDecimal refunded = sumPaymentByType(TYPE_REFUND, from, to, branchId);
        return collected.subtract(refunded);
    }

    private BigDecimal sumPaymentByType(String type, OffsetDateTime from, OffsetDateTime to, Long branchId) {
        BigDecimal result = branchId == null
                ? paymentRepository.sumSucceededAmountByTypeInPeriod(type, from, to)
                : paymentRepository.sumSucceededAmountByTypeInPeriodAndBranch(type, from, to, branchId);
        return result != null ? result : BigDecimal.ZERO;
    }

    private BigDecimal computeGrowthPercent(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return current.subtract(previous)
                .multiply(ONE_HUNDRED)
                .divide(previous, 1, RoundingMode.HALF_UP);
    }

    private List<Appointment> findAppointmentsCreatedInRange(OffsetDateTime from, OffsetDateTime to, Long branchId) {
        return branchId == null
                ? appointmentRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(from, to)
                : appointmentRepository.findByBranchIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(branchId, from, to);
    }

    private List<AppointmentRepository.AppointmentScheduleWindowProjection> findFirstStartsAtInRange(
            OffsetDateTime from, OffsetDateTime to, Long branchId) {
        return branchId == null
                ? appointmentRepository.findFirstStartsAtInRange(from, to)
                : appointmentRepository.findFirstStartsAtInRangeAndBranch(from, to, branchId);
    }

    private UnpaidCompletedSummary computeUnpaidCompletedSummary(Long branchId) {
        List<Appointment> completedAppointments = branchId == null
                ? appointmentRepository.findByStatusOrderByCreatedAtDesc(STATUS_COMPLETED)
                : appointmentRepository.findByBranchIdAndStatusOrderByCreatedAtDesc(branchId, STATUS_COMPLETED);
        if (completedAppointments.isEmpty()) {
            return new UnpaidCompletedSummary(0L, null);
        }

        List<Long> completedIds = completedAppointments.stream().map(Appointment::getId).toList();
        Map<Long, BigDecimal> netPaidByAppointment = loadNetPaidByAppointment(completedIds);

        long unpaidCount = 0L;
        Long firstUnpaidId = null;
        for (Appointment appointment : completedAppointments) {
            BigDecimal agreedTotal = computeAgreedTotal(appointment.getId());
            BigDecimal netPaid = netPaidByAppointment.getOrDefault(appointment.getId(), BigDecimal.ZERO);
            if (agreedTotal.compareTo(BigDecimal.ZERO) > 0 && netPaid.compareTo(agreedTotal) < 0) {
                unpaidCount++;
                if (firstUnpaidId == null) {
                    firstUnpaidId = appointment.getId();
                }
            }
        }
        return new UnpaidCompletedSummary(unpaidCount, firstUnpaidId);
    }

    private BigDecimal computeAgreedTotal(Long appointmentId) {
        BigDecimal total = BigDecimal.ZERO;
        for (AppointmentService line : appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointmentId)) {
            if (!STATUS_CANCELLED.equalsIgnoreCase(line.getStatus()) && line.getAgreedPrice() != null) {
                total = total.add(line.getAgreedPrice());
            }
        }
        return total;
    }

    private Map<Long, BigDecimal> loadNetPaidByAppointment(Collection<Long> appointmentIds) {
        if (appointmentIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, BigDecimal> netPaidMap = new HashMap<>();
        for (PaymentRepository.AppointmentNetPaidProjection row :
                paymentRepository.summarizeNetPaidByAppointments(appointmentIds)) {
            netPaidMap.put(row.getAppointmentId(), row.getNetPaid() != null ? row.getNetPaid() : BigDecimal.ZERO);
        }
        return netPaidMap;
    }

    private TrendChart buildSevenDayTrend(LocalDate today,
                                          OffsetDateTime sevenDaysStart,
                                          OffsetDateTime todayEnd,
                                          ZoneId zone,
                                          Long branchId) {
        List<AppointmentRepository.AppointmentScheduleWindowProjection> windows =
                findFirstStartsAtInRange(sevenDaysStart, todayEnd, branchId);

        Map<LocalDate, Long> countsByDay = new HashMap<>();
        for (AppointmentRepository.AppointmentScheduleWindowProjection row : windows) {
            if (row.getFirstStartsAt() != null) {
                LocalDate localDate = row.getFirstStartsAt().atZoneSameInstant(zone).toLocalDate();
                countsByDay.merge(localDate, 1L, Long::sum);
            }
        }

        long maxCount = 0L;
        long totalCount = 0L;
        List<LocalDate> dates = new ArrayList<>(7);
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            dates.add(date);
            long count = countsByDay.getOrDefault(date, 0L);
            totalCount += count;
            if (count > maxCount) {
                maxCount = count;
            }
        }

        long chartMax = Math.max(3L, ((maxCount + 2) / 3) * 3);
        List<ReportViews.DailyTrendPoint> points = new ArrayList<>(7);
        List<String> polylineCoords = new ArrayList<>(7);
        for (int idx = 0; idx < dates.size(); idx++) {
            LocalDate date = dates.get(idx);
            long count = countsByDay.getOrDefault(date, 0L);
            int svgX = 65 + idx * 75;
            int svgY = (int) Math.round(155.0 - (count * 135.0 / chartMax));
            int barHeight = maxCount == 0 ? 0 : (int) Math.round(count * 100.0 / maxCount);
            polylineCoords.add(svgX + "," + svgY);
            points.add(new ReportViews.DailyTrendPoint(
                    date,
                    date.format(DAY_FMT),
                    formatVietnameseWeekday(date.getDayOfWeek()),
                    count,
                    svgX,
                    svgY,
                    barHeight,
                    date.equals(today)));
        }

        return new TrendChart(
                points,
                totalCount,
                String.join(" ", polylineCoords),
                chartMax,
                (chartMax * 2) / 3,
                chartMax / 3);
    }

    private String formatVietnameseWeekday(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "T2";
            case TUESDAY -> "T3";
            case WEDNESDAY -> "T4";
            case THURSDAY -> "T5";
            case FRIDAY -> "T6";
            case SATURDAY -> "T7";
            case SUNDAY -> "CN";
        };
    }

    private List<ReportViews.TopBarberRow> buildDashboardTopBarbers(OffsetDateTime from,
                                                                    OffsetDateTime to,
                                                                    Long branchId) {
        List<AppointmentDetailRepository.BarberCompletionProjection> completions = branchId == null
                ? appointmentDetailRepository.countCompletedAppointmentsByBarberInPeriod(from, to)
                : appointmentDetailRepository.countCompletedAppointmentsByBarberInPeriodAndBranch(from, to, branchId);
        if (completions.isEmpty()) {
            return List.of();
        }

        Map<Long, Long> completedByBarber = new HashMap<>();
        for (AppointmentDetailRepository.BarberCompletionProjection row : completions) {
            completedByBarber.put(row.getBarberId(), row.getCompletedAppointments());
        }

        Set<Long> barberIds = completedByBarber.keySet();
        Map<Long, Barber> barbersById = loadBarbersById(barberIds);
        Map<Long, BarberStatsDto> statsByBarber = reviewQueryService.getStatsForBarbers(barberIds);

        List<BarberMetricsTemp> sorted = new ArrayList<>();
        for (Long barberId : barberIds) {
            Barber barber = barbersById.get(barberId);
            BarberStatsDto stats = statsByBarber.getOrDefault(barberId, new BarberStatsDto(null, 0L, null));
            sorted.add(new BarberMetricsTemp(
                    barberId,
                    resolveBarberName(barber, barberId),
                    resolveBarberBranchName(barber),
                    completedByBarber.getOrDefault(barberId, 0L),
                    stats.avgRating(),
                    stats.reviewCount(),
                    stats.badgeName()));
        }

        sorted.sort(Comparator
                .comparingLong(BarberMetricsTemp::completed).reversed()
                .thenComparing(BarberMetricsTemp::avgRating, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Comparator.comparingLong(BarberMetricsTemp::reviewCount).reversed())
                .thenComparingLong(BarberMetricsTemp::barberId));

        List<BarberMetricsTemp> top5 = sorted.stream().limit(5).toList();
        long maxCompleted = top5.isEmpty() ? 0L : top5.get(0).completed();

        List<ReportViews.TopBarberRow> rows = new ArrayList<>(top5.size());
        for (BarberMetricsTemp item : top5) {
            int barPercent = maxCompleted > 0
                    ? Math.max(8, (int) Math.round(item.completed() * 100.0 / maxCompleted))
                    : 0;
            rows.add(new ReportViews.TopBarberRow(
                    item.barberId(),
                    item.barberName(),
                    item.branchName(),
                    item.completed(),
                    item.avgRating(),
                    item.reviewCount(),
                    item.badgeName(),
                    barPercent));
        }
        return rows;
    }

    private List<ReportViews.RecentAppointmentRow> buildRecentAppointments(Long branchId) {
        List<Appointment> candidates = branchId == null
                ? appointmentRepository.findAllByOrderByCreatedAtDesc()
                : appointmentRepository.findByBranchIdOrderByCreatedAtDesc(branchId);
        List<Appointment> recent = candidates.stream().limit(8).toList();
        if (recent.isEmpty()) {
            return List.of();
        }

        List<Long> appointmentIds = recent.stream().map(Appointment::getId).toList();
        Map<Long, BigDecimal> netPaidMap = loadNetPaidByAppointment(appointmentIds);
        Map<Long, BookingHold> holdMap = new HashMap<>();
        for (BookingHold hold : bookingHoldRepository.findByAppointmentIdIn(appointmentIds)) {
            if (hold.getAppointment() != null) {
                holdMap.put(hold.getAppointment().getId(), hold);
            }
        }

        List<ReportViews.RecentAppointmentRow> rows = new ArrayList<>(recent.size());
        for (Appointment appointment : recent) {
            Long id = appointment.getId();
            List<AppointmentService> lines = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(id);
            Set<String> serviceNames = new LinkedHashSet<>();
            BigDecimal agreedTotal = BigDecimal.ZERO;
            String fallbackBarber = null;
            for (AppointmentService line : lines) {
                if (line.getServiceNameSnapshot() != null && !line.getServiceNameSnapshot().isBlank()) {
                    serviceNames.add(line.getServiceNameSnapshot());
                }
                if (!STATUS_CANCELLED.equalsIgnoreCase(line.getStatus()) && line.getAgreedPrice() != null) {
                    agreedTotal = agreedTotal.add(line.getAgreedPrice());
                }
                if (fallbackBarber == null && line.getPricingBarber() != null) {
                    fallbackBarber = resolveBarberName(line.getPricingBarber(), line.getPricingBarber().getId());
                }
            }

            List<AppointmentDetail> details =
                    appointmentDetailRepository.findByAppointmentScheduleAppointmentServiceAppointmentIdOrderByStartsAtAsc(id);
            OffsetDateTime scheduledAt = null;
            OffsetDateTime lastEnd;
            String primaryBarberName = null;
            if (!details.isEmpty()) {
                lastEnd = details.stream().map(AppointmentDetail::getEndsAt).max(OffsetDateTime::compareTo).orElse(null);
                AppointmentDetail firstDetail = details.get(0);
                scheduledAt = firstDetail.getStartsAt();
                if (firstDetail.getBarber() != null) {
                    primaryBarberName = resolveBarberName(firstDetail.getBarber(), firstDetail.getBarber().getId());
                }
            } else {
                List<AppointmentSchedule> schedules =
                        appointmentScheduleRepository.findByAppointmentServiceAppointmentIdOrderByStartsAtAsc(id);
                lastEnd = schedules.stream().map(AppointmentSchedule::getEndsAt).max(OffsetDateTime::compareTo).orElse(null);
                if (!schedules.isEmpty()) {
                    scheduledAt = schedules.get(0).getStartsAt();
                }
            }

            BookingHold hold = holdMap.get(id);
            String customerName = appointment.getContactName();
            if ((customerName == null || customerName.isBlank())
                    && appointment.getCustomer() != null
                    && appointment.getCustomer().getAccount() != null) {
                customerName = appointment.getCustomer().getAccount().getFullName();
            }

            rows.add(new ReportViews.RecentAppointmentRow(
                    id,
                    appointment.getAppointmentCode(),
                    customerName != null ? customerName : "Khách lẻ",
                    appointment.getContactPhone(),
                    appointment.getBranch() != null ? appointment.getBranch().getName() : "",
                    serviceNames.isEmpty() ? "—" : String.join(", ", serviceNames),
                    primaryBarberName != null ? primaryBarberName : (fallbackBarber != null ? fallbackBarber : "Chưa phân công"),
                    scheduledAt,
                    appointment.getCreatedAt(),
                    agreedTotal,
                    netPaidMap.getOrDefault(id, BigDecimal.ZERO),
                    AppointmentTiming.overdue(appointment.getStatus(), lastEnd, OffsetDateTime.now(clock))
                            ? "OVERDUE" : appointment.getStatus(),
                    hold != null ? hold.getStatus() : "NONE"));
        }
        return rows;
    }

    private long countComboAppointments(List<Appointment> nonCancelled) {
        if (nonCancelled.isEmpty()) {
            return 0L;
        }
        List<Long> ids = nonCancelled.stream().map(Appointment::getId).toList();
        long comboCount = 0L;
        for (AppointmentRepository.ComboFlagProjection flag : appointmentRepository.findComboFlagsByAppointmentIds(ids)) {
            if (flag.getHasCombo() != null && flag.getHasCombo() > 0) {
                comboCount++;
            }
        }
        return comboCount;
    }

    private ReturningCustomerSummary computeReturningCustomers(List<Appointment> nonCancelled, OffsetDateTime periodEnd) {
        Set<Long> activeCustomerIds = nonCancelled.stream()
                .map(Appointment::getCustomer)
                .filter(Objects::nonNull)
                .map(c -> c.getId())
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (activeCustomerIds.isEmpty()) {
            return new ReturningCustomerSummary(0L, 0L);
        }

        long returningCount = 0L;
        for (AppointmentRepository.CustomerVisitProjection row :
                appointmentRepository.summarizeCompletedVisitsByCustomersBefore(activeCustomerIds, periodEnd)) {
            if (row.getVisitCount() >= 2L) {
                returningCount++;
            }
        }
        return new ReturningCustomerSummary(activeCustomerIds.size(), returningCount);
    }

    private List<ReportViews.CategoryRevenueRow> buildCategoryRevenues(OffsetDateTime from,
                                                                       OffsetDateTime to,
                                                                       BigDecimal netRevenue,
                                                                       Long branchId) {
        List<PaymentAllocationRepository.CategoryRevenueProjection> rows = branchId == null
                ? paymentAllocationRepository.summarizeNetRevenueByCategory(from, to)
                : paymentAllocationRepository.summarizeNetRevenueByCategoryAndBranch(from, to, branchId);
        if (rows.isEmpty()) {
            return List.of();
        }

        List<ReportViews.CategoryRevenueRow> result = new ArrayList<>(rows.size());
        for (PaymentAllocationRepository.CategoryRevenueProjection row : rows) {
            BigDecimal catNet = row.getNetRevenue() != null ? row.getNetRevenue() : BigDecimal.ZERO;
            BigDecimal sharePercent = BigDecimal.ZERO;
            int barWidth = 0;
            if (netRevenue.compareTo(BigDecimal.ZERO) > 0 && catNet.compareTo(BigDecimal.ZERO) > 0) {
                sharePercent = catNet.multiply(ONE_HUNDRED).divide(netRevenue, 1, RoundingMode.HALF_UP);
                barWidth = Math.max(0, Math.min(100, sharePercent.setScale(0, RoundingMode.HALF_UP).intValue()));
            }
            result.add(new ReportViews.CategoryRevenueRow(
                    row.getCategoryId(),
                    row.getCategoryName(),
                    catNet,
                    row.getAppointmentCount(),
                    sharePercent,
                    barWidth));
        }
        return result;
    }

    private PeakHoursResult buildPeakHours(OffsetDateTime from, OffsetDateTime to, ZoneId zone, Long branchId) {
        Map<Integer, Long> countsByHour = new LinkedHashMap<>();
        for (int h = 8; h <= 21; h++) {
            countsByHour.put(h, 0L);
        }
        for (AppointmentRepository.AppointmentScheduleWindowProjection row : findFirstStartsAtInRange(from, to, branchId)) {
            if (row.getFirstStartsAt() != null) {
                int hour = row.getFirstStartsAt().atZoneSameInstant(zone).getHour();
                if (hour >= 8 && hour <= 21) {
                    countsByHour.merge(hour, 1L, Long::sum);
                }
            }
        }

        long maxCount = countsByHour.values().stream().mapToLong(Long::longValue).max().orElse(0L);
        List<ReportViews.PeakHourBucket> buckets = new ArrayList<>(14);
        List<String> peakLabels = new ArrayList<>();
        for (Map.Entry<Integer, Long> entry : countsByHour.entrySet()) {
            int hour = entry.getKey();
            long count = entry.getValue();
            boolean isPeak = maxCount > 0 && count == maxCount;
            String label = String.format(Locale.ROOT, "%02d:00", hour);
            if (isPeak) {
                peakLabels.add(label + "–" + String.format(Locale.ROOT, "%02d:00", hour + 1));
            }
            int intensity = maxCount == 0 ? 0 : (int) Math.round(count * 100.0 / maxCount);
            buckets.add(new ReportViews.PeakHourBucket(hour, label, count, intensity, isPeak));
        }

        String summary = maxCount == 0
                ? "Chưa có dữ liệu"
                : String.join(", ", peakLabels) + " (" + maxCount + " lượt)";
        return new PeakHoursResult(buckets, summary);
    }

    private List<ReportViews.ServiceRevenueRow> buildTopServices(OffsetDateTime from, OffsetDateTime to, Long branchId) {
        List<PaymentAllocationRepository.ServiceRevenueProjection> projections = branchId == null
                ? paymentAllocationRepository.summarizeNetRevenueByService(from, to)
                : paymentAllocationRepository.summarizeNetRevenueByServiceAndBranch(from, to, branchId);
        List<PaymentAllocationRepository.ServiceRevenueProjection> top = projections.stream().limit(10).toList();
        if (top.isEmpty()) {
            return List.of();
        }

        BigDecimal maxRev = top.stream()
                .map(PaymentAllocationRepository.ServiceRevenueProjection::getNetRevenue)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        List<ReportViews.ServiceRevenueRow> rows = new ArrayList<>(top.size());
        for (PaymentAllocationRepository.ServiceRevenueProjection row : top) {
            BigDecimal net = row.getNetRevenue() != null ? row.getNetRevenue() : BigDecimal.ZERO;
            int barWidth = 0;
            if (maxRev.compareTo(BigDecimal.ZERO) > 0 && net.compareTo(BigDecimal.ZERO) > 0) {
                barWidth = Math.max(4, Math.min(100,
                        net.multiply(ONE_HUNDRED).divide(maxRev, 0, RoundingMode.HALF_UP).intValue()));
            }
            rows.add(new ReportViews.ServiceRevenueRow(
                    row.getServiceId(),
                    row.getServiceName(),
                    row.getCategoryName(),
                    net,
                    row.getAppointmentCount(),
                    barWidth));
        }
        return rows;
    }

    private List<ReportViews.TopBarberReportRow> buildReportTopBarbers(OffsetDateTime from, OffsetDateTime to, Long branchId) {
        List<AppointmentDetailRepository.BarberCompletionProjection> completions = branchId == null
                ? appointmentDetailRepository.countCompletedAppointmentsByBarberInPeriod(from, to)
                : appointmentDetailRepository.countCompletedAppointmentsByBarberInPeriodAndBranch(from, to, branchId);
        List<PaymentAllocationRepository.BarberRevenueProjection> revenues = branchId == null
                ? paymentAllocationRepository.summarizeNetRevenueByPricingBarber(from, to)
                : paymentAllocationRepository.summarizeNetRevenueByPricingBarberAndBranch(from, to, branchId);

        Map<Long, Long> completedMap = new HashMap<>();
        for (AppointmentDetailRepository.BarberCompletionProjection row : completions) {
            completedMap.put(row.getBarberId(), row.getCompletedAppointments());
        }

        Map<Long, BigDecimal> revenueMap = new HashMap<>();
        for (PaymentAllocationRepository.BarberRevenueProjection row : revenues) {
            revenueMap.put(row.getBarberId(), row.getNetRevenue() != null ? row.getNetRevenue() : BigDecimal.ZERO);
        }

        Set<Long> barberIds = new LinkedHashSet<>();
        barberIds.addAll(completedMap.keySet());
        barberIds.addAll(revenueMap.keySet());
        if (barberIds.isEmpty()) {
            return List.of();
        }

        Map<Long, Barber> barbersById = loadBarbersById(barberIds);
        Map<Long, BarberStatsDto> statsByBarber = reviewQueryService.getStatsForBarbers(barberIds);

        List<ReportViews.TopBarberReportRow> rows = new ArrayList<>(barberIds.size());
        for (Long barberId : barberIds) {
            Barber barber = barbersById.get(barberId);
            BarberStatsDto stats = statsByBarber.getOrDefault(barberId, new BarberStatsDto(null, 0L, null));
            rows.add(new ReportViews.TopBarberReportRow(
                    barberId,
                    resolveBarberName(barber, barberId),
                    resolveBarberBranchName(barber),
                    completedMap.getOrDefault(barberId, 0L),
                    revenueMap.getOrDefault(barberId, BigDecimal.ZERO),
                    stats.avgRating(),
                    stats.reviewCount(),
                    stats.badgeName()));
        }

        rows.sort(Comparator
                .comparing(ReportViews.TopBarberReportRow::netRevenue, Comparator.reverseOrder())
                .thenComparing(Comparator.comparingLong(ReportViews.TopBarberReportRow::completedAppointments).reversed())
                .thenComparing(ReportViews.TopBarberReportRow::avgRating, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparingLong(ReportViews.TopBarberReportRow::barberId));

        return rows.stream().limit(10).toList();
    }

    private Map<Long, Barber> loadBarbersById(Collection<Long> barberIds) {
        if (barberIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Barber> result = new HashMap<>();
        for (Barber barber : barberRepository.findAllById(barberIds)) {
            result.put(barber.getId(), barber);
        }
        return result;
    }

    private String resolveBarberName(Barber barber, Long barberId) {
        if (barber != null && barber.getAccount() != null && barber.getAccount().getFullName() != null) {
            return barber.getAccount().getFullName();
        }
        return "Thợ #" + barberId;
    }

    private String resolveBarberBranchName(Barber barber) {
        if (barber != null && barber.getBranch() != null && barber.getBranch().getName() != null) {
            return barber.getBranch().getName();
        }
        return "";
    }

    private long countByStatus(List<Appointment> appointments, String status) {
        return appointments.stream().filter(a -> status.equalsIgnoreCase(a.getStatus())).count();
    }

    private BigDecimal toPercent(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(numerator)
                .multiply(ONE_HUNDRED)
                .divide(BigDecimal.valueOf(denominator), 1, RoundingMode.HALF_UP);
    }

    private record BranchContext(Long selectedBranchId, String selectedBranchName, ZoneId zone,
                                 List<ReportViews.BranchOption> branches) {
    }

    private record ResolvedRange(LocalDate from, LocalDate to, String activePreset) {
    }

    private record UnpaidCompletedSummary(long count, Long firstAppointmentId) {
    }

    private record TrendChart(List<ReportViews.DailyTrendPoint> points, long totalCount, String polylinePoints,
                              long maxTick, long midHighTick, long midLowTick) {
    }

    private record BarberMetricsTemp(Long barberId, String barberName, String branchName, long completed,
                                    Double avgRating, long reviewCount, String badgeName) {
    }

    private record ReturningCustomerSummary(long activeCustomerCount, long returningCustomerCount) {
    }

    private record PeakHoursResult(List<ReportViews.PeakHourBucket> buckets, String summary) {
    }
}
