package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateBatchForm;
import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyService;
import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyBonuses;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import jakarta.persistence.EntityManager;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@org.springframework.stereotype.Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PayrollServiceImpl implements PayrollService {
    private final EntityManager entityManager;
    private final BarberRepository barberRepository;
    private final BranchRepository branchRepository;
    private final AdminRepository adminRepository;
    private final CommissionPolicyService policy;
    private final CommissionPolicyRepository policyRepository;
    private final Optional<CommissionPolicyBonuses> bonuses;
    private final AppointmentDetailRepository detailRepository;
    private final AppointmentScheduleRepository scheduleRepository;
    private final BarberCommissionRepository commissionRepository;
    private final BarberCommissionPayoutRepository payoutRepository;
    private final BarberPayRateRepository rateRepository;
    private final PaymentAllocationRepository payments;
    private final Clock clock;

    @Override
    @Transactional
    public void saveRate(Long branchId, Long barberId, Long stageId, LocalDate effectiveFrom, BarberPayRateForm form) {
        policy.saveBatch(branchId, new BarberPayRateBatchForm(Collections.singletonList(barberId), null,
                Collections.singletonList(stageId), Collections.singletonList(form.commissionPercent()), effectiveFrom));
    }

    @Override
    @Transactional
    public void creditCompletedParts(Long lineId, OffsetDateTime completedAt) {
        var parts = detailRepository.findCompletedUncreditedParts(lineId);
        if (parts.isEmpty()) return;
        var line = parts.getFirst().getAppointmentSchedule().getAppointmentService();
        var branch = line.getAppointment().getBranch();
        var day = completedAt.atZoneSameInstant(ZoneId.of(branch.getTimezone())).toLocalDate();
        var month = day.withDayOfMonth(1);
        boolean combo = Boolean.TRUE.equals(line.getService().getIsCombo());
        var owners = parts.stream().collect(Collectors.groupingBy(p -> p.getBarber().getId()));
        var visits = scheduleRepository.findByAppointmentServiceIdIn(List.of(lineId));
        boolean complete = !"CANCELLED".equals(line.getAppointment().getStatus())
                && visits.stream().allMatch(s -> "COMPLETED".equals(s.getStatus()));
        var credits = new ArrayList<BarberCommission>();
        for (var entry : owners.entrySet()) {
            var barberId = entry.getKey();
            var done = entry.getValue();
            var count = policyRepository.completedStages(barberId, branch.getId(), month, lineId);
            var shift = policy.shiftBonus(branch.getId(), count + (complete ? done.size() : 0));
            var extra = bonuses.map(source -> source.forBarber(barberId)).orElse(null);
            for (var part : done) {
                var credit = new BarberCommission();
                credit.setLine(line);
                credit.setDetail(part);
                credit.setBarber(part.getBarber());
                credit.setEarnedAt(completedAt);
                credit.setEarnedMonth(month);
                credit.setComboSnapshot(combo);
                credit.setBasePercent(findRate(barberId, part.getAppointmentSchedule().getServiceStage().getId(), day));
                credit.setShiftPercent(shift);
                if (extra != null) {
                    credit.setBadgePercent(extra.badge());
                    credit.setLevelPercent(extra.level());
                }
                credits.add(credit);
            }
        }
        // An incomplete or split combo must never produce an independently payable stage.
        boolean validGroup = !combo || (owners.size() == 1
                && visits.stream().filter(v -> "COMPLETED".equals(v.getStatus())).count() == credits.size()
                && credits.stream().map(BarberCommission::getBasePercent).distinct().count() == 1);
        if (validGroup) {
            for (var credit : credits) {
                if (credit.getBasePercent() == null || credit.getBadgePercent() == null || credit.getLevelPercent() == null) continue;
                credit.setCommissionPercent(CommissionPolicyService.total(credit.getBasePercent(), credit.getShiftPercent(),
                        credit.getBadgePercent(), credit.getLevelPercent()));
            }
        }
        commissionRepository.saveAll(credits);
    }

    private BigDecimal findRate(Long barberId, Long stageId, LocalDate day) {
        return rateRepository.findFirstByBarberIdAndStageIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(barberId, stageId, day)
                .or(() -> rateRepository.findFirstByStageIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(stageId, day))
                .filter(rate -> rate.getEffectiveTo() == null || day.isBefore(rate.getEffectiveTo()))
                .map(BarberPayRate::getCommissionPercent).orElse(null);
    }

    @Override
    public Page month(YearMonth month, Long barberId) {
        return statement(null, month, barberId, null);
    }

    @Override
    public Page statement(Long branchId, YearMonth month, Long barberId, PayrollService.Period period) {
        var window = period != null ? period : new PayrollService.Period(month.atDay(1).atStartOfDay(),
                month.plusMonths(1).atDay(1).atStartOfDay());
        var recorded = balances(branchId, barberId);
        var barbers = (branchId == null ? barberRepository.findAllByOrderByIdAsc()
                : barberRepository.findByBranchIdOrderByIdAsc(branchId)).stream()
                .sorted(Comparator.comparing(b -> b.getAccount().getFullName())).toList();
        var rows = recorded.stream().filter(b -> inPeriod(b.credit(), window)).toList();
        var payouts = payoutHistory(branchId, window, barberId);
        var totals = new ArrayList<BarberPay>();
        for (var barber : barbers) {
            Long id = barber.getId();
            if (barberId != null && !id.equals(barberId)) continue;
            var all = recorded.stream().filter(b -> b.credit().getBarber().getId().equals(id)).toList();
            var selected = rows.stream().filter(b -> b.credit().getBarber().getId().equals(id)).toList();
            var paid = payouts.stream().filter(p -> p.getCommission().getBarber().getId().equals(id))
                    .map(BarberCommissionPayout::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            totals.add(new BarberPay(id, barber.getAccount().getFullName(),
                    selected.stream().map(Balance::earned).reduce(BigDecimal.ZERO, BigDecimal::add), paid,
                    all.stream().map(row -> row.delta().negate().max(BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add),
                    available(all, period), selected.stream().filter(row -> !row.configured()).count()));
        }
        var history = payouts.stream().map(p -> new PayoutView(p.getCommission().getBarber().getAccount().getFullName(),
                p.getReference(), p.getAmount(), p.getPaidAt().atZoneSameInstant(zone(p.getCommission())).toOffsetDateTime())).toList();
        return new Page(barbers.stream().map(b -> new Option(b.getId(), b.getAccount().getFullName())).toList(),
                totals, rows.stream().map(this::view).toList(), history);
    }

    private static ZoneId zone(BarberCommission credit) {
        return ZoneId.of(credit.getLine().getAppointment().getBranch().getTimezone());
    }

    private static boolean inPeriod(BarberCommission credit, PayrollService.Period period) {
        return period == null || period.contains(credit.getEarnedAt(), zone(credit).getId());
    }

    private static BigDecimal available(List<Balance> all, PayrollService.Period period) {
        if (period == null) return payable(all);
        var selected = all.stream().filter(row -> inPeriod(row.credit(), period)).toList();
        return payable(selected).min(payable(all));
    }

    private CreditView view(Balance row) {
        var credit = row.credit();
        var appointment = credit.getLine().getAppointment();
        return new CreditView(credit.getBarber().getAccount().getFullName(), appointment.getAppointmentCode(),
                credit.getLine().getServiceNameSnapshot(), credit.getDetail().getAppointmentSchedule().getServiceStage().getName(),
                row.configured() ? credit.getCommissionPercent() : null, row.earned(), row.cleared(), row.paid(),
                credit.getEarnedAt().atZoneSameInstant(zone(credit)).toOffsetDateTime(),
                credit.getBasePercent(), credit.getShiftPercent(), credit.getBadgePercent(), credit.getLevelPercent(),
                credit.getComboSnapshot());
    }

    private List<Balance> balances(Long branchId, Long barberId) {
        var credits = commissionRepository.findCredits(branchId, barberId);
        if (credits.isEmpty()) return List.of();
        var lines = credits.stream().map(c -> c.getLine().getId()).distinct().toList();
        var netByLine = payments.summarizeNetPaidByServiceLines(lines).stream()
                .collect(Collectors.toMap(PaymentAllocationRepository.ServiceLineAmountProjection::getAppointmentServiceId,
                        PaymentAllocationRepository.ServiceLineAmountProjection::getAmount));
        var payouts = payoutRepository.findByCommissionIdIn(credits.stream().map(BarberCommission::getId).toList());
        var paidByCredit = payouts.stream().collect(Collectors.groupingBy(p -> p.getCommission().getId(),
                Collectors.reducing(BigDecimal.ZERO, BarberCommissionPayout::getAmount, BigDecimal::add)));
        var bookedStages = scheduleRepository.findByAppointmentServiceIdIn(lines).stream().collect(Collectors.groupingBy(s -> s.getAppointmentService().getId()));
        record ComboKey(Long line, Long barber) {}
        var seenCombos = new HashSet<ComboKey>();
        return credits.stream().filter(c -> !Boolean.TRUE.equals(c.getComboSnapshot())
                || seenCombos.add(new ComboKey(c.getLine().getId(), c.getBarber().getId()))).map(c -> {
            var rate = c.getCommissionPercent();
            var invoice = c.getLine().getAgreedPrice();
            var received = netByLine.getOrDefault(c.getLine().getId(), BigDecimal.ZERO).max(BigDecimal.ZERO).min(invoice);
            var stages = bookedStages.get(c.getLine().getId());
            // Historical credits always retain their original per-stage rounding and payout links.
            var isMultiPart = !Boolean.TRUE.equals(c.getComboSnapshot()) && stages.size() > 1;
            if (c.getComboSnapshot() != null && rate != null) {
                CommissionPolicyService.percent(rate);
                if (invoice.signum() < 0) throw new CatalogValidationException("Giá đã chốt không hợp lệ.");
            }
            if ("CANCELLED".equals(c.getLine().getAppointment().getStatus())) {
                stages = stages.stream().filter(s -> "COMPLETED".equals(s.getStatus())).toList();
            }
            var ready = !isMultiPart || stages.stream().allMatch(s -> s.getCommissionBaseAmount() != null);
            BigDecimal stageValue = isMultiPart ? c.getDetail().getAppointmentSchedule().getCommissionBaseAmount() : invoice;
            BigDecimal denominator = !isMultiPart || !ready ? invoice : stages.stream().map(AppointmentSchedule::getCommissionBaseAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).max(invoice);
            if (c.getComboSnapshot() != null && ready && (stageValue.signum() < 0 || stageValue.compareTo(denominator) > 0)) {
                throw new CatalogValidationException("Giá công đoạn vượt giá trị phân bổ.");
            }
            var earned = commission(invoice, rate, ready ? stageValue : null, denominator);
            var cleared = commission(received, rate, ready ? stageValue : null, denominator);
            if (c.getComboSnapshot() != null && (earned.compareTo(invoice) > 0 || cleared.compareTo(earned) > 0)) {
                throw new CatalogValidationException("Hoa hồng vượt giá đã chốt.");
            }
            return new Balance(c, ready && rate != null, earned, cleared, paidByCredit.getOrDefault(c.getId(), BigDecimal.ZERO));
        }).toList();
    }

    private static BigDecimal commission(BigDecimal amount, BigDecimal rate, BigDecimal stageValue, BigDecimal denominator) {
        if (rate == null || stageValue == null || denominator.signum() == 0) return BigDecimal.ZERO;
        return amount.multiply(stageValue).multiply(rate).movePointLeft(2).divide(denominator, 0, RoundingMode.DOWN);
    }

    private record Balance(BarberCommission credit, boolean configured, BigDecimal earned, BigDecimal cleared, BigDecimal paid) {
        BigDecimal delta() { return cleared.subtract(paid); }
    }

    private static BigDecimal payable(List<Balance> balances) {
        return balances.stream().map(Balance::delta).reduce(BigDecimal.ZERO, BigDecimal::add).max(BigDecimal.ZERO);
    }

    @Override
    @Transactional
    public BigDecimal recordPayout(Long branchId, Long barberId, Long adminId, String reference, BigDecimal expectedAmount) {
        return recordPayout(branchId, barberId, adminId, reference, expectedAmount, null);
    }

    @Override
    @Transactional
    public BigDecimal recordPayout(Long branchId, Long barberId, Long adminId, String reference, BigDecimal expectedAmount,
                                   PayrollService.Period period) {
        if (reference == null || reference.isBlank() || reference.length() > 100) {
            throw new CatalogValidationException("Nhập mã đối soát chi tiền, tối đa 100 ký tự.");
        }
        var ref = reference.strip();
        var branchIds = new TreeSet<>(creditBranches(barberId));
        branchIds.add(getBarber(barberId).getBranch().getId());
        branchIds.forEach(this::lockBranch);
        var barber = lockBarber(barberId);
        if (!branchId.equals(barber.getBranch().getId()) || !branchIds.contains(branchId) || !branchIds.containsAll(creditBranches(barberId))) {
            throw new CatalogValidationException("Dữ liệu chi nhánh vừa thay đổi. Hãy tải lại trước khi ghi nhận chi tiền.");
        }
        var previous = payoutRepository.findByCommissionBarberIdAndReference(barberId, ref);
        if (!previous.isEmpty()) {
            var previousAmount = previous.stream().map(BarberCommissionPayout::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (expectedAmount == null || previousAmount.compareTo(expectedAmount) != 0
                    || previous.stream().anyMatch(p -> !branchId.equals(p.getCommission().getLine().getAppointment().getBranch().getId())
                            || !inPeriod(p.getCommission(), period))) {
                throw new CatalogValidationException("Mã đối soát đã được dùng cho một khoản chi khác.");
            }
            return previousAmount;
        }

        var balances = balances(branchId, barberId);
        var amount = available(balances, period);
        if (amount.signum() == 0 || expectedAmount == null || amount.compareTo(expectedAmount) != 0) {
            throw new CatalogValidationException("Số tiền có thể chi đã thay đổi. Hãy tải lại để đối soát.");
        }
        var admin = adminRepository.findById(adminId).orElseThrow(() -> new CatalogValidationException("Không tìm thấy quản trị viên."));
        var now = OffsetDateTime.now(clock);
        var remaining = amount;
        for (var row : balances) {
            if (!inPeriod(row.credit(), period)) continue;
            var allocation = row.delta().max(BigDecimal.ZERO).min(remaining);
            if (allocation.signum() == 0) continue;
            var payout = new BarberCommissionPayout();
            payout.setCommission(row.credit());
            payout.setAdmin(admin);
            payout.setAmount(allocation);
            payout.setReference(ref);
            payout.setPaidAt(now);
            payoutRepository.save(payout);
            remaining = remaining.subtract(allocation);
            if (remaining.signum() == 0) break;
        }
        return amount;
    }

    private Barber getBarber(Long barberId) {
        return barberRepository.findById(barberId).orElseThrow(() -> new CatalogValidationException("Không tìm thấy thợ."));
    }

    private void lockBranch(Long branchId) {
        branchRepository.findByIdForUpdate(branchId).orElseThrow(() -> new CatalogValidationException("Không tìm thấy chi nhánh."));
    }

    private Barber lockBarber(Long barberId) {
        var barber = getBarber(barberId);
        lockBranch(barber.getBranch().getId());
        var locked = barberRepository.findByIdForUpdate(barberId)
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy thợ."));
        entityManager.refresh(locked);
        return locked;
    }

    private List<Long> creditBranches(Long barberId) {
        return commissionRepository.findCreditBranches(barberId);
    }

    private List<BarberCommissionPayout> payoutHistory(Long branchId, PayrollService.Period period, Long barberId) {
        return payoutRepository.findHistory(branchId, barberId, period.from().atOffset(ZoneOffset.MAX),
                        period.to().atOffset(ZoneOffset.MIN)).stream()
                .filter(p -> period.contains(p.getPaidAt(), zone(p.getCommission()).getId())).toList();
    }
}
