package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.*;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Transactional
public class PayrollPeriodServiceImpl implements PayrollPeriodService {
    private final PayrollPeriodRepository periods;
    private final BarberPayrollRepository payrolls;
    private final BranchRepository branches;
    private final BarberCommissionRepository commissions;
    private final PayrollLedger ledger;
    private final PayrollReviews reviews;
    private final Clock clock;

    private static LocalDate boundary(YearMonth month, int day) {
        return month.atDay(Math.min(day,month.lengthOfMonth())).plusDays(1);
    }

    static YearMonth monthAt(LocalDate date, int day) {
        return YearMonth.from(date).plusMonths(date.getDayOfMonth()>day ? 1 : 0);
    }

    private PayrollPeriod build(Branch b, YearMonth month, PayrollPeriod prior) {
        var zone = ZoneId.of(b.getTimezone());
        short day = b.getPayrollClosingDay();
        var start = prior == null ? boundary(month.minusMonths(1),day).atStartOfDay(zone).toOffsetDateTime() : prior.getEndsAt();
        if (b.getPayrollChangeMonth()!=null && !month.atDay(1).isBefore(b.getPayrollChangeMonth())) {
            day = b.getPayrollNextClosingDay();
            if (month.atDay(1).isAfter(b.getPayrollChangeMonth()))
                start = boundary(month.minusMonths(1),day).atStartOfDay(zone).toOffsetDateTime();
        }
        var row = new PayrollPeriod();
        row.setBranchId(b.getId());
        row.setPayrollMonth(month.atDay(1));
        row.setClosingDay(day);
        row.setTimezone(b.getTimezone());
        row.setStartsAt(start);
        row.setEndsAt(boundary(month,day).atStartOfDay(zone).toOffsetDateTime());
        row.setStatus("OPEN");
        return row;
    }

    @Override
    public void configure(Long branchId, int day) {
        if (day < 1 || day > 31) throw new CatalogValidationException("Ngày chốt phải từ 1 đến 31.");
        var branch = lock(branchId);
        var active = advance(branch);
        boolean cancel = day == branch.getPayrollClosingDay();
        branch.setPayrollNextClosingDay(cancel ? null : (short)day);
        branch.setPayrollChangeMonth(cancel ? null : active.getPayrollMonth().plusMonths(1));
    }

    private Branch lock(Long id) {
        return branches.findByIdForUpdate(id).orElseThrow(() -> new CatalogValidationException("Không tìm thấy chi nhánh."));
    }

    @Override
    public void catchUp(Long branchId) {
        advance(lock(branchId));
    }

    PayrollPeriod advance(Branch b) {
        var now = OffsetDateTime.now(clock);
        var zone = ZoneId.of(b.getTimezone());
        var current = periods.findByBranchIdAndStatus(b.getId(),"OPEN").orElseGet(() -> {
            var prior = periods.findFirstByBranchIdOrderByEndsAtDesc(b.getId()).orElse(null);
            var first = commissions.firstEarned(b.getId());
            var month = prior != null ? YearMonth.from(prior.getPayrollMonth()).plusMonths(1)
                    : monthAt((first == null ? now : first).atZoneSameInstant(zone).toLocalDate(),b.getPayrollClosingDay());
            return periods.save(build(b,month,prior));
        });
        while (!current.getEndsAt().isAfter(now)) {
            close(b,current,now);
            var next = build(b,YearMonth.from(current.getPayrollMonth()).plusMonths(1),current);
            if (b.getPayrollChangeMonth()!=null && !next.getPayrollMonth().isBefore(b.getPayrollChangeMonth())) {
                b.setPayrollClosingDay(next.getClosingDay());
                b.setPayrollChangeMonth(null);
                b.setPayrollNextClosingDay(null);
            }
            current = periods.save(next);
        }
        return current;
    }

    private void close(Branch branch, PayrollPeriod cycle, OffsetDateTime now) {
        if (reviews.enabled()) {
            var values = new HashMap<Long,java.math.BigDecimal>();
            for (var c : commissions.findByPayrollPeriodId(cycle.getId())) {
                if (c.getCommissionPercent()==null) continue;
                var extra = values.computeIfAbsent(c.getBarber().getId(), id -> reviews.percent(cycle,id));
                var prior = c.getReviewBonusPercent();
                var base = prior == null ? c.getCommissionPercent() : c.getCommissionPercent().subtract(prior);
                c.setReviewBonusPercent(extra);
                c.setCommissionPercent(CommissionPolicyService.percent(base.add(extra)));
            }
        }
        var page = ledger.report(branch,cycle,null,null,true).page();
        for (var item : page.totals()) {
            var row = new BarberPayroll();
            row.setPayrollPeriodId(cycle.getId());
            row.setBarberId(item.barberId());
            row.setOpeningBalance(item.opening());
            row.setGrossEarned(item.earnedInMonth());
            row.setEligibleIncrease(item.eligible());
            row.setRefundReduction(item.reduction());
            row.setAdjustments(item.adjustments());
            row.setPaid(item.paidInMonth());
            row.setClosingBalance(item.closing());
            row.setCompletedStages(item.stages());
            payrolls.save(row);
        }
        cycle.setStatus("CLOSED");
        cycle.setClosedAt(now);
        periods.saveAndFlush(cycle);
    }

    PayrollPeriod resolve(Branch branch, YearMonth selected) {
        var current = periods.findByBranchIdAndStatus(branch.getId(),"OPEN").orElse(null);
        if (current == null || !current.getEndsAt().isAfter(OffsetDateTime.now(clock))) current = advance(lock(branch.getId()));
        if (selected == null || selected.equals(YearMonth.from(current.getPayrollMonth()))) return current;
        var found = periods.findByBranchIdAndPayrollMonth(branch.getId(),selected.atDay(1));
        if (found.isPresent()) return found.get();
        var projected = build(branch,selected,null);
        projected.setStatus(selected.atDay(1).isAfter(current.getPayrollMonth()) ? "FUTURE" : "HISTORY");
        return projected;
    }

    @Override
    public PayrollService.Cycle cycle(Long id, YearMonth selected) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chi nhánh.");
        }
        var b = branches.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chi nhánh."));
        var p = resolve(b,selected);
        var zone = ZoneId.of(p.getTimezone());
        var range = new PayrollService.Period(p.getStartsAt().atZoneSameInstant(zone).toLocalDateTime(),
                p.getEndsAt().atZoneSameInstant(zone).toLocalDateTime());
        return new PayrollService.Cycle(id,b.getName(),YearMonth.from(p.getPayrollMonth()),range,p.getStatus(),
                b.getPayrollClosingDay(),b.getPayrollNextClosingDay()==null ? null : b.getPayrollNextClosingDay().intValue(),
                b.getPayrollChangeMonth());
    }
}
