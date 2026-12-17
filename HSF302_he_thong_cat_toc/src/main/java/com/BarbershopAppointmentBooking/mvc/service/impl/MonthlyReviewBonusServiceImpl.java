package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.entity.BadgeRule;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPayRate;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.PayrollPeriod;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.BadgeRuleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberCommissionRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberLevelRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberPayRateRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PayrollPeriodRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ReviewRepository;
import com.BarbershopAppointmentBooking.mvc.service.MonthlyReviewBonusService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MonthlyReviewBonusServiceImpl implements MonthlyReviewBonusService {
    private static final String ACTIVE = "ACTIVE";
    private static final String OPEN = "OPEN";
    private static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";
    private static final ZoneId DEFAULT_ZONE = ZoneId.of(DEFAULT_TIMEZONE);
    private static final short DEFAULT_CLOSING_DAY = 25;
    private static final BigDecimal ZERO_PERCENT = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
    private static final BigDecimal DEFAULT_SHIFT_MAX = new BigDecimal("10.00");
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal MIN_RATING_LOWER = new BigDecimal("1.00");
    private static final BigDecimal MIN_RATING_UPPER = new BigDecimal("5.00");

    private final BranchRepository branchRepository;
    private final BarberRepository barberRepository;
    private final BarberPayRateRepository barberPayRateRepository;
    private final BadgeRuleRepository badgeRuleRepository;
    private final BarberLevelRepository barberLevelRepository;
    private final PayrollPeriodRepository payrollPeriodRepository;
    private final BarberCommissionRepository barberCommissionRepository;
    private final ReviewRepository reviewRepository;
    private final ObjectMapper mapper;
    private final Clock clock;

    @Override
    public BigDecimal maximum(Long branchId) {
        if (branchId == null) {
            return ZERO_PERCENT;
        }
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy chi nhánh."));
        return maxTierPercent(parseReviewTiers(branch.getPayrollReviewTiers()));
    }

    @Override
    public BigDecimal percent(Long branchId, Long barberId, OffsetDateTime from, OffsetDateTime to) {
        if (branchId == null || barberId == null || from == null || to == null || !from.isBefore(to)) {
            return ZERO_PERCENT;
        }
        Branch branch = branchRepository.findById(branchId).orElse(null);
        if (branch == null) {
            return ZERO_PERCENT;
        }
        List<Tier> tiers = parseReviewTiers(branch.getPayrollReviewTiers());
        if (tiers.isEmpty()) {
            return ZERO_PERCENT;
        }
        List<ReviewRepository.BarberOrderRatingSummary> summaries =
                reviewRepository.summarizePeriodOrdersForBarber(branchId, barberId, from, to);
        Tier matched = matchTier(tiers, summaries);
        return matched == null ? ZERO_PERCENT : matched.percent();
    }

    @Override
    public AdminPreviewPage preview(Long branchId, YearMonth month) {
        List<Branch> allBranches = branchRepository.findAll(Sort.by("id"));
        if (allBranches.isEmpty()) {
            if (branchId != null) {
                throw new Tv5ValidationException("Không tìm thấy chi nhánh.");
            }
            YearMonth fallbackMonth = month != null ? month : YearMonth.now(clock.withZone(DEFAULT_ZONE));
            return new AdminPreviewPage(
                    List.of(),
                    null,
                    null,
                    fallbackMonth,
                    null,
                    null,
                    null,
                    List.of(),
                    ZERO_PERCENT,
                    ZERO_PERCENT,
                    ZERO_PERCENT,
                    ZERO_PERCENT,
                    List.of()
            );
        }

        Branch selectedBranch = branchId == null
                ? allBranches.getFirst()
                : allBranches.stream()
                        .filter(b -> branchId.equals(b.getId()))
                        .findFirst()
                        .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy chi nhánh."));

        List<BranchOption> branchOptions = allBranches.stream()
                .map(b -> new BranchOption(b.getId(), b.getName()))
                .toList();

        PeriodSlice period = resolvePeriodReadOnly(selectedBranch, month);
        List<Tier> tiers = parseReviewTiers(selectedBranch.getPayrollReviewTiers());
        CapBreakdown caps = computeCaps(selectedBranch);

        Map<Long, List<ReviewRepository.BarberOrderRatingSummary>> summariesByBarber = new HashMap<>();
        Map<Long, Long> reviewCountsByBarber = new HashMap<>();
        for (ReviewRepository.BarberOrderRatingSummary summary : reviewRepository.summarizePeriodOrdersForBranch(
                selectedBranch.getId(), period.startsAt(), period.endsAt())) {
            reviewCountsByBarber.merge(summary.getBarberId(), summary.getReviewCount(), Long::sum);
            summariesByBarber.computeIfAbsent(summary.getBarberId(), ignored -> new ArrayList<>()).add(summary);
        }

        BigDecimal fallbackMinRating = tiers.stream()
                .map(Tier::minRating)
                .min(BigDecimal::compareTo)
                .orElse(DEFAULT_MIN_RATING);

        List<BarberPreview> barbers = new ArrayList<>();
        for (Barber barber : barberRepository.payrollRoster(selectedBranch.getId())) {
            long reviewCount = reviewCountsByBarber.getOrDefault(barber.getId(), 0L);
            List<ReviewRepository.BarberOrderRatingSummary> barberSummaries =
                    summariesByBarber.getOrDefault(barber.getId(), List.of());
            Tier matched = matchTier(tiers, barberSummaries);
            BigDecimal evaluatedMinRating = matched != null ? matched.minRating() : fallbackMinRating;
            long qualifiedCount = countQualifiedOrders(barberSummaries, evaluatedMinRating);
            barbers.add(new BarberPreview(
                    barber.getId(),
                    barber.getAccount().getFullName(),
                    barber.getBarberLevel() != null ? barber.getBarberLevel().getName() : null,
                    reviewCount,
                    qualifiedCount,
                    matched != null ? matched.minimum() : null,
                    matched != null ? matched.percent() : ZERO_PERCENT,
                    matched != null ? matched.minRating() : null,
                    evaluatedMinRating
            ));
        }

        return new AdminPreviewPage(
                branchOptions,
                selectedBranch.getId(),
                selectedBranch.getName(),
                period.month(),
                period.startsAt().atZoneSameInstant(period.zone()).toLocalDateTime(),
                period.endsAt().atZoneSameInstant(period.zone()).toLocalDateTime(),
                period.status(),
                tiers,
                caps.maxAllowedReview(),
                caps.maxBaseAndShift(),
                caps.maxBadge(),
                caps.maxLevel(),
                barbers
        );
    }

    @Override
    @Transactional
    public void changeTier(Long branchId,
                           Integer original,
                           BigDecimal originalMinRating,
                           Integer minimum,
                           BigDecimal minRating,
                           BigDecimal percent,
                           boolean remove) {
        if (branchId == null) {
            throw new Tv5ValidationException("Không tìm thấy chi nhánh.");
        }
        Branch branch = branchRepository.findByIdForUpdate(branchId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy chi nhánh."));

        TreeMap<TierKey, BigDecimal> tiers = new TreeMap<>();
        parseReviewTiers(branch.getPayrollReviewTiers())
                .forEach(t -> tiers.put(new TierKey(t.minimum(), t.minRating()), t.percent()));

        if (original != null) {
            TierKey originalKey = resolveOriginalKey(tiers, original, originalMinRating);
            if (originalKey == null || tiers.remove(originalKey) == null) {
                throw new Tv5ValidationException("Bậc thưởng đã thay đổi. Hãy tải lại trang.");
            }
        }
        if (remove) {
            if (original == null) {
                throw new Tv5ValidationException("Không tìm thấy bậc thưởng cần xóa.");
            }
        } else {
            if (minimum == null || minimum < 1) {
                throw new Tv5ValidationException("Số đơn đạt chuẩn tối thiểu phải từ 1 trở lên.");
            }
            BigDecimal normalizedRating = normalizeMinRating(minRating);
            TierKey nextKey = new TierKey(minimum, normalizedRating);
            if (tiers.containsKey(nextKey)) {
                throw new Tv5ValidationException("Đã tồn tại bậc thưởng với cùng số đơn tối thiểu và ngưỡng sao này.");
            }
            tiers.put(nextKey, normalizePercent(percent));
        }

        List<Tier> updated = tiers.entrySet().stream()
                .map(entry -> new Tier(entry.getKey().minimum(), entry.getKey().minRating(), entry.getValue()))
                .toList();
        BigDecimal newMaxReview = maxTierPercent(updated);
        CapBreakdown caps = computeCaps(branch);
        if (!remove || newMaxReview.signum() > 0) {
            if (newMaxReview.compareTo(caps.headroomConfig()) > 0) {
                throw new Tv5ValidationException("Tổng hoa hồng tối đa vượt 100%. Thưởng đánh giá tháng tối đa còn "
                        + formatPercent(caps.headroomConfig().max(BigDecimal.ZERO)) + "%.");
            }
            if (newMaxReview.compareTo(caps.headroomOpen()) > 0) {
                throw new Tv5ValidationException("Tổng hoa hồng trong kỳ đang mở vượt 100%. Thưởng đánh giá tháng tối đa còn "
                        + formatPercent(caps.headroomOpen().max(BigDecimal.ZERO)) + "%.");
            }
        }

        branch.setPayrollReviewTiers(mapper.writeValueAsString(updated));
        branch.setUpdatedAt(OffsetDateTime.now(clock));
        branchRepository.saveAndFlush(branch);
    }

    private CapBreakdown computeCaps(Branch branch) {
        LocalDate today = LocalDate.now(clock.withZone(DEFAULT_ZONE));
        BigDecimal maxBase = barberPayRateRepository.findCurrentAndFuture(today, branch.getId()).stream()
                .map(BarberPayRate::getCommissionPercent)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .map(v -> v.setScale(2, RoundingMode.HALF_UP))
                .orElse(ZERO_PERCENT);
        BigDecimal maxShift = parseMaxShiftPercent(branch.getPayrollShiftTiers());
        BigDecimal maxBadge = badgeRuleRepository.findByStatusOrderByRankOrderAscIdAsc(ACTIVE).stream()
                .map(BadgeRule::getCommissionBonusPercent)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .map(v -> v.setScale(2, RoundingMode.HALF_UP))
                .orElse(ZERO_PERCENT);
        BigDecimal maxLevel = barberLevelRepository.findByStatusOrderByRankOrderAscIdAsc(ACTIVE).stream()
                .map(BarberLevel::getCommissionBonusPercent)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .map(v -> v.setScale(2, RoundingMode.HALF_UP))
                .orElse(ZERO_PERCENT);
        BigDecimal maxOpenWithoutReview = Optional.ofNullable(
                barberCommissionRepository.findMaxOpenCommissionPercentWithoutReview(branch.getId()))
                .map(v -> v.setScale(2, RoundingMode.HALF_UP))
                .orElse(ZERO_PERCENT);

        BigDecimal maxBaseAndShift = maxBase.add(maxShift).setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal headroomConfig = ONE_HUNDRED.subtract(maxBaseAndShift).subtract(maxBadge).subtract(maxLevel);
        BigDecimal headroomOpen = ONE_HUNDRED.subtract(maxOpenWithoutReview);
        BigDecimal maxAllowedReview = headroomConfig.min(headroomOpen).max(ZERO_PERCENT).setScale(2, RoundingMode.UNNECESSARY);
        return new CapBreakdown(maxAllowedReview, maxBaseAndShift, maxBadge, maxLevel, headroomConfig, headroomOpen);
    }

    private PeriodSlice resolvePeriodReadOnly(Branch branch, YearMonth selected) {
        String tz = branch.getTimezone() != null && !branch.getTimezone().isBlank()
                ? branch.getTimezone()
                : DEFAULT_TIMEZONE;
        ZoneId zone = ZoneId.of(tz);
        short baseClosingDay = branch.getPayrollClosingDay() != null ? branch.getPayrollClosingDay() : DEFAULT_CLOSING_DAY;
        OffsetDateTime now = OffsetDateTime.now(clock);

        PayrollPeriod openDb = payrollPeriodRepository.findByBranchIdAndStatus(branch.getId(), OPEN).orElse(null);
        PeriodSlice current;
        short effClosing = baseClosingDay;
        Short effNext = branch.getPayrollNextClosingDay();
        LocalDate effChange = branch.getPayrollChangeMonth();

        if (openDb != null) {
            ZoneId openZone = zoneOf(openDb.getTimezone(), zone);
            short openDay = openDb.getClosingDay() != null ? openDb.getClosingDay() : baseClosingDay;
            effClosing = openDay;
            current = new PeriodSlice(
                    YearMonth.from(openDb.getPayrollMonth()),
                    openDb.getStartsAt(),
                    openDb.getEndsAt(),
                    openZone,
                    openDb.getStatus(),
                    openDay,
                    true
            );
        } else {
            PayrollPeriod prior = payrollPeriodRepository.findFirstByBranchIdOrderByEndsAtDesc(branch.getId()).orElse(null);
            YearMonth startMonth;
            if (prior != null) {
                startMonth = YearMonth.from(prior.getPayrollMonth()).plusMonths(1);
            } else {
                OffsetDateTime firstEarned = barberCommissionRepository.firstEarned(branch.getId());
                startMonth = monthAt((firstEarned == null ? now : firstEarned).atZoneSameInstant(zone).toLocalDate(), baseClosingDay);
            }
            current = buildVirtualPeriod(
                    startMonth,
                    prior != null ? prior.getEndsAt() : null,
                    effClosing,
                    effNext,
                    effChange,
                    zone,
                    OPEN
            );
            if (effChange != null && !startMonth.atDay(1).isBefore(effChange)) {
                effClosing = current.closingDay();
                effChange = null;
                effNext = null;
            }
        }

        while (!current.endsAt().isAfter(now)) {
            YearMonth nextMonth = current.month().plusMonths(1);
            current = buildVirtualPeriod(nextMonth, current.endsAt(), effClosing, effNext, effChange, zone, OPEN);
            if (effChange != null && !nextMonth.atDay(1).isBefore(effChange)) {
                effClosing = current.closingDay();
                effChange = null;
                effNext = null;
            }
        }

        YearMonth targetMonth = selected != null ? selected : current.month();
        if (targetMonth.equals(current.month()) && current.fromDb()) {
            return current;
        }
        Optional<PayrollPeriod> saved = payrollPeriodRepository.findByBranchIdAndPayrollMonth(
                branch.getId(), targetMonth.atDay(1));
        if (saved.isPresent()) {
            PayrollPeriod p = saved.get();
            return new PeriodSlice(
                    targetMonth,
                    p.getStartsAt(),
                    p.getEndsAt(),
                    zoneOf(p.getTimezone(), zone),
                    p.getStatus(),
                    p.getClosingDay() != null ? p.getClosingDay() : baseClosingDay,
                    true
            );
        }
        if (targetMonth.equals(current.month())) {
            return current;
        }
        String status = targetMonth.isAfter(current.month()) ? "FUTURE" : "HISTORY";
        return buildVirtualPeriod(
                targetMonth,
                null,
                baseClosingDay,
                branch.getPayrollNextClosingDay(),
                branch.getPayrollChangeMonth(),
                zone,
                status
        );
    }

    private static PeriodSlice buildVirtualPeriod(YearMonth month,
                                                    OffsetDateTime priorEndsAt,
                                                    short defaultClosingDay,
                                                    Short nextClosingDay,
                                                    LocalDate changeMonth,
                                                    ZoneId zone,
                                                    String status) {
        short day = defaultClosingDay;
        OffsetDateTime start = priorEndsAt != null
                ? priorEndsAt
                : boundary(month.minusMonths(1), day).atStartOfDay(zone).toOffsetDateTime();
        if (changeMonth != null && !month.atDay(1).isBefore(changeMonth)) {
            if (nextClosingDay != null) {
                day = nextClosingDay;
            }
            if (month.atDay(1).isAfter(changeMonth)) {
                start = boundary(month.minusMonths(1), day).atStartOfDay(zone).toOffsetDateTime();
            }
        }
        OffsetDateTime end = boundary(month, day).atStartOfDay(zone).toOffsetDateTime();
        return new PeriodSlice(month, start, end, zone, status, day, false);
    }

    private static LocalDate boundary(YearMonth month, int day) {
        return month.atDay(Math.min(day, month.lengthOfMonth())).plusDays(1);
    }

    private static YearMonth monthAt(LocalDate date, int day) {
        return YearMonth.from(date).plusMonths(date.getDayOfMonth() > day ? 1 : 0);
    }

    private static ZoneId zoneOf(String rawTimezone, ZoneId fallback) {
        return rawTimezone != null && !rawTimezone.isBlank() ? ZoneId.of(rawTimezone) : fallback;
    }

    private List<Tier> parseReviewTiers(String rawTiers) {
        JsonNode root = parseJsonNode(rawTiers);
        if (root == null || !root.isArray()) {
            return List.of();
        }
        List<Tier> parsed = new ArrayList<>();
        for (JsonNode node : root) {
            JsonNode minNode = node.get("minimum");
            BigDecimal minRating = extractDecimal(node.get("minRating"));
            BigDecimal pct = extractDecimal(node.get("percent"));
            if (minNode != null && minNode.isNumber() && pct != null) {
                parsed.add(new Tier(
                        minNode.asInt(),
                        minRating != null ? minRating : DEFAULT_MIN_RATING,
                        pct
                ));
            }
        }
        parsed.sort(Comparator.comparingInt(Tier::minimum).thenComparing(Tier::minRating));
        return List.copyOf(parsed);
    }

    private BigDecimal parseMaxShiftPercent(String rawTiers) {
        JsonNode root = parseJsonNode(rawTiers);
        if (root == null) {
            return DEFAULT_SHIFT_MAX;
        }
        if (!root.isArray()) {
            return ZERO_PERCENT;
        }
        BigDecimal max = ZERO_PERCENT;
        for (JsonNode node : root) {
            BigDecimal pct = extractDecimal(node.get("percent"));
            if (pct != null && pct.compareTo(max) > 0) {
                max = pct;
            }
        }
        return max;
    }

    private JsonNode parseJsonNode(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        JsonNode root = mapper.readTree(raw);
        if (root == null || root.isNull()) {
            return null;
        }
        if (root.isString()) {
            String unwrapped = root.asString();
            if (unwrapped == null || unwrapped.isBlank()) {
                return null;
            }
            root = mapper.readTree(unwrapped);
            if (root == null || root.isNull()) {
                return null;
            }
        }
        return root;
    }

    private static BigDecimal extractDecimal(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.decimalValue().setScale(2, RoundingMode.HALF_UP);
        }
        if (node.isString()) {
            String value = node.asString();
            if (value != null && !value.isBlank()) {
                return new BigDecimal(value.strip()).setScale(2, RoundingMode.HALF_UP);
            }
        }
        return null;
    }

    private static BigDecimal maxTierPercent(List<Tier> tiers) {
        return tiers.stream()
                .map(Tier::percent)
                .max(BigDecimal::compareTo)
                .orElse(ZERO_PERCENT);
    }

    private static TierKey resolveOriginalKey(TreeMap<TierKey, BigDecimal> tiers,
                                                int originalMinimum,
                                                BigDecimal originalMinRating) {
        if (originalMinimum < 1) {
            return null;
        }
        if (originalMinRating != null) {
            BigDecimal scaled = originalMinRating.setScale(2, RoundingMode.HALF_UP);
            TierKey exact = new TierKey(originalMinimum, scaled);
            return tiers.containsKey(exact) ? exact : null;
        }
        List<TierKey> matches = tiers.keySet().stream()
                .filter(k -> k.minimum() == originalMinimum)
                .toList();
        return matches.size() == 1 ? matches.getFirst() : null;
    }

    private static Tier matchTier(List<Tier> tiers, List<ReviewRepository.BarberOrderRatingSummary> summaries) {
        if (tiers.isEmpty() || summaries.isEmpty()) {
            return null;
        }
        Map<BigDecimal, Long> qualifiedByRating = new HashMap<>();
        Tier best = null;
        Comparator<Tier> preference = Comparator.comparing(Tier::percent)
                .thenComparing(Tier::minRating)
                .thenComparingInt(Tier::minimum);
        for (Tier tier : tiers) {
            long count = qualifiedByRating.computeIfAbsent(
                    tier.minRating(),
                    threshold -> countQualifiedOrders(summaries, threshold));
            if (count >= tier.minimum() && (best == null || preference.compare(tier, best) > 0)) {
                best = tier;
            }
        }
        return best;
    }

    private static long countQualifiedOrders(List<ReviewRepository.BarberOrderRatingSummary> summaries,
                                             BigDecimal minRating) {
        return summaries.stream()
                .filter(summary -> isQualifiedOrder(summary, minRating))
                .count();
    }

    private static boolean isQualifiedOrder(ReviewRepository.BarberOrderRatingSummary summary, BigDecimal minRating) {
        if (summary.getReviewCount() <= 0 || summary.getRatingSum() == null) {
            return false;
        }
        BigDecimal requiredSum = minRating.multiply(BigDecimal.valueOf(summary.getReviewCount()));
        return summary.getRatingSum().compareTo(requiredSum) >= 0;
    }

    private static BigDecimal normalizeMinRating(BigDecimal raw) {
        if (raw == null || raw.compareTo(MIN_RATING_LOWER) < 0 || raw.compareTo(MIN_RATING_UPPER) > 0) {
            throw new Tv5ValidationException("Ngưỡng số sao đánh giá phải từ 1.00 đến 5.00.");
        }
        try {
            if (raw.stripTrailingZeros().scale() > 2) {
                throw new Tv5ValidationException("Ngưỡng số sao đánh giá chỉ hỗ trợ tối đa 2 chữ số thập phân.");
            }
            return raw.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new Tv5ValidationException("Ngưỡng số sao đánh giá chỉ hỗ trợ tối đa 2 chữ số thập phân.", ex);
        }
    }

    private record TierKey(int minimum, BigDecimal minRating) implements Comparable<TierKey> {
        @Override
        public int compareTo(TierKey other) {
            int cmp = Integer.compare(this.minimum, other.minimum);
            return cmp != 0 ? cmp : this.minRating.compareTo(other.minRating);
        }
    }

    private static BigDecimal normalizePercent(BigDecimal raw) {
        if (raw == null || raw.signum() < 0 || raw.compareTo(ONE_HUNDRED) > 0) {
            throw new Tv5ValidationException("Mức thưởng hoa hồng phải từ 0 đến 100%.");
        }
        try {
            if (raw.stripTrailingZeros().scale() > 2) {
                throw new Tv5ValidationException("Mức thưởng hoa hồng chỉ hỗ trợ tối đa 2 chữ số thập phân.");
            }
            return raw.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new Tv5ValidationException("Mức thưởng hoa hồng chỉ hỗ trợ tối đa 2 chữ số thập phân.", ex);
        }
    }

    private static String formatPercent(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private record PeriodSlice(
            YearMonth month,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt,
            ZoneId zone,
            String status,
            short closingDay,
            boolean fromDb
    ) {}

    private record CapBreakdown(
            BigDecimal maxAllowedReview,
            BigDecimal maxBaseAndShift,
            BigDecimal maxBadge,
            BigDecimal maxLevel,
            BigDecimal headroomConfig,
            BigDecimal headroomOpen
    ) {}
}
