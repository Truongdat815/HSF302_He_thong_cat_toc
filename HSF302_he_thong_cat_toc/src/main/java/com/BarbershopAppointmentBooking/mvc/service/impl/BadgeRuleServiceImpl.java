package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.BadgeRuleDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BadgeRuleForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.BadgeViews;
import com.BarbershopAppointmentBooking.mvc.dto.response.BarberStatsDto;
import com.BarbershopAppointmentBooking.mvc.entity.BadgeRule;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.BadgeRuleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.service.BadgeRuleService;
import com.BarbershopAppointmentBooking.mvc.service.ReviewQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BadgeRuleServiceImpl implements BadgeRuleService {
    private static final String ACTIVE = "ACTIVE";
    private static final String INACTIVE = "INACTIVE";
    private static final BigDecimal MIN_AVG = new BigDecimal("1.00");
    private static final BigDecimal MAX_AVG = new BigDecimal("5.00");
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");

    private final BadgeRuleRepository badgeRuleRepository;
    private final BarberRepository barberRepository;
    private final ReviewQueryService reviewQueryService;
    private final JdbcClient jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;

    @Override
    public BadgeViews.AdminPageData getAdminPage() {
        List<BadgeRuleDto> rules = badgeRuleRepository.findAllByOrderByRankOrderAscIdAsc().stream()
                .map(BadgeRuleDto::convertToDto)
                .toList();
        List<BadgeViews.BarberQualificationPreview> previews = getLiveQualificationPreview();
        long activeRuleCount = rules.stream().filter(rule -> ACTIVE.equals(rule.getStatus())).count();
        long qualifiedBarberCount = previews.stream().filter(p -> p.qualifiedBadgeName() != null).count();
        BigDecimal maxAllowedBonus = remainingBonusLimit().max(BigDecimal.ZERO);
        return new BadgeViews.AdminPageData(rules, previews, activeRuleCount, qualifiedBarberCount, maxAllowedBonus);
    }

    @Override
    public BadgeRuleDto getRule(Long id) {
        if (id == null) {
            throw new Tv5ValidationException("Không tìm thấy quy tắc danh hiệu.");
        }
        return badgeRuleRepository.findById(id)
                .map(BadgeRuleDto::convertToDto)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy quy tắc danh hiệu."));
    }

    @Override
    @Transactional
    public BadgeRuleDto createRule(BadgeRuleForm form) {
        lockBranchesForCommissionCheck();
        ValidatedInput input = validateForm(null, form);
        enforceCommissionCap(input.commissionBonusPercent());
        OffsetDateTime now = OffsetDateTime.now(clock);
        BadgeRule rule = new BadgeRule();
        rule.setName(input.name());
        rule.setIconUrl(input.iconUrl());
        rule.setMinimumReviewCount(input.minimumReviewCount());
        rule.setMinimumAverageRating(input.minimumAverageRating());
        rule.setRankOrder(input.rankOrder());
        rule.setCommissionBonusPercent(input.commissionBonusPercent());
        rule.setStatus(input.status() != null ? input.status() : INACTIVE);
        rule.setCreatedAt(now);
        rule.setUpdatedAt(now);
        return saveAndConvert(rule);
    }

    @Override
    @Transactional
    public BadgeRuleDto updateRule(Long id, BadgeRuleForm form) {
        if (id == null) {
            throw new Tv5ValidationException("Không tìm thấy quy tắc danh hiệu.");
        }
        lockBranchesForCommissionCheck();
        BadgeRule rule = badgeRuleRepository.findById(id)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy quy tắc danh hiệu."));
        ValidatedInput input = validateForm(id, form);
        enforceCommissionCap(input.commissionBonusPercent());
        rule.setName(input.name());
        rule.setIconUrl(input.iconUrl());
        rule.setMinimumReviewCount(input.minimumReviewCount());
        rule.setMinimumAverageRating(input.minimumAverageRating());
        rule.setRankOrder(input.rankOrder());
        rule.setCommissionBonusPercent(input.commissionBonusPercent());
        if (input.status() != null) {
            rule.setStatus(input.status());
        }
        rule.setUpdatedAt(OffsetDateTime.now(clock));
        return saveAndConvert(rule);
    }

    @Override
    @Transactional
    public BadgeRuleDto setActive(Long id, boolean active) {
        if (id == null) {
            throw new Tv5ValidationException("Không tìm thấy quy tắc danh hiệu.");
        }
        lockBranchesForCommissionCheck();
        BadgeRule rule = badgeRuleRepository.findById(id)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy quy tắc danh hiệu."));
        if (active && rule.getCommissionBonusPercent() != null) {
            enforceCommissionCap(rule.getCommissionBonusPercent());
        }
        rule.setStatus(active ? ACTIVE : INACTIVE);
        rule.setUpdatedAt(OffsetDateTime.now(clock));
        return BadgeRuleDto.convertToDto(badgeRuleRepository.saveAndFlush(rule));
    }

    @Override
    public List<BadgeViews.BarberQualificationPreview> getLiveQualificationPreview() {
        List<Barber> activeBarbers = barberRepository.findAllByOrderByIdAsc().stream()
                .filter(barber -> ACTIVE.equals(barber.getStatus()))
                .toList();
        if (activeBarbers.isEmpty()) {
            return List.of();
        }
        List<Long> ids = activeBarbers.stream().map(Barber::getId).toList();
        Map<Long, BarberStatsDto> statsByBarber = reviewQueryService.getStatsForBarbers(ids);
        return activeBarbers.stream().map(barber -> {
            BarberStatsDto stats = statsByBarber.getOrDefault(barber.getId(), new BarberStatsDto(null, 0L, null));
            return new BadgeViews.BarberQualificationPreview(
                    barber.getId(),
                    barber.getAccount().getFullName(),
                    barber.getBranch().getName(),
                    barber.getBarberLevel() != null ? barber.getBarberLevel().getName() : null,
                    stats.reviewCount(),
                    stats.avgRating(),
                    stats.badgeName()
            );
        }).toList();
    }

    private BadgeRuleDto saveAndConvert(BadgeRule rule) {
        try {
            return BadgeRuleDto.convertToDto(badgeRuleRepository.saveAndFlush(rule));
        } catch (DataIntegrityViolationException ex) {
            throw new Tv5ValidationException("Tên hoặc thứ hạng danh hiệu đã tồn tại.", ex);
        }
    }

    private ValidatedInput validateForm(Long editingId, BadgeRuleForm form) {
        if (form == null) {
            throw new Tv5ValidationException("Dữ liệu quy tắc danh hiệu không hợp lệ.");
        }
        String name = form.getName() == null ? "" : form.getName().strip();
        if (name.isEmpty() || name.length() > 100) {
            throw new Tv5ValidationException("Tên danh hiệu phải từ 1 đến 100 ký tự.");
        }
        if (form.getRankOrder() == null || form.getRankOrder() < 1) {
            throw new Tv5ValidationException("Thứ hạng ưu tiên phải từ 1 trở lên.");
        }
        if (form.getMinimumReviewCount() == null || form.getMinimumReviewCount() < 1) {
            throw new Tv5ValidationException("Số đánh giá tối thiểu phải từ 1 trở lên.");
        }
        BigDecimal avgRating = form.getMinimumAverageRating();
        if (avgRating == null || avgRating.compareTo(MIN_AVG) < 0 || avgRating.compareTo(MAX_AVG) > 0) {
            throw new Tv5ValidationException("Điểm trung bình tối thiểu phải trong khoảng 1.00 đến 5.00.");
        }
        BigDecimal normalizedRating;
        try {
            normalizedRating = avgRating.stripTrailingZeros().scale() > 2
                    ? null
                    : avgRating.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            normalizedRating = null;
        }
        if (normalizedRating == null) {
            throw new Tv5ValidationException("Điểm trung bình tối thiểu chỉ hỗ trợ tối đa 2 chữ số thập phân.");
        }

        boolean duplicateName = editingId == null
                ? badgeRuleRepository.existsByNameIgnoreCase(name)
                : badgeRuleRepository.existsByNameIgnoreCaseAndIdNot(name, editingId);
        if (duplicateName) {
            throw new Tv5ValidationException("Tên danh hiệu đã tồn tại.");
        }

        boolean duplicateRank = editingId == null
                ? badgeRuleRepository.existsByRankOrder(form.getRankOrder())
                : badgeRuleRepository.existsByRankOrderAndIdNot(form.getRankOrder(), editingId);
        if (duplicateRank) {
            throw new Tv5ValidationException("Thứ hạng ưu tiên đã được sử dụng bởi danh hiệu khác.");
        }

        String status = null;
        if (form.getStatus() != null && !form.getStatus().isBlank()) {
            status = form.getStatus().strip().toUpperCase(Locale.ROOT);
            if (!ACTIVE.equals(status) && !INACTIVE.equals(status)) {
                throw new Tv5ValidationException("Trạng thái danh hiệu chỉ nhận ACTIVE hoặc INACTIVE.");
            }
        }

        String iconUrl = sanitizeIconUrl(form.getIconUrl());
        BigDecimal bonusPercent = normalizePercent(form.getCommissionBonusPercent());
        return new ValidatedInput(name, iconUrl, form.getMinimumReviewCount(), normalizedRating,
                form.getRankOrder(), bonusPercent, status);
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

    private void lockBranchesForCommissionCheck() {
        jdbc.sql("select branch_id from barbershop.branch order by branch_id for update")
                .query(Long.class)
                .list();
    }

    private void enforceCommissionCap(BigDecimal candidateBonus) {
        BigDecimal remaining = remainingBonusLimit();
        if (candidateBonus.compareTo(remaining) > 0) {
            throw new Tv5ValidationException("Tổng hoa hồng tối đa vượt 100%. Mức thưởng danh hiệu tối đa còn "
                    + remaining.max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + "%.");
        }
    }

    private BigDecimal remainingBonusLimit() {
        BigDecimal otherTotal = maxBaseRate().add(maxShiftBonus()).add(maxLevelBonus()).add(maxReviewBonus());
        return BigDecimal.valueOf(100).subtract(otherTotal);
    }

    private BigDecimal maxBaseRate() {
        if (!hasColumn("barber_pay_rate", "commission_percent")) {
            return BigDecimal.ZERO;
        }
        LocalDate today = LocalDate.now(clock.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
        String filter = hasColumn("barber_pay_rate", "effective_to")
                ? " where effective_to is null or effective_to >= :today"
                : "";
        var query = jdbc.sql("select coalesce(max(commission_percent), 0) from barbershop.barber_pay_rate" + filter);
        return (filter.isEmpty() ? query : query.param("today", today))
                .query(BigDecimal.class)
                .single();
    }

    private BigDecimal maxShiftBonus() {
        BigDecimal defaultMax = BigDecimal.TEN;
        if (!hasColumn("branch", "payroll_shift_tiers")) {
            return jdbc.sql("select count(*) from barbershop.branch").query(Long.class).single() == 0
                    ? BigDecimal.ZERO
                    : defaultMax;
        }
        return jdbc.sql("select coalesce(cast(payroll_shift_tiers as varchar), '') from barbershop.branch")
                .query(String.class).list().stream()
                .map(tiers -> extractMaxTierPercent(tiers, defaultMax))
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
    }

    private BigDecimal extractMaxTierPercent(String rawTiers, BigDecimal defaultMax) {
        if (rawTiers == null || rawTiers.isBlank()) {
            return defaultMax;
        }
        JsonNode root = mapper.readTree(rawTiers);
        if (root.isString()) {
            String nested = root.asString();
            if (nested == null || nested.isBlank()) {
                return defaultMax;
            }
            root = mapper.readTree(nested);
        }
        BigDecimal max = BigDecimal.ZERO;
        for (JsonNode node : root) {
            JsonNode pct = node.get("percent");
            if (pct != null && pct.isNumber()) {
                max = max.max(pct.decimalValue());
            }
        }
        return max;
    }

    private BigDecimal maxReviewBonus() {
        if (!hasColumn("branch", "payroll_review_tiers")) {
            return BigDecimal.ZERO;
        }
        return jdbc.sql("select coalesce(cast(payroll_review_tiers as varchar), '') from barbershop.branch")
                .query(String.class).list().stream()
                .map(tiers -> extractMaxTierPercent(tiers, BigDecimal.ZERO))
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
    }

    private BigDecimal maxLevelBonus() {
        if (!hasColumn("barber_level", "commission_bonus_percent")) {
            return BigDecimal.ZERO;
        }
        return jdbc.sql("select coalesce(max(commission_bonus_percent), 0) from barbershop.barber_level")
                .query(BigDecimal.class)
                .single();
    }

    private boolean hasColumn(String table, String column) {
        return jdbc.sql("""
                select count(*) from information_schema.columns
                where lower(table_schema) = 'barbershop' and lower(table_name) = :table and lower(column_name) = :column
                """)
                .param("table", table)
                .param("column", column)
                .query(Long.class)
                .single() > 0;
    }

    private static String sanitizeIconUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.strip();
        if (trimmed.length() > 2048 || trimmed.chars().anyMatch(Character::isWhitespace) || trimmed.contains("\\") || trimmed.contains("..")) {
            throw new Tv5ValidationException("Đường dẫn biểu tượng không hợp lệ. Chỉ chấp nhận https:// hoặc /img/...");
        }
        if (trimmed.startsWith("/img/")) {
            return trimmed;
        }
        try {
            URI uri = URI.create(trimmed);
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && !uri.getHost().isBlank()) {
                return trimmed;
            }
        } catch (IllegalArgumentException ignored) {
        }
        throw new Tv5ValidationException("Đường dẫn biểu tượng không hợp lệ. Chỉ chấp nhận https:// hoặc /img/...");
    }

    private record ValidatedInput(
            String name,
            String iconUrl,
            Integer minimumReviewCount,
            BigDecimal minimumAverageRating,
            Integer rankOrder,
            BigDecimal commissionBonusPercent,
            String status
    ) {
    }
}
