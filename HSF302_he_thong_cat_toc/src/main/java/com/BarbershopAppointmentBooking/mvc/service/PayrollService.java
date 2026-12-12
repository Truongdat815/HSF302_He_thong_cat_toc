package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentAllocationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ScheduleRepository;
import jakarta.validation.Valid;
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
public class PayrollService {
    private final ScheduleRepository store;
    private final PaymentAllocationRepository payments;
    private final Clock clock;

    public record Option(Long id, String name) {}
    public record RateView(String barber, String stage, BigDecimal percent, LocalDate from) {}
    public record BarberPay(Long barberId, String name, BigDecimal earnedInMonth, BigDecimal paidInMonth,
                            BigDecimal excessPaid, BigDecimal payable, long unconfigured) {}
    public record CreditView(String barber, String code, String service, String stage, BigDecimal percent,
                             BigDecimal earned, BigDecimal cleared, BigDecimal paid, OffsetDateTime earnedAt) {}
    public record PayoutView(String barber, String reference, BigDecimal amount, OffsetDateTime paidAt) {}
    public record Page(List<Option> barbers, List<Option> stages, List<RateView> rates, List<BarberPay> totals,
                       List<CreditView> credits, List<PayoutView> payouts) {}

    @Transactional
    public void saveRate(Long barberId, Long stageId, LocalDate effectiveFrom, @Valid BarberPayRateForm form) {
        var barber = store.lockBarber(barberId);
        var stage = store.get(ServiceStage.class, stageId);
        var serviceId = stage.getService().getId();
        var skills = store.query(BarberService.class, "from BarberService b where b.barber.id=:barber and b.service.id=:service",
                "barber", barberId, "service", serviceId);
        var unconfiguredCredits = store.query(BarberCommission.class, """
                from BarberCommission c where c.barber.id=:barber and c.detail.appointmentSchedule.serviceStage.id=:stage
                and c.commissionPercent is null and c.earnedMonth >= :from
                """, "barber", barberId, "stage", stageId, "from", effectiveFrom.withDayOfMonth(1));
        if (skills.isEmpty() && unconfiguredCredits.isEmpty()) {
            throw new CatalogValidationException("Thợ chưa được gán dịch vụ này và chưa có công đoạn cần cấu hình hoa hồng.");
        }
        var rates = store.query(BarberPayRate.class, """
                from BarberPayRate r where r.barber.id=:barber and r.stage.id=:stage and r.effectiveFrom=:from
                """, "barber", barberId, "stage", stageId, "from", effectiveFrom);
        var rate = rates.isEmpty() ? new BarberPayRate() : rates.getFirst();
        rate.setBarber(barber);
        rate.setStage(stage);
        rate.setEffectiveFrom(effectiveFrom);
        rate.setCommissionPercent(form.commissionPercent());
        rate.setUpdatedAt(OffsetDateTime.now(clock));
        if (rate.getId() == null) store.save(rate);
        store.flush();
        for (var credit : unconfiguredCredits) {
            var savedZone = ZoneId.of(credit.getLine().getAppointment().getBranch().getTimezone());
            var day = credit.getEarnedAt().atZoneSameInstant(savedZone).toLocalDate();
            credit.setCommissionPercent(findRate(barberId, stageId, day));
        }
    }

    @Transactional
    public void creditCompletedParts(Long lineId, OffsetDateTime completedAt) {
        var parts = store.query(AppointmentDetail.class, """
                from AppointmentDetail d join fetch d.appointmentSchedule s join fetch s.appointmentService l
                where l.id=:line and l.status='COMPLETED' and d.status='COMPLETED'
                  and not exists (select 1 from AppointmentSchedule part where part.appointmentService=l and part.status<>'COMPLETED')
                  and d.id = (select min(x.id) from AppointmentDetail x where x.appointmentSchedule=s and x.status='COMPLETED')
                  and not exists (select 1 from BarberCommission c where c.detail.appointmentSchedule=s)
                """, "line", lineId);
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
            store.save(credit);
        }
    }

    private BigDecimal findRate(Long barberId, Long stageId, LocalDate day) {
        return store.query(BarberPayRate.class, """
                from BarberPayRate r where r.barber.id=:barber and r.stage.id=:stage
                and r.effectiveFrom <= :day order by r.effectiveFrom desc limit 1
                """, "barber", barberId, "stage", stageId, "day", day).stream()
                .map(BarberPayRate::getCommissionPercent).findFirst().orElse(null);
    }

    public Page month(YearMonth month, Long barberId) {
        var from = month.atDay(1);
        var recorded = balances(barberId);
        var barbers = store.query(Barber.class, "from Barber b join fetch b.account a order by a.fullName,b.id");
        var rows = recorded.stream().filter(row -> from.equals(row.credit().getEarnedMonth())).toList();
        var totals = barbers.stream().filter(barber -> barberId == null || barberId.equals(barber.getId()))
                .map(barber -> summarize(barber, recorded, from)).toList();
        var stages = store.query(ServiceStage.class, "from ServiceStage st join fetch st.service s join fetch s.branch order by s.name,st.sequenceOrder").stream()
                .map(st -> new Option(st.getId(), st.getService().getName() + " · " + st.getName() + " · " + st.getService().getBranch().getName())).toList();
        var rates = store.query(BarberPayRate.class, """
                from BarberPayRate r join fetch r.barber b join fetch b.account join fetch r.stage st join fetch st.service
                where (:barber is null or b.id=:barber) and r.effectiveFrom <= :until
                and not exists (select 1 from BarberPayRate newer where newer.barber=r.barber and newer.stage=r.stage
                    and newer.effectiveFrom <= :until and newer.effectiveFrom > r.effectiveFrom)
                order by b.id,st.id
                """, "barber", barberId, "until", month.atEndOfMonth()).stream()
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
        var credits = store.query(BarberCommission.class, """
                from BarberCommission c join fetch c.barber b join fetch b.account
                join fetch c.line l join fetch l.service join fetch l.appointment a join fetch a.branch
                join fetch c.detail d join fetch d.appointmentSchedule s join fetch s.serviceStage
                where (:barber is null or b.id=:barber) order by c.earnedAt,c.id
                """, "barber", barberId);
        if (credits.isEmpty()) return List.of();
        var lines = credits.stream().map(c -> c.getLine().getId()).distinct().toList();
        var netByLine = payments.summarizeNetPaidByServiceLines(lines).stream()
                .collect(Collectors.toMap(PaymentAllocationRepository.ServiceLineAmountProjection::getAppointmentServiceId,
                        PaymentAllocationRepository.ServiceLineAmountProjection::getAmount));
        var payouts = store.query(BarberCommissionPayout.class,
                "from BarberCommissionPayout p where p.commission.id in :ids", "ids", credits.stream().map(BarberCommission::getId).toList());
        var paidByCredit = payouts.stream().collect(Collectors.groupingBy(p -> p.getCommission().getId(),
                Collectors.reducing(BigDecimal.ZERO, BarberCommissionPayout::getAmount, BigDecimal::add)));
        var bookedStages = store.query(AppointmentSchedule.class, "from AppointmentSchedule s where s.appointmentService.id in :ids",
                "ids", lines).stream().collect(Collectors.groupingBy(s -> s.getAppointmentService().getId()));
        return credits.stream().map(c -> {
            var rate = c.getCommissionPercent();
            var invoice = c.getLine().getAgreedPrice();
            var received = netByLine.getOrDefault(c.getLine().getId(), BigDecimal.ZERO).max(BigDecimal.ZERO).min(invoice);
            var stages = bookedStages.get(c.getLine().getId());
            var isMultiPart = stages.size() > 1;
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

    @Transactional
    public BigDecimal recordPayout(Long barberId, Long adminId, String reference, BigDecimal expectedAmount) {
        if (reference == null || reference.isBlank() || reference.length() > 100) {
            throw new CatalogValidationException("Nhập mã đối soát chi tiền, tối đa 100 ký tự.");
        }
        var ref = reference.strip();
        var branchIds = new TreeSet<>(creditBranches(barberId));
        branchIds.add(store.get(Barber.class, barberId).getBranch().getId());
        branchIds.forEach(store::lockBranch);
        var barber = store.lockBarber(barberId);
        if (!branchIds.contains(barber.getBranch().getId()) || !branchIds.containsAll(creditBranches(barberId))) {
            throw new CatalogValidationException("Dữ liệu chi nhánh vừa thay đổi. Hãy tải lại trước khi ghi nhận phát tiền.");
        }
        var previous = store.query(BarberCommissionPayout.class, """
                from BarberCommissionPayout p where p.commission.barber.id=:barber and p.reference=:reference
                """, "barber", barberId, "reference", ref);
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
        var admin = store.get(Admin.class, adminId);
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
            store.save(payout);
            remaining = remaining.subtract(allocation);
            if (remaining.signum() == 0) break;
        }
        return amount;
    }

    private List<Long> creditBranches(Long barberId) {
        return store.query(Long.class, "select distinct c.line.appointment.branch.id from BarberCommission c where c.barber.id=:barber",
                "barber", barberId);
    }

    private List<PayoutView> payoutHistory(YearMonth month, Long barberId) {
        var earliest = month.atDay(1).atStartOfDay().atOffset(ZoneOffset.MAX);
        var latest = month.plusMonths(1).atDay(1).atStartOfDay().atOffset(ZoneOffset.MIN);
        return store.query(BarberCommissionPayout.class, """
                from BarberCommissionPayout p join fetch p.commission c join fetch c.barber b join fetch b.account
                join fetch c.line l join fetch l.appointment a join fetch a.branch
                where (:barber is null or b.id=:barber) and p.paidAt >= :from and p.paidAt < :to order by p.paidAt desc,p.id desc
                """, "barber", barberId, "from", earliest, "to", latest).stream().flatMap(p -> {
            var zone = ZoneId.of(p.getCommission().getLine().getAppointment().getBranch().getTimezone());
            var paidAt = p.getPaidAt().atZoneSameInstant(zone);
            if (!month.equals(YearMonth.from(paidAt))) return java.util.stream.Stream.empty();
            return java.util.stream.Stream.of(new PayoutView(p.getCommission().getBarber().getAccount().getFullName(),
                    p.getReference(), p.getAmount(), paidAt.toOffsetDateTime()));
        }).toList();
    }
}
