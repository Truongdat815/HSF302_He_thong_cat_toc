package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.BarberLevelDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceLevelPriceDto;
import com.BarbershopAppointmentBooking.mvc.dto.SpecialtyDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberLevelForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceLevelPriceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.SpecialtyForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.PriceRow;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.Settings;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import com.BarbershopAppointmentBooking.mvc.entity.Specialty;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.CatalogSettingsService;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import com.BarbershopAppointmentBooking.mvc.utils.CatalogFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Validated
@Transactional(readOnly = true)
public class CatalogSettingsServiceImpl implements CatalogSettingsService {
    private static final String ACTIVE = "ACTIVE";
    private static final String INACTIVE = "INACTIVE";

    private final BarberLevelRepository levels;
    private final BarberRepository barbers;
    private final SpecialtyRepository specialties;
    private final ServiceRepository services;
    private final ServiceLevelPriceRepository prices;
    private final PricingService pricing;
    private final Clock clock;
    private final JdbcClient jdbc;
    private final ObjectMapper mapper;

    @Override
    public Settings settings() {
        return new Settings(levels.findAllByOrderByRankOrderAscIdAsc().stream().map(BarberLevelDto::convertToDto).toList(),
                specialties.findAllByOrderByNameAscIdAsc().stream().map(SpecialtyDto::convertToDto).toList(),
                prices.findAllByOrderByIdAsc().stream().map(price -> new PriceRow(ServiceLevelPriceDto.convertToDto(price),
                        price.getService().getName(), price.getService().getBranch().getName(),
                        price.getBarberLevel().getName())).toList());
    }

    @Override
    public List<Option> serviceOptions() {
        return services.findByStatusAndBranchStatusAndServiceCategoryStatusOrderByIdAsc(ACTIVE, ACTIVE, ACTIVE)
                .stream().map(service -> new Option(service.getId(), service.getName() + " · " + service.getBranch().getName())).toList();
    }

    @Override
    public BarberLevelForm getLevelForm(Long id) {
        BarberLevelForm form = new BarberLevelForm();
        if (id != null) {
            var level = levels.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy cấp bậc."));
            form.setName(level.getName());
            form.setDescription(level.getDescription());
            form.setRankOrder(level.getRankOrder());
            form.setCommissionBonusPercent(level.getCommissionBonusPercent());
        }
        return form;
    }

    @Override
    public SpecialtyForm getSpecialtyForm(Long id) {
        SpecialtyForm form = new SpecialtyForm();
        if (id != null) {
            var specialty = specialties.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chuyên môn."));
            form.setName(specialty.getName());
            form.setDescription(specialty.getDescription());
        }
        return form;
    }

    @Override
    public ServiceLevelPriceForm getPriceForm(Long id) {
        var price = findPrice(id);
        ServiceLevelPriceForm form = new ServiceLevelPriceForm();
        form.setServiceId(price.getService().getId());
        form.setBarberLevelId(price.getBarberLevel().getId());
        form.setPrice(CatalogFormatter.formAmount(price.getPrice()));
        return form;
    }

    @Override
    @Transactional
    public void saveLevel(Long id, BarberLevelForm form) {
        lockBranchesForCommissionCheck();
        BarberLevel level = id == null ? new BarberLevel() : requireLevel(id);
        boolean duplicate = id == null
                ? levels.existsByName(form.getName()) || levels.existsByRankOrder(form.getRankOrder())
                : levels.existsByNameAndIdNot(form.getName(), id) || levels.existsByRankOrderAndIdNot(form.getRankOrder(), id);
        if (duplicate) {
            throw new CatalogValidationException("Tên hoặc thứ hạng cấp bậc đã được sử dụng.");
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (id == null) {
            level.setCreatedAt(now);
            level.setStatus(ACTIVE);
        }
        level.setName(form.getName());
        level.setDescription(form.getDescription());
        level.setRankOrder(form.getRankOrder());
        level.setCommissionBonusPercent(form.getCommissionBonusPercent());
        level.setUpdatedAt(now);
        levels.saveAndFlush(level);
        var highestLevelBonus = jdbc.sql("select coalesce(max(commission_bonus_percent), 0) from barbershop.barber_level")
                .query(BigDecimal.class).single();
        enforceLevelCommissionCap(highestLevelBonus);
    }

    @Override
    @Transactional
    public void setLevelActive(Long id, boolean active) {
        if (active) {
            lockBranchesForCommissionCheck();
        }
        var level = requireLevel(id);
        if (active) {
            enforceLevelCommissionCap(level.getCommissionBonusPercent());
        }
        if (!active && barbers.existsByBarberLevelIdAndStatus(id, ACTIVE)) {
            throw new CatalogValidationException("Cấp bậc đang được gán cho thợ đang hoạt động.");
        }
        level.setStatus(active ? ACTIVE : INACTIVE);
        level.setUpdatedAt(OffsetDateTime.now(clock));
        if (!active) {
            for (var price : prices.findByBarberLevelIdAndStatus(id, ACTIVE)) {
                price.setStatus(INACTIVE);
                price.setUpdatedAt(OffsetDateTime.now(clock));
            }
        }
    }

    @Override
    @Transactional
    public void saveSpecialty(Long id, SpecialtyForm form) {
        Specialty specialty = id == null ? new Specialty() : requireSpecialty(id);
        if (id == null ? specialties.existsByName(form.getName()) : specialties.existsByNameAndIdNot(form.getName(), id)) {
            throw new CatalogValidationException("Tên chuyên môn đã được sử dụng.");
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (id == null) {
            specialty.setCreatedAt(now);
            specialty.setStatus(ACTIVE);
        }
        specialty.setName(form.getName());
        specialty.setDescription(form.getDescription());
        specialty.setUpdatedAt(now);
        specialties.saveAndFlush(specialty);
    }

    @Override
    @Transactional
    public void setSpecialtyActive(Long id, boolean active) {
        var specialty = requireSpecialty(id);
        specialty.setStatus(active ? ACTIVE : INACTIVE);
        specialty.setUpdatedAt(OffsetDateTime.now(clock));
    }

    @Override
    @Transactional
    public void savePrice(ServiceLevelPriceForm form) {
        var service = pricing.lockServiceForRepricing(form.getServiceId(), null);
        if (!ACTIVE.equals(service.getStatus())) {
            throw new CatalogValidationException("Vui lòng chọn dịch vụ đang hoạt động.");
        }
        var level = requireLevel(form.getBarberLevelId());
        if (!ACTIVE.equals(level.getStatus())) {
            throw new CatalogValidationException("Vui lòng chọn cấp bậc đang hoạt động.");
        }
        var price = prices.findByServiceIdAndBarberLevelId(service.getId(), level.getId())
                .orElseGet(ServiceLevelPrice::new);
        var priceChanged = !ACTIVE.equals(price.getStatus()) || price.getPrice().compareTo(form.getPrice()) != 0;
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (price.getId() == null) {
            price.setCreatedAt(now);
            price.setService(service);
            price.setBarberLevel(level);
        }
        price.setPrice(form.getPrice());
        price.setStatus(ACTIVE);
        price.setUpdatedAt(now);
        prices.saveAndFlush(price);
        if (priceChanged) pricing.repriceUnpaidInvoices(service, level.getId());
    }

    @Override
    @Transactional
    public void deactivatePrice(Long id) {
        Long serviceId = prices.findServiceIdById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy mức giá."));
        var service = pricing.lockServiceForRepricing(serviceId, null);
        var price = prices.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy mức giá."));
        if (!ACTIVE.equals(price.getStatus())) return;
        Long levelId = price.getBarberLevel().getId();
        requireLevel(levelId);
        price.setStatus(INACTIVE);
        price.setUpdatedAt(OffsetDateTime.now(clock));
        prices.flush();
        pricing.repriceUnpaidInvoices(service, levelId);
    }

    @Override
    @Transactional
    public void activatePrice(Long id) {
        Long serviceId = prices.findServiceIdById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy mức giá."));
        var service = pricing.lockServiceForRepricing(serviceId, null);
        if (!ACTIVE.equals(service.getStatus())) {
            throw new CatalogValidationException("Dịch vụ đã ngừng hoạt động, không thể kích hoạt lại mức giá.");
        }
        var price = findPrice(id);
        if (ACTIVE.equals(price.getStatus())) return;
        var level = requireLevel(price.getBarberLevel().getId());
        if (!ACTIVE.equals(level.getStatus())) {
            throw new CatalogValidationException("Cấp bậc đã ngừng hoạt động, không thể kích hoạt lại mức giá.");
        }
        price.setStatus(ACTIVE);
        price.setUpdatedAt(OffsetDateTime.now(clock));
        prices.flush();
        pricing.repriceUnpaidInvoices(service, level.getId());
    }

    @Override
    @Transactional
    public void updatePrice(Long id, ServiceLevelPriceForm form) {
        Long serviceId = prices.findServiceIdById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy mức giá."));
        var service = pricing.lockServiceForRepricing(serviceId, null);
        var price = findPrice(id);
        Long levelId = price.getBarberLevel().getId();
        requireLevel(levelId);
        if (!serviceId.equals(form.getServiceId()) || !levelId.equals(form.getBarberLevelId())) {
            throw new CatalogValidationException("Mức giá này đã gắn với một dịch vụ và cấp bậc.");
        }
        if (price.getPrice().compareTo(form.getPrice()) != 0) {
            price.setPrice(form.getPrice());
            price.setUpdatedAt(OffsetDateTime.now(clock));
            prices.flush();
            if (ACTIVE.equals(price.getStatus())) pricing.repriceUnpaidInvoices(service, levelId);
        }
    }

    @Override
    public BigDecimal levelBonusLimit() {
        var today = LocalDate.now(clock.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
        BigDecimal base = BigDecimal.ZERO;
        if (hasColumn("barber_pay_rate", "commission_percent")) {
            String rateFilter = hasColumn("barber_pay_rate", "effective_to")
                    ? " where effective_to is null or effective_to >= :today" : "";
            var query = jdbc.sql("select coalesce(max(commission_percent), 0) from barbershop.barber_pay_rate" + rateFilter);
            base = (rateFilter.isEmpty() ? query : query.param("today", today)).query(BigDecimal.class).single();
        }
        BigDecimal badge = BigDecimal.ZERO;
        if (hasColumn("badge_rule", "commission_bonus_percent")) {
            badge = jdbc.sql("select coalesce(max(commission_bonus_percent), 0) from barbershop.badge_rule")
                    .query(BigDecimal.class).single();
        }
        return BigDecimal.valueOf(100)
                .subtract(base)
                .subtract(maxShiftBonus())
                .subtract(badge)
                .subtract(maxReviewBonus());
    }

    private void lockBranchesForCommissionCheck() {
        // Payroll uses the same ascending branch locks when updating rates or shift/review tiers.
        jdbc.sql("select branch_id from barbershop.branch order by branch_id for update").query(Long.class).list();
    }

    private void enforceLevelCommissionCap(BigDecimal bonus) {
        if (bonus == null) {
            return;
        }
        var remaining = levelBonusLimit();
        if (bonus.compareTo(remaining) > 0) {
            throw new CatalogValidationException("Tổng hoa hồng tối đa vượt 100%. Thưởng cấp bậc tối đa còn "
                    + remaining.max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + "%.");
        }
    }

    private BigDecimal maxShiftBonus() {
        var defaultMax = BigDecimal.TEN;
        if (!hasColumn("branch", "payroll_shift_tiers")) {
            return jdbc.sql("select count(*) from barbershop.branch").query(Long.class).single() == 0
                    ? BigDecimal.ZERO : defaultMax;
        }
        return jdbc.sql("select coalesce(cast(payroll_shift_tiers as varchar), '') from barbershop.branch")
                .query(String.class).list().stream()
                .map(tiers -> extractMaxTierPercent(tiers, defaultMax))
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    private BigDecimal maxReviewBonus() {
        if (!hasColumn("branch", "payroll_review_tiers")) {
            return BigDecimal.ZERO;
        }
        return jdbc.sql("select coalesce(cast(payroll_review_tiers as varchar), '') from barbershop.branch")
                .query(String.class).list().stream()
                .map(tiers -> extractMaxTierPercent(tiers, BigDecimal.ZERO))
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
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

    private boolean hasColumn(String table, String column) {
        return jdbc.sql("""
                select count(*) from information_schema.columns
                where lower(table_schema) = 'barbershop' and lower(table_name) = :table and lower(column_name) = :column
                """).param("table", table).param("column", column).query(Long.class).single() > 0;
    }

    private ServiceLevelPrice findPrice(Long id) {
        return prices.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy mức giá."));
    }

    private BarberLevel requireLevel(Long id) {
        return levels.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy cấp bậc."));
    }

    private Specialty requireSpecialty(Long id) {
        return specialties.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chuyên môn."));
    }
}
