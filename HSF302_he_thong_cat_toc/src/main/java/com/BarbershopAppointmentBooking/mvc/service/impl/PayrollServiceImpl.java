package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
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
    private final BarberServiceRepository barberServiceRepository;
    private final ServiceStageRepository stageRepository;
    private final AppointmentDetailRepository detailRepository;
    private final AppointmentScheduleRepository scheduleRepository;
    private final BarberCommissionRepository commissionRepository;
    private final BarberCommissionPayoutRepository payoutRepository;
    private final BarberPayRateRepository rateRepository;
    private final PaymentAllocationRepository payments;
    private final Clock clock;

    @Override
    @Transactional
    public void saveRate(Long barberId, Long stageId, LocalDate effectiveFrom, BarberPayRateForm form) {
        var barber = lockBarber(barberId);
        var stage = stageRepository.findById(stageId).orElseThrow(() -> new CatalogValidationException("Không tìm thấy công đoạn."));
        var serviceId = stage.getService().getId();
        boolean hasSkill = barberServiceRepository.existsByIdBarberIdAndIdServiceId(barberId, serviceId);
        var unconfiguredCredits = commissionRepository.findUnconfigured(barberId, stageId, effectiveFrom.withDayOfMonth(1));
        if (!hasSkill && unconfiguredCredits.isEmpty()) {
            throw new CatalogValidationException("Thợ chưa được gán dịch vụ này và chưa có công đoạn cần cấu hình hoa hồng.");
        }
        var rate = rateRepository.findByBarberIdAndStageIdAndEffectiveFrom(barberId, stageId, effectiveFrom).orElseGet(BarberPayRate::new);
        rate.setBarber(barber);
        rate.setStage(stage);
        rate.setEffectiveFrom(effectiveFrom);
        rate.setCommissionPercent(form.commissionPercent());
        rate.setUpdatedAt(OffsetDateTime.now(clock));
        rateRepository.saveAndFlush(rate);
        for (var credit : unconfiguredCredits) {
            var savedZone = ZoneId.of(credit.getLine().getAppointment().getBranch().getTimezone());
            var day = credit.getEarnedAt().atZoneSameInstant(savedZone).toLocalDate();
            credit.setCommissionPercent(findRate(barberId, stageId, day));
        }
    }

    @Override
    @Transactional
    public void creditCompletedParts(Long lineId, OffsetDateTime completedAt) {
        var parts = detailRepository.findCompletedUncreditedParts(lineId);
        for (var part : parts) {
            var line = part.getAppointmentSchedule().getAppointmentService();
            var zone = ZoneId.of(line.getAppointment().getBranch().getTimezone());
            var day = completedAt.atZoneSameInstant(zone).toLocalDate();
            var credit = new BarberCommission();
            credit.setLine(line);
            credit.setDetail(part);
            credit.setBarber(part.getBarber());
            credit.setEarnedAt(completedAt);
            credit.setEarnedMonth(day.withDayOfMonth(1));
            credit.setCommissionPercent(findRate(part.getBarber().getId(), part.getAppointmentSchedule().getServiceStage().getId(), day));
            commissionRepository.save(credit);
        }
    }

    private BigDecimal findRate(Long barberId, Long stageId, LocalDate day) {
        return rateRepository.findFirstByBarberIdAndStageIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(barberId, stageId, day)
                .map(BarberPayRate::getCommissionPercent).orElse(null);
    }

    @Override
    public Page month(YearMonth month, Long barberId) {
        var from = month.atDay(1);
        var recorded = balances(barberId);
        var barbers = barberRepository.findAllByOrderByIdAsc().stream().sorted(Comparator.comparing(b -> b.getAccount().getFullName())).toList();
        var rows = recorded.stream().filter(row -> from.equals(row.credit().getEarnedMonth())).toList();
        var totals = barbers.stream().filter(barber -> barberId == null || barberId.equals(barber.getId()))
                .map(barber -> summarize(barber, recorded, from)).toList();
        var stages = stageRepository.findPayrollOptions().stream()
                .map(st -> new Option(st.getId(), st.getService().getName() + " · " + st.getName() + " · " + st.getService().getBranch().getName())).toList();
        var rates = rateRepository.findLatestRates(barberId, month.atEndOfMonth()).stream()
                .map(r -> new RateView(r.getBarber().getAccount().getFullName(), r.getStage().getService().getName() + " · " + r.getStage().getName(),
                        r.getCommissionPercent(), r.getEffectiveFrom())).toList();
        var payoutRows = payoutHistory(month, barberId);
        return new Page(barbers.stream().map(b -> new Option(b.getId(), b.getAccount().getFullName())).toList(), stages,
                rates, totals, rows.stream().map(this::view).toList(), payoutRows);
    }

    private BarberPay summarize(Barber barber, List<Balance> all, LocalDate month) {
        var credits = all.stream().filter(row -> row.credit().getBarber().getId().equals(barber.getId())).toList();
        var inMonth = credits.stream().filter(row -> month.equals(row.credit().getEarnedMonth())).toList();
        return new BarberPay(barber.getId(), barber.getAccount().getFullName(),
                inMonth.stream().map(Balance::earned).reduce(BigDecimal.ZERO, BigDecimal::add),
                inMonth.stream().map(Balance::paid).reduce(BigDecimal.ZERO, BigDecimal::add),
                credits.stream().map(row -> row.delta().negate().max(BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add),
                payable(credits), inMonth.stream().filter(row -> !row.configured()).count());
    }

    private CreditView view(Balance row) {
        var credit = row.credit();
        var appointment = credit.getLine().getAppointment();
        return new CreditView(credit.getBarber().getAccount().getFullName(), appointment.getAppointmentCode(),
                credit.getLine().getServiceNameSnapshot(), credit.getDetail().getAppointmentSchedule().getServiceStage().getName(),
                row.configured() ? credit.getCommissionPercent() : null, row.earned(), row.cleared(), row.paid(),
                credit.getEarnedAt().atZoneSameInstant(ZoneId.of(appointment.getBranch().getTimezone())).toOffsetDateTime());
    }

    private List<Balance> balances(Long barberId) {
        var credits = commissionRepository.findCredits(barberId);
        if (credits.isEmpty()) return List.of();
        var lines = credits.stream().map(c -> c.getLine().getId()).distinct().toList();
        var netByLine = payments.summarizeNetPaidByServiceLines(lines).stream()
                .collect(Collectors.toMap(PaymentAllocationRepository.ServiceLineAmountProjection::getAppointmentServiceId,
                        PaymentAllocationRepository.ServiceLineAmountProjection::getAmount));
        var payouts = payoutRepository.findByCommissionIdIn(credits.stream().map(BarberCommission::getId).toList());
        var paidByCredit = payouts.stream().collect(Collectors.groupingBy(p -> p.getCommission().getId(),
                Collectors.reducing(BigDecimal.ZERO, BarberCommissionPayout::getAmount, BigDecimal::add)));
        var bookedStages = scheduleRepository.findByAppointmentServiceIdIn(lines).stream().collect(Collectors.groupingBy(s -> s.getAppointmentService().getId()));
        return credits.stream().map(c -> {
            var rate = c.getCommissionPercent();
            var invoice = c.getLine().getAgreedPrice();
            var received = netByLine.getOrDefault(c.getLine().getId(), BigDecimal.ZERO).max(BigDecimal.ZERO).min(invoice);
            var stages = bookedStages.get(c.getLine().getId());
            var isMultiPart = stages.size() > 1;
            if ("CANCELLED".equals(c.getLine().getAppointment().getStatus())) {
                stages = stages.stream().filter(s -> "COMPLETED".equals(s.getStatus())).toList();
            }
            var ready = !isMultiPart || stages.stream().allMatch(s -> s.getCommissionBaseAmount() != null);
            BigDecimal stageValue = isMultiPart ? c.getDetail().getAppointmentSchedule().getCommissionBaseAmount() : invoice;
            BigDecimal denominator = !isMultiPart || !ready ? invoice : stages.stream().map(AppointmentSchedule::getCommissionBaseAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).max(invoice);
            return new Balance(c, ready && rate != null,
                    commission(invoice, rate, ready ? stageValue : null, denominator), commission(received, rate, ready ? stageValue : null, denominator),
                    paidByCredit.getOrDefault(c.getId(), BigDecimal.ZERO));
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
    public BigDecimal recordPayout(Long barberId, Long adminId, String reference, BigDecimal expectedAmount) {
        if (reference == null || reference.isBlank() || reference.length() > 100) {
            throw new CatalogValidationException("Nhập mã đối soát chi tiền, tối đa 100 ký tự.");
        }
        var ref = reference.strip();
        var branchIds = new TreeSet<>(creditBranches(barberId));
        branchIds.add(getBarber(barberId).getBranch().getId());
        branchIds.forEach(this::lockBranch);
        var barber = lockBarber(barberId);
        if (!branchIds.contains(barber.getBranch().getId()) || !branchIds.containsAll(creditBranches(barberId))) {
            throw new CatalogValidationException("Dữ liệu chi nhánh vừa thay đổi. Hãy tải lại trước khi ghi nhận phát tiền.");
        }
        var previous = payoutRepository.findByCommissionBarberIdAndReference(barberId, ref);
        if (!previous.isEmpty()) {
            var previousAmount = previous.stream().map(BarberCommissionPayout::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (expectedAmount == null || previousAmount.compareTo(expectedAmount) != 0) {
                throw new CatalogValidationException("Mã đối soát đã được dùng cho một khoản chi khác.");
            }
            return previousAmount;
        }

        var balances = balances(barberId);
        var amount = payable(balances);
        if (amount.signum() == 0 || expectedAmount == null || amount.compareTo(expectedAmount) != 0) {
            throw new CatalogValidationException("Số tiền có thể phát đã thay đổi. Hãy tải lại để đối soát.");
        }
        var admin = adminRepository.findById(adminId).orElseThrow(() -> new CatalogValidationException("Không tìm thấy quản trị viên."));
        var now = OffsetDateTime.now(clock);
        var remaining = amount;
        for (var row : balances) {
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

    private List<PayoutView> payoutHistory(YearMonth month, Long barberId) {
        var earliest = month.atDay(1).atStartOfDay().atOffset(ZoneOffset.MAX);
        var latest = month.plusMonths(1).atDay(1).atStartOfDay().atOffset(ZoneOffset.MIN);
        return payoutRepository.findHistory(barberId, earliest, latest).stream().flatMap(p -> {
            var zone = ZoneId.of(p.getCommission().getLine().getAppointment().getBranch().getTimezone());
            var paidAt = p.getPaidAt().atZoneSameInstant(zone);
            if (!month.equals(YearMonth.from(paidAt))) return java.util.stream.Stream.empty();
            return java.util.stream.Stream.of(new PayoutView(p.getCommission().getBarber().getAccount().getFullName(),
                    p.getReference(), p.getAmount(), paidAt.toOffsetDateTime()));
        }).toList();
    }
}
