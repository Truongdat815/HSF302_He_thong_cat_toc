package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateBatchForm;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPayRate;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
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
    private final BranchRepository branches;
    private final ObjectMapper mapper;
    private final Optional<CommissionPolicyBonuses> bonuses;
    private final PayrollReviews reviews;
    private final Clock clock;

    private LocalDate today() {
        return LocalDate.now(clock.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    private Branch lockBranch(Long branchId) {
        return branches.findByIdForUpdate(branchId)
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy chi nhánh."));
    }

    private BranchTiers branch(Long branchId) {
        var row = branches.findById(branchId)
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy chi nhánh."));
        return new BranchTiers(row.getId(), row.getName(),
                row.getPayrollShiftTiers() == null ? List.of(new Tier(0, BigDecimal.ZERO), new Tier(10, BigDecimal.valueOf(5)),
                        new Tier(20, BigDecimal.TEN)) : Arrays.asList(mapper.readValue(row.getPayrollShiftTiers(), Tier[].class)));
    }

    @Override
    public BigDecimal shiftBonus(Long branchId, long count) {
        return branch(branchId)
                .tiers().stream().filter(t -> t.minimum() <= count).max(Comparator.comparingInt(Tier::minimum))
                .map(Tier::percent).orElse(BigDecimal.ZERO);
    }

    private Map<Long, Set<Long>> eligibility(Long branchId) {
        return policies.eligibleBarbers(branchId).stream().collect(Collectors.groupingBy(
                CommissionPolicyRepository.Eligibility::getStageId,
                Collectors.mapping(CommissionPolicyRepository.Eligibility::getBarberId, Collectors.toSet())));
    }

    private static BigDecimal maxBase(List<BarberPayRate> rows) {
        return rows.stream().map(BarberPayRate::getCommissionPercent).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    private static BigDecimal maxShift(BranchTiers branch) {
        return branch.tiers().stream().map(Tier::percent)
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    private void validateLimits(Long branchId) {
        var base = maxBase(rates.findCurrentAndFuture(today(), branchId));
        var shift = maxShift(branch(branchId));
        if (bonuses.isPresent()) {
            var extra = bonuses.get().maximum();
            CommissionPolicyService.total(base, shift, extra.badge(), extra.level(), reviews.maximum(branchId));
        } else if (base.add(shift).add(reviews.maximum(branchId)).compareTo(BigDecimal.valueOf(100)) > 0) {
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
    public Settings settings(Long branchId) {
        var today = today();
        var eligible = eligibility(branchId);
        var current = rates.findCurrentAndFuture(today, branchId);
        var activePercentByService = new HashMap<Long, BigDecimal>();
        for (var rate : current) {
            if (!rate.getEffectiveFrom().isAfter(today)) {
                activePercentByService.putIfAbsent(rate.getStage().getService().getId(), rate.getCommissionPercent());
            }
        }
        var services = new ArrayList<Choice>();
        var grouped = stages.findPayrollOptions(branchId).stream().collect(Collectors.groupingBy(
                st -> st.getService().getId(), LinkedHashMap::new, Collectors.toList()));
        for (var group : grouped.values()) {
            var first = group.getFirst();
            var service = first.getService();
            var common = new TreeSet<>(eligible.getOrDefault(first.getId(), Set.of()));
            for (var stage : group) {
                common.retainAll(eligible.getOrDefault(stage.getId(), Set.of()));
            }
            if (common.isEmpty()) continue;
            boolean combo = Boolean.TRUE.equals(service.getIsCombo());
            services.add(new Choice(service.getId(),
                    service.getName() + (combo ? " (combo)" : ""),
                    common.size(), activePercentByService.get(service.getId())));
        }
        var branch = branch(branchId);
        record ServiceRateKey(Long serviceId, LocalDate from, LocalDate to, BigDecimal percent) {}
        record ServiceRateGroup(BarberPayRate representative, Set<Long> barberIds) {}
        var groupedRates = new LinkedHashMap<ServiceRateKey, ServiceRateGroup>();
        for (var rate : current) {
            var service = rate.getStage().getService();
            var key = new ServiceRateKey(service.getId(), rate.getEffectiveFrom(), rate.getEffectiveTo(),
                    rate.getCommissionPercent().stripTrailingZeros());
            groupedRates.computeIfAbsent(key, ignored -> new ServiceRateGroup(rate, new HashSet<>()))
                    .barberIds().add(rate.getBarber().getId());
        }
        var rows = groupedRates.values().stream()
                .map(entry -> {
                    var rate = entry.representative();
                    var service = rate.getStage().getService();
                    return new ServiceRate(rate.getId(), service.getId(), service.getBranch().getName(),
                            service.getName(), Boolean.TRUE.equals(service.getIsCombo()), entry.barberIds().size(),
                            rate.getCommissionPercent(), rate.getEffectiveFrom(), rate.getEffectiveTo(),
                            rate.getEffectiveFrom().isAfter(today));
                })
                .sorted(Comparator.comparing(ServiceRate::branchName)
                        .thenComparing(ServiceRate::serviceName)
                        .thenComparing(ServiceRate::from, Comparator.reverseOrder()))
                .toList();
        return new Settings(services, branch, rows, today, maxBase(current), maxShift(branch),
                bonuses.map(CommissionPolicyBonuses::maximum).orElse(null), reviews.maximum(branchId));
    }

    @Override
    @Transactional
    public void changeTier(Long branchId, Integer original, Integer minimum, BigDecimal percent, boolean remove) {
        var entity = lockBranch(branchId);
        var branch = branch(branchId);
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
        entity.setPayrollShiftTiers(mapper.writeValueAsString(updated));
        validateLimits(branchId);
    }

    @Override
    @Transactional
    public void saveBatch(Long branchId, BarberPayRateBatchForm form) {
        var ids = form.barberIds();
        var selected = form.stageIds();
        var values = form.percentages();
        lockBranch(branchId);
        var eligible = eligibility(branchId);
        boolean wholeService = form.serviceId() != null;
        if (wholeService) {
            if ((selected != null && !selected.isEmpty()) || values == null || values.size() != 1) {
                throw new CatalogValidationException("Nhập một tỷ lệ chung cho dịch vụ.");
            }
            var group = stages.findByServiceIdOrderBySequenceOrderAsc(form.serviceId());
            if (group.isEmpty()) {
                throw new CatalogValidationException("Dịch vụ chưa có công đoạn.");
            }
            if (!branchId.equals(group.getFirst().getService().getBranch().getId())) {
                throw new CatalogValidationException("Dịch vụ không thuộc chi nhánh đang chọn.");
            }
            selected = group.stream().map(ServiceStage::getId).toList();
            values = Collections.nCopies(selected.size(), values.getFirst());
            if (ids == null || ids.isEmpty()) {
                var common = new TreeSet<>(eligible.getOrDefault(group.getFirst().getId(), Set.of()));
                for (var stage : group) {
                    common.retainAll(eligible.getOrDefault(stage.getId(), Set.of()));
                }
                if (common.isEmpty()) {
                    throw new CatalogValidationException("Dịch vụ này chưa có thợ đủ điều kiện thực hiện.");
                }
                ids = new ArrayList<>(common);
            }
        }
        if (form.effectiveFrom() == null || ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)
                || new HashSet<>(ids).size() != ids.size() || selected == null || selected.isEmpty()
                || selected.stream().anyMatch(Objects::isNull) || values == null || selected.size() != values.size()
                || (!wholeService && ids.size() > 1 && selected.size() > 1)) {
            throw new CatalogValidationException("Chọn thợ, dịch vụ, tỷ lệ và ngày hiệu lực hợp lệ.");
        }
        var locked = barbers.findAllByIdInOrderByIdAscForUpdate(ids);
        if (locked.size() != ids.size()) throw new CatalogValidationException("Không tìm thấy thợ đã chọn.");
        if (locked.stream().anyMatch(b -> !branchId.equals(b.getBranch().getId()))) {
            throw new CatalogValidationException("Thợ không thuộc chi nhánh đang chọn.");
        }
        var targets = new LinkedHashMap<ServiceStage, BigDecimal>();
        var byId = stages.findAllById(selected).stream().collect(Collectors.toMap(ServiceStage::getId, stage -> stage));
        for (int i = 0; i < selected.size(); i++) {
            var percent = CommissionPolicyService.percent(values.get(i));
            var stage = byId.get(selected.get(i));
            if (stage == null) throw new CatalogValidationException("Không tìm thấy công đoạn.");
            if (!branchId.equals(stage.getService().getBranch().getId())) {
                throw new CatalogValidationException("Công đoạn không thuộc chi nhánh đang chọn.");
            }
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
        validateLimits(branchId);
    }

    @Override
    @Transactional
    public void disable(Long branchId, Long id, LocalDate end) {
        lockBranch(branchId);
        var rate = rates.findById(id).orElseThrow(() -> new CatalogValidationException("Không tìm thấy tỷ lệ."));
        if (!branchId.equals(rate.getStage().getService().getBranch().getId())
                || !branchId.equals(rate.getBarber().getBranch().getId())) {
            throw new CatalogValidationException("Tỷ lệ không thuộc chi nhánh đang chọn.");
        }
        if (end == null || end.isBefore(today()) || end.isBefore(rate.getEffectiveFrom())) {
            throw new CatalogValidationException("Ngày ngừng không được trước hôm nay hoặc ngày hiệu lực.");
        }
        var service = rate.getStage().getService();
        var matching = rates.findByStageServiceIdAndEffectiveFrom(service.getId(), rate.getEffectiveFrom()).stream()
                .filter(item -> branchId.equals(item.getBarber().getBranch().getId()))
                .filter(item -> Objects.equals(item.getEffectiveTo(), rate.getEffectiveTo()))
                .filter(item -> item.getCommissionPercent().compareTo(rate.getCommissionPercent()) == 0)
                .toList();
        var barberIds = matching.stream().map(item -> item.getBarber().getId()).distinct().sorted().toList();
        if (!barberIds.isEmpty()) {
            barbers.findAllByIdInOrderByIdAscForUpdate(barberIds);
        }
        var now = OffsetDateTime.now(clock);
        for (var item : matching) {
            item.setEffectiveTo(end);
            item.setUpdatedAt(now);
        }
        rates.flush();
        validateLimits(branchId);
    }
}
