package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService.*;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService.Period;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

import static java.math.BigDecimal.ZERO;

/** Replay actual cash flows. Never apply today's net receipts to an earlier period. */
@Component
@RequiredArgsConstructor
class PayrollLedger {
    private final BarberCommissionRepository commissions;
    private final BarberCommissionPayoutRepository payouts;
    private final PayrollAdjustmentRepository adjustments;
    private final PaymentAllocationRepository payments;
    private final AppointmentScheduleRepository schedules;
    private final CommissionPolicyRepository policy;
    private final BarberRepository barbers;
    private final BarberPayrollRepository snapshots;
    private final PayrollPeriodRepository periods;
    private final PayrollDisbursementRepository disbursements;
    private final AdminRepository admins;
    private final Clock clock;

    record Portion(BarberCommission credit, OffsetDateTime at, BigDecimal amount) {}
    record Report(Page page, List<Portion> fifo) {}

    private static class Account {
        BigDecimal gross = ZERO, opening = ZERO, increased = ZERO, reduced = ZERO, paid = ZERO, corrected = ZERO;
        BigDecimal live = ZERO;
        long pending;
        int stages;
        final List<Portion> fifo = new ArrayList<>();

        void post(OffsetDateTime at, OffsetDateTime start, OffsetDateTime end, BigDecimal amount, String kind) {
            live = live.add(amount);
            if (at.isBefore(start)) opening = opening.add(amount);
            else if (at.isBefore(end)) {
                if ("PAYOUT".equals(kind)) paid = paid.subtract(amount);
                else if ("CORRECTION".equals(kind)) corrected = corrected.add(amount);
                else if (amount.signum() < 0) reduced = reduced.subtract(amount);
                else increased = increased.add(amount);
            }
        }

        BarberPay total(Option worker, BarberPayroll saved, boolean future) {
            var closing = opening.add(increased).subtract(reduced).subtract(paid).add(corrected);
            Integer count = stages;
            if (saved != null) {
                opening = saved.getOpeningBalance();
                gross = saved.getGrossEarned();
                increased = saved.getEligibleIncrease();
                reduced = saved.getRefundReduction();
                paid = saved.getPaid();
                corrected = saved.getAdjustments();
                closing = saved.getClosingBalance();
                count = saved.getCompletedStages();
            }
            var limit = fifo.stream().map(Portion::amount).reduce(ZERO, BigDecimal::add);
            var payable = future ? ZERO : live.min(limit).max(ZERO);
            return new BarberPay(worker.id(), worker.name(), gross, paid, closing.negate().max(ZERO), payable,
                    pending, opening, increased, reduced, corrected, closing, count);
        }
    }

    Report report(Branch branch, PayrollPeriod cycle, Long worker, Period range, boolean closing) {
        Long branchId = branch.getId();
        ZoneId zone = ZoneId.of(cycle.getTimezone());
        var start = range == null ? cycle.getStartsAt() : range.from().atZone(zone).toOffsetDateTime();
        var end = range == null ? cycle.getEndsAt() : range.to().atZone(zone).toOffsetDateTime();
        var now = OffsetDateTime.now(clock);
        var roster = barbers.payrollRoster(branchId).stream()
                .map(b -> new Option(b.getId(), b.getAccount().getFullName())).toList();
        var accounts = new LinkedHashMap<Long,Account>();
        for (var item : roster) {
            if (worker == null || worker.equals(item.id())) accounts.put(item.id(), new Account());
        }
        for (var row : policy.stageCounts(branchId, start, end)) {
            var account = accounts.get(row.getBarberId());
            if (account != null) account.stages = Math.toIntExact(row.getCompleted());
        }
        var credits = commissions.findCredits(branchId, worker);
        var views = new ArrayList<CreditView>();
        var events = new ArrayList<Movement>();
        var history = new ArrayList<PayoutView>();
        if (!credits.isEmpty()) {
            var ids = credits.stream().map(BarberCommission::getId).toList();
            var lines = credits.stream().map(c -> c.getLine().getId()).distinct().toList();
            var cash = payments.payrollEvents(lines).stream().collect(Collectors.groupingBy(a -> a.getAppointmentService().getId()));
            var paymentsOut = payouts.findByCommissionIdIn(ids).stream().collect(Collectors.groupingBy(p -> p.getCommission().getId()));
            var changes = adjustments.findByBarberCommissionIdIn(ids).stream().filter(x -> "CORRECTION".equals(x.getKind()))
                    .collect(Collectors.groupingBy(PayrollAdjustment::getBarberCommissionId));
            var visits = schedules.findByAppointmentServiceIdIn(lines).stream()
                    .collect(Collectors.groupingBy(v -> v.getAppointmentService().getId()));
            record Combo(Long line, Long barber) {}
            var combos = new HashSet<Combo>();
            for (var c : credits) {
                var line = c.getLine().getId();
                if (c.getEarnedAt().isAfter(now)) continue;
                // Old combo rows are per detail but only the first represents a monetary credit.
                if (Boolean.TRUE.equals(c.getComboSnapshot()) && c.getAllocatedBaseAmount() == null && !combos.add(new Combo(line,c.getBarber().getId()))) continue;
                var account = accounts.get(c.getBarber().getId());
                replay(account, c, visits.get(line), cash.getOrDefault(line,List.of()),
                        paymentsOut.getOrDefault(c.getId(),List.of()), changes.getOrDefault(c.getId(),List.of()),
                        start, end, now, zone, worker != null, views, events);
            }
            if (worker != null) {
                var reversed = changes.values().stream().flatMap(Collection::stream)
                        .map(PayrollAdjustment::getPayrollDisbursementId).collect(Collectors.toSet());
                for (var d : disbursements.findByBranchIdAndBarberIdOrderByPaidAtDescIdDesc(branchId,worker)) {
                    if (d.getPaidAt().isBefore(start) || !d.getPaidAt().isBefore(end)) continue;
                    var admin = admins.findById(d.getAdminId()).map(a -> a.getAccount().getFullName()).orElse("—");
                    history.add(new PayoutView(d.getId(),d.getReference(),d.getAmount(),local(d.getPaidAt(),zone),
                            d.getMethod(),admin,reversed.contains(d.getId())));
                }
            }
        }
        var saved = new HashMap<Long,BarberPayroll>();
        if (range == null && !closing && cycle.getId() != null && !"OPEN".equals(cycle.getStatus())) {
            snapshots.findByPayrollPeriodId(cycle.getId()).forEach(b -> saved.put(b.getBarberId(),b));
        }
        // Frozen balances take precedence over replay at the start of a new cycle.
        if (range == null && "OPEN".equals(cycle.getStatus())) {
            periods.findByBranchIdAndPayrollMonth(branchId,cycle.getPayrollMonth().minusMonths(1)).ifPresent(previous -> {
                for (var prior : snapshots.findByPayrollPeriodId(previous.getId())) {
                    var account = accounts.get(prior.getBarberId());
                    if (account == null) continue;
                    var difference = account.opening.subtract(prior.getClosingBalance());
                    account.opening = prior.getClosingBalance();
                    account.corrected = account.corrected.add(difference);
                    if (worker != null && difference.signum()!=0)
                        events.add(new Movement("Đối soát","Chênh lệch kỳ đã khóa",difference,local(start,zone)));
                }
            });
        }
        var totals = roster.stream().filter(b -> accounts.containsKey(b.id()))
                .map(b -> accounts.get(b.id()).total(b,saved.get(b.id()),start.isAfter(now))).toList();
        var portions = accounts.values().stream().flatMap(a -> a.fifo.stream())
                .sorted(Comparator.comparing((Portion p) -> p.at().toInstant()).thenComparing(p -> p.credit().getId())).toList();
        events.sort(Comparator.comparing(Movement::at).reversed());
        Collections.reverse(views);
        var window = new Period(local(start,zone).toLocalDateTime(), local(end,zone).toLocalDateTime());
        var info = new Cycle(branchId,branch.getName(),YearMonth.from(cycle.getPayrollMonth()),window,
                range == null ? cycle.getStatus() : "RANGE",branch.getPayrollClosingDay(),
                branch.getPayrollNextClosingDay() == null ? null : branch.getPayrollNextClosingDay().intValue(),
                branch.getPayrollChangeMonth());
        return new Report(new Page(roster,totals,views,history,events,info),portions);
    }

    private static OffsetDateTime local(OffsetDateTime at, ZoneId zone) {
        return at.atZoneSameInstant(zone).toOffsetDateTime();
    }

    private record Basis(BigDecimal price, BigDecimal part, BigDecimal denominator, BigDecimal rate) {
        BigDecimal eligibleReceipts(BigDecimal net) {
            return net.max(ZERO).min(price);
        }

        BigDecimal due(BigDecimal net) {
            if (rate == null || part == null || denominator.signum() == 0) return ZERO;
            return eligibleReceipts(net).multiply(part).multiply(rate).movePointLeft(2)
                    .divide(denominator,0,RoundingMode.DOWN);
        }

        static Basis of(BarberCommission c, List<AppointmentSchedule> visits) {
            var price = c.getLine().getAgreedPrice();
            var part = c.getAllocatedBaseAmount();
            var denominator = price;
            if (part == null && !Boolean.TRUE.equals(c.getComboSnapshot()) && visits.size() > 1) {
                var active = visits.stream().filter(v -> !"CANCELLED".equals(c.getLine().getAppointment().getStatus())
                        || "COMPLETED".equals(v.getStatus())).map(AppointmentSchedule::getCommissionBaseAmount).toList();
                if (active.stream().allMatch(Objects::nonNull)) {
                    part = c.getDetail().getAppointmentSchedule().getCommissionBaseAmount();
                    denominator = active.stream().reduce(ZERO,BigDecimal::add).max(price);
                }
            } else if (part == null) part = price;
            if (price.signum() < 0 || part != null && (part.signum() < 0 || part.compareTo(denominator)>0))
                throw new CatalogValidationException("Giá trị phân bổ không hợp lệ.");
            return new Basis(price,part,denominator,part == null ? null : c.getCommissionPercent());
        }
    }

    private void replay(Account account, BarberCommission c, List<AppointmentSchedule> visits,
                        List<PaymentAllocation> cash, List<BarberCommissionPayout> paid, List<PayrollAdjustment> changes,
                        OffsetDateTime start, OffsetDateTime end, OffsetDateTime now, ZoneId zone, boolean detail,
                        List<CreditView> views, List<Movement> events) {
        var basis = Basis.of(c,visits);
        var earnedAt = c.getEarnedAt();
        var code = c.getLine().getAppointment().getAppointmentCode();
        boolean earnedHere = !earnedAt.isBefore(start) && earnedAt.isBefore(end);
        boolean show = earnedHere;
        if (earnedHere) {
            account.gross = account.gross.add(basis.due(basis.price()));
            if (basis.rate() == null) account.pending++;
        }
        // Combine deposits and prior refunds before the service becomes eligible.
        record Flow(OffsetDateTime at, BigDecimal amount) {}
        var flows = new ArrayList<Flow>();
        var prepaid = ZERO;
        var received = ZERO;
        var refunded = ZERO;
        for (var allocation : cash) {
            var p = allocation.getPayment();
            if (p.getPaidAt() == null) throw new CatalogValidationException("Giao dịch thành công thiếu ngày thanh toán.");
            if (p.getPaidAt().isAfter(now)) continue;
            var at = p.getPaidAt().isAfter(earnedAt) ? p.getPaidAt() : earnedAt;
            var refund = "REFUND".equals(p.getType());
            var amount = allocation.getAmount();
            var signed = refund ? amount.negate() : amount;
            if (p.getPaidAt().isBefore(earnedAt)) prepaid = prepaid.add(signed);
            else flows.add(new Flow(at,signed));
            if (at.isBefore(end)) {
                received = received.add(refund ? amount.negate() : amount);
                if (refund) refunded = refunded.add(amount);
            }
        }
        var portions = new ArrayDeque<Portion>();
        var net = ZERO;
        if (prepaid.signum()!=0) flows.addFirst(new Flow(earnedAt,prepaid));
        for (var flow : flows) {
            var at = flow.at();
            var previous = basis.due(net);
            net = net.add(flow.amount());
            var delta = basis.due(net).subtract(previous);
            account.post(at,start,end,delta,"CASH");
            if (delta.signum() > 0) portions.add(new Portion(c,at,delta));
            if (delta.signum() < 0) consume(portions,delta.negate(),false);
            if (!at.isBefore(start) && at.isBefore(end) && delta.signum()!=0) {
                show = true;
                if (detail && (!earnedHere || delta.signum()<0))
                    events.add(new Movement(code,delta.signum()<0 ? "Hoàn tiền" : "Thu bổ sung",delta,local(at,zone)));
            }
        }
        var alreadyPaid = ZERO;
        var paidAtEnd = ZERO;
        for (var p : paid) {
            if (p.getPaidAt().isAfter(now)) continue;
            account.post(p.getPaidAt(),start,end,p.getAmount().negate(),"PAYOUT");
            alreadyPaid = alreadyPaid.add(p.getAmount());
            if (p.getPaidAt().isBefore(end)) {
                paidAtEnd = paidAtEnd.add(p.getAmount());
                if (!p.getPaidAt().isBefore(start)) show = true;
            }
        }
        for (var x : changes) {
            account.post(x.getRecordedAt(),start,end,x.getAmount(),"CORRECTION");
            alreadyPaid = alreadyPaid.subtract(x.getAmount());
            if (x.getRecordedAt().isBefore(end)) {
                paidAtEnd = paidAtEnd.subtract(x.getAmount());
                if (!x.getRecordedAt().isBefore(start)) {
                    show = true;
                    events.add(new Movement(code,"Điều chỉnh chi · " + x.getReason(),x.getAmount(),local(x.getRecordedAt(),zone)));
                }
            }
        }
        consume(portions,alreadyPaid,true);
        portions.stream().filter(p -> p.at().isBefore(end)).forEach(account.fifo::add);
        if (!show) return;
        var stage = c.getDetail().getAppointmentSchedule().getServiceStage();
        var cleared = basis.due(received);
        String status = basis.rate()==null ? "PENDING" : paidAtEnd.compareTo(cleared)>0 ? "EXCESS"
                : cleared.signum()==0 ? "WAITING" : paidAtEnd.compareTo(cleared)==0 ? "PAID" : "DUE";
        views.add(new CreditView(c.getBarber().getAccount().getFullName(),code,c.getLine().getServiceNameSnapshot(),
                stage.getName(),basis.rate(),basis.due(basis.price()),cleared,paidAtEnd,local(earnedAt,zone),
                c.getBasePercent(),c.getShiftPercent(),c.getBadgePercent(),c.getLevelPercent(),c.getComboSnapshot(),
                c.getReviewBonusPercent(),c.getLine().getAppointment().getId(),c.getDetail().getId(),
                basis.price(),basis.part(),received,refunded,status,basis.denominator(),basis.eligibleReceipts(received)));
    }

    private static void consume(Deque<Portion> portions, BigDecimal amount, boolean oldest) {
        while (amount.signum()>0 && !portions.isEmpty()) {
            var p = oldest ? portions.removeFirst() : portions.removeLast();
            amount = amount.subtract(p.amount());
            if (amount.signum()<0) {
                var rest = new Portion(p.credit(),p.at(),amount.negate());
                if (oldest) portions.addFirst(rest); else portions.addLast(rest);
            }
        }
    }
}
