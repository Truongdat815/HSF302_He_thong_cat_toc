package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateBatchForm;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPayRate;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyService;
import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyBonuses;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommissionPolicyServiceImpl implements CommissionPolicyService {
    private final CommissionPolicyRepository policies;
    private final BarberPayRateRepository rates;
    private final ServiceStageRepository stages;
    private final BarberRepository barbers;
    private final ObjectMapper mapper;
    private final Optional<CommissionPolicyBonuses> bonuses;
    private final Clock clock;

    private LocalDate today() {
        return LocalDate.now(clock.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    private List<BranchTiers> branches() {
        return policies.policies().stream().map(row -> new BranchTiers(row.getId(), row.getName(),
                row.getTiers() == null ? List.of(new Tier(0, BigDecimal.ZERO), new Tier(10, BigDecimal.valueOf(5)),
                        new Tier(20, BigDecimal.TEN)) : Arrays.asList(mapper.readValue(row.getTiers(), Tier[].class)))).toList();
    }

    @Override
    public BigDecimal shiftBonus(Long branchId, long count) {
        return branches().stream().filter(b -> b.id().equals(branchId)).findFirst().orElseThrow()
                .tiers().stream().filter(t -> t.minimum() <= count).max(Comparator.comparingInt(Tier::minimum))
                .map(Tier::percent).orElse(BigDecimal.ZERO);
    }

    private Map<Long, Set<Long>> eligibility() {
        return policies.eligibleBarbers().stream().collect(Collectors.groupingBy(
                CommissionPolicyRepository.Eligibility::getStageId,
                Collectors.mapping(CommissionPolicyRepository.Eligibility::getBarberId, Collectors.toSet())));
    }

    private static BigDecimal maxBase(List<BarberPayRate> rows) {
        return rows.stream().map(BarberPayRate::getCommissionPercent).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    private static BigDecimal maxShift(List<BranchTiers> branches) {
        return branches.stream().flatMap(b -> b.tiers().stream()).map(Tier::percent)
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    private void validateLimits() {
        var base = maxBase(rates.findCurrentAndFuture(today()));
        var shift = maxShift(branches());
        if (bonuses.isPresent()) {
            var extra = bonuses.get().maximum();
            CommissionPolicyService.total(base, shift, extra.badge(), extra.level());
        } else if (base.add(shift).compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new CatalogValidationException("Tỷ lệ cơ bản " + base + "% và thưởng ca " + shift
                    + "% có tổng " + base.add(shift) + "%, vượt giới hạn 100%. Chưa lưu thay đổi.");
        }
    }

    private static String label(ServiceStage stage) {
        var service = stage.getService();
        return service.getBranch().getName() + " · " + service.getName()
                + (Boolean.TRUE.equals(service.getIsCombo()) ? " (combo)" : " · " + stage.getName());
    }

    @Override
    public Settings settings() {
        var eligible = eligibility();
        var services = new ArrayList<Choice>();
        var options = new ArrayList<Choice>();
        var grouped = stages.findPayrollOptions().stream().collect(Collectors.groupingBy(
                st -> st.getService().getId(), LinkedHashMap::new, Collectors.toList()));
        for (var group : grouped.values()) {
            var first = group.getFirst();
            var service = first.getService();
            var common = new TreeSet<>(eligible.getOrDefault(first.getId(), Set.of()));
            for (var stage : group) {
                var ids = eligible.getOrDefault(stage.getId(), Set.of());
                common.retainAll(ids);
                if (!Boolean.TRUE.equals(service.getIsCombo()) && !ids.isEmpty()) {
                    options.add(new Choice(stage.getId(), label(stage), ids));
                }
            }
            if (common.isEmpty()) continue;
            boolean combo = Boolean.TRUE.equals(service.getIsCombo());
            services.add(new Choice(service.getId(), service.getBranch().getName() + " · " + service.getName()
                    + (combo ? " (combo)" : ""), common));
            if (combo) options.add(new Choice(first.getId(), label(first), common));
        }
        var current = rates.findCurrentAndFuture(today());
        var branches = branches();
        var rows = new ArrayList<Rate>();
        record ComboKey(Long barber, Long service, LocalDate start, LocalDate end, BigDecimal percent) {}
        var seen = new HashSet<ComboKey>();
        for (var rate : current) {
            var stage = rate.getStage();
            var service = stage.getService();
            var barber = rate.getBarber();
            if (Boolean.TRUE.equals(service.getIsCombo()) && !seen.add(new ComboKey(barber.getId(), service.getId(),
                    rate.getEffectiveFrom(), rate.getEffectiveTo(), rate.getCommissionPercent()))) continue;
            rows.add(new Rate(rate.getId(), barber.getId(), stage.getId(), service.getId(),
                    Boolean.TRUE.equals(service.getIsCombo()), barber.getAccount().getFullName(),
                    label(stage), rate.getCommissionPercent(), rate.getEffectiveFrom(), rate.getEffectiveTo()));
        }
        return new Settings(services, options, branches, rows, today(), maxBase(current), maxShift(branches),
                bonuses.map(CommissionPolicyBonuses::maximum).orElse(null));
    }

    @Override
    @Transactional
    public void changeTier(Long branchId, Integer original, Integer minimum, BigDecimal percent, boolean remove) {
        policies.lockBranches();
        var branch = branches().stream().filter(b -> b.id().equals(branchId)).findFirst()
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy chi nhánh."));
        var tiers = new TreeMap<Integer, BigDecimal>();
        branch.tiers().forEach(t -> tiers.put(t.minimum(), t.percent()));
        if ((remove && original == null) || (original != null && tiers.remove(original) == null)) {
            throw new CatalogValidationException("Bậc thưởng đã thay đổi. Hãy tải lại trang.");
        }
        if (!remove) {
            if (minimum == null || minimum < 0 || tiers.containsKey(minimum)) {
                throw new CatalogValidationException("Số ca tối thiểu phải là số nguyên không âm và không trùng bậc khác.");
            }
            tiers.put(minimum, CommissionPolicyService.percent(percent));
        }
        var updated = tiers.entrySet().stream().map(e -> new Tier(e.getKey(), e.getValue())).toList();
        policies.updateTiers(branchId, mapper.writeValueAsString(updated));
        validateLimits();
    }

    @Override
    @Transactional
    public void saveBatch(BarberPayRateBatchForm form) {
        var ids = form.barberIds();
        var selected = form.stageIds();
        var values = form.percentages();
        policies.lockBranches();
        boolean wholeService = form.serviceId() != null;
        if (wholeService) {
            if ((selected != null && !selected.isEmpty()) || values == null || values.size() != 1) {
                throw new CatalogValidationException("Nhập một tỷ lệ chung cho dịch vụ.");
            }
            var group = stages.findByServiceIdOrderBySequenceOrderAsc(form.serviceId());
            selected = group.stream().map(ServiceStage::getId).toList();
            values = Collections.nCopies(selected.size(), values.getFirst());
        }
        if (form.effectiveFrom() == null || ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)
                || new HashSet<>(ids).size() != ids.size() || selected == null || selected.isEmpty()
                || selected.stream().anyMatch(Objects::isNull) || values == null || selected.size() != values.size()
                || (!wholeService && ids.size() > 1 && selected.size() > 1)) {
            throw new CatalogValidationException("Chọn thợ, dịch vụ, tỷ lệ và ngày hiệu lực hợp lệ.");
        }
        var locked = barbers.findAllByIdInOrderByIdAscForUpdate(ids);
        if (locked.size() != ids.size()) throw new CatalogValidationException("Không tìm thấy thợ đã chọn.");
        var eligible = eligibility();
        var targets = new LinkedHashMap<ServiceStage, BigDecimal>();
        var byId = stages.findAllById(selected).stream().collect(Collectors.toMap(ServiceStage::getId, stage -> stage));
        for (int i = 0; i < selected.size(); i++) {
            var percent = CommissionPolicyService.percent(values.get(i));
            var stage = byId.get(selected.get(i));
            if (stage == null) throw new CatalogValidationException("Không tìm thấy công đoạn.");
            var group = !wholeService && Boolean.TRUE.equals(stage.getService().getIsCombo())
                    ? stages.findByServiceIdOrderBySequenceOrderAsc(stage.getService().getId()) : List.of(stage);
            for (var target : group) {
                if (targets.putIfAbsent(target, percent) != null) {
                    throw new CatalogValidationException("Mỗi công đoạn hoặc combo chỉ được nhập một lần.");
                }
                if (!eligible.getOrDefault(target.getId(), Set.of()).containsAll(ids)) {
                    throw new CatalogValidationException("Có thợ không đủ điều kiện thực hiện " + label(target) + ".");
                }
            }
        }
        var now = OffsetDateTime.now(clock);
        record Key(Long barberId, Long stageId) {}
        var stageIds = targets.keySet().stream().map(ServiceStage::getId).toList();
        var existing = rates.findBatch(ids, stageIds, form.effectiveFrom()).stream()
                .collect(Collectors.toMap(r -> new Key(r.getBarber().getId(), r.getStage().getId()), r -> r));
        var changes = new ArrayList<BarberPayRate>();
        for (var barber : locked) {
            for (var entry : targets.entrySet()) {
                var stage = entry.getKey();
                var rate = existing.get(new Key(barber.getId(), stage.getId()));
                if (rate == null) rate = new BarberPayRate();
                rate.setBarber(barber);
                rate.setStage(stage);
                rate.setEffectiveFrom(form.effectiveFrom());
                rate.setEffectiveTo(null);
                rate.setUpdatedAt(now);
                rate.setCommissionPercent(entry.getValue());
                changes.add(rate);
            }
        }
        rates.saveAllAndFlush(changes);
        validateLimits();
    }

    @Override
    @Transactional
    public void disable(Long id, LocalDate end) {
        policies.lockBranches();
        var rate = rates.findById(id).orElseThrow(() -> new CatalogValidationException("Không tìm thấy tỷ lệ."));
        if (end == null || end.isBefore(today()) || end.isBefore(rate.getEffectiveFrom())) {
            throw new CatalogValidationException("Ngày ngừng không được trước hôm nay hoặc ngày hiệu lực.");
        }
        barbers.findByIdForUpdate(rate.getBarber().getId()).orElseThrow();
        var service = rate.getStage().getService();
        var group = Boolean.TRUE.equals(service.getIsCombo())
                ? stages.findByServiceIdOrderBySequenceOrderAsc(service.getId()) : List.of(rate.getStage());
        for (var stage : group) {
            rates.findByBarberIdAndStageIdAndEffectiveFrom(rate.getBarber().getId(), stage.getId(), rate.getEffectiveFrom())
                    .ifPresent(item -> {
                        item.setEffectiveTo(end);
                        item.setUpdatedAt(OffsetDateTime.now(clock));
                    });
        }
        rates.flush();
        validateLimits();
    }
}
