package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateBatchForm;
import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyService;
import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyBonuses;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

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
    private final PayrollPeriodServiceImpl periods;
    private final PayrollLedger ledger;
    private final PayrollReviews reviews;
    private final PayrollDisbursementRepository disbursements;
    private final PayrollAdjustmentRepository adjustments;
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
        var cycle = periods.advance(branch);
        var day = completedAt.atZoneSameInstant(ZoneId.of(branch.getTimezone())).toLocalDate();
        boolean combo = Boolean.TRUE.equals(line.getService().getIsCombo());
        boolean whole = combo && parts.stream().map(d -> d.getBarber().getId()).distinct().count()==1;
        var visits = scheduleRepository.findByAppointmentServiceIdIn(List.of(lineId));
        var totals = policyRepository.stageCounts(branch.getId(),cycle.getStartsAt(),cycle.getEndsAt()).stream()
                .collect(Collectors.toMap(CommissionPolicyRepository.Stages::getBarberId,CommissionPolicyRepository.Stages::getCompleted));
        var ordered = parts.stream().sorted(Comparator.comparing(AppointmentDetail::getCompletedAt,
                Comparator.nullsFirst(Comparator.naturalOrder())).thenComparing(AppointmentDetail::getId)).toList();
        var remaining = parts.stream().collect(Collectors.groupingBy(p -> p.getBarber().getId(),Collectors.counting()));
        var amounts = visits.stream().filter(v -> !"CANCELLED".equals(v.getStatus()))
                .map(AppointmentSchedule::getCommissionBaseAmount).toList();
        boolean ready = amounts.stream().allMatch(Objects::nonNull);
        var denominator = ready ? amounts.stream().reduce(BigDecimal.ZERO,BigDecimal::add) : BigDecimal.ZERO;
        // A single combo credit requires one consistent rate across all its stages.
        var rates = ordered.stream().map(part -> findRate(part.getBarber().getId(),
                part.getAppointmentSchedule().getServiceStage().getId(),day)).toList();
        var firstRate = rates.getFirst();
        boolean consistent = firstRate != null && rates.stream().allMatch(r -> r != null && firstRate.compareTo(r)==0);
        for (int index = 0; index < ordered.size(); index++) {
            var part = ordered.get(index);
            var id = part.getBarber().getId();
            long count = totals.getOrDefault(id,0L) - remaining.merge(id,-1L,Long::sum);
            var credit = new BarberCommission();
            credit.setLine(line);
            credit.setDetail(part);
            credit.setBarber(part.getBarber());
            credit.setEarnedAt(completedAt);
            credit.setEarnedMonth(day.withDayOfMonth(1));
            credit.setPayrollPeriodId(cycle.getId());
            credit.setComboSnapshot(combo);
            var rate = whole && !consistent ? null : rates.get(index);
            credit.setBasePercent(rate);
            credit.setShiftPercent(policy.shiftBonus(branch.getId(),whole ? totals.getOrDefault(id,0L) : count));
            if (!reviews.enabled()) credit.setReviewBonusPercent(BigDecimal.ZERO);
            if (!whole) {
                if (visits.size()==1) credit.setAllocatedBaseAmount(line.getAgreedPrice());
                else if (ready && denominator.signum()>0) {
                    var base = part.getAppointmentSchedule().getCommissionBaseAmount();
                    var divisor = combo ? denominator : denominator.max(line.getAgreedPrice());
                    credit.setAllocatedBaseAmount(line.getAgreedPrice().multiply(base).divide(divisor,2,RoundingMode.DOWN));
                }
            }
            var extra = bonuses.map(b -> b.forBarber(id)).orElse(null);
            if (extra != null) {
                credit.setBadgePercent(extra.badge());
                credit.setLevelPercent(extra.level());
                if (rate != null && (whole || credit.getAllocatedBaseAmount()!=null)) {
                    credit.setCommissionPercent(CommissionPolicyService.total(rate,credit.getShiftPercent(),
                            extra.badge(),extra.level(),BigDecimal.ZERO));
                }
            }
            commissionRepository.save(credit);
        }
    }

    private BigDecimal findRate(Long barberId, Long stageId, LocalDate day) {
        return rateRepository.findFirstByBarberIdAndStageIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(barberId, stageId, day)
                .or(() -> rateRepository.findFirstByStageIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(stageId, day))
                .filter(rate -> rate.getEffectiveTo() == null || day.isBefore(rate.getEffectiveTo()))
                .map(BarberPayRate::getCommissionPercent).orElse(null);
    }

    @Override
    public List<Option> branchesFor(Long barberId) {
        var current = barberRepository.findBranchId(barberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy thợ."));
        var ids = new LinkedHashSet<Long>();
        ids.add(current);
        ids.addAll(commissionRepository.findCreditBranches(barberId));
        return ids.stream().map(id -> new Option(id, branchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chi nhánh."))
                .getName())).toList();
    }

    @Override
    @Transactional
    public Page month(YearMonth month, Long barberId) {
        if (barberId != null) return statement(branchesFor(barberId).getFirst().id(),month,barberId,null);
        var pages = branchRepository.findAll().stream().map(b -> statement(b.getId(),month,null,null)).toList();
        return new Page(pages.stream().flatMap(p -> p.barbers().stream()).toList(),
                pages.stream().flatMap(p -> p.totals().stream()).toList(),
                pages.stream().flatMap(p -> p.credits().stream()).toList(),List.of(),List.of(),null);
    }

    @Override
    @Transactional
    public Page statement(Long branchId, YearMonth month, Long barberId, Period period) {
        if (branchId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chi nhánh.");
        }
        var b = branchRepository.findById(branchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chi nhánh."));
        return ledger.report(b,periods.resolve(b,month),barberId,period,false).page();
    }

    @Override
    @Transactional
    public BigDecimal recordPayout(Long branchId, Long barberId, Long adminId, String reference, BigDecimal amount) {
        return pay(branchId,barberId,adminId,reference,amount,"CASH",null);
    }

    private Branch lock(Long branchId, Long barberId) {
        var b = branchRepository.findByIdForUpdate(branchId)
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy chi nhánh."));
        var barber = barberRepository.findByIdForUpdate(barberId)
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy thợ."));
        if (!branchId.equals(barber.getBranch().getId()) && !commissionRepository.findCreditBranches(barberId).contains(branchId))
            throw new CatalogValidationException("Thợ không có khoản lương tại chi nhánh này.");
        return b;
    }

    @Override
    @Transactional
    public BigDecimal pay(Long branchId, Long barberId, Long adminId, String reference, BigDecimal amount,
                          String method, YearMonth month) {
        if (amount != null && amount.stripTrailingZeros().scale() > 0) {
            throw new CatalogValidationException("Số tiền chi phải là số nguyên VNĐ, không có số lẻ.");
        }
        if (reference == null || reference.isBlank() || reference.length()>100)
            throw new CatalogValidationException("Nhập mã đối soát chi tiền, tối đa 100 ký tự.");
        if (!"CASH".equals(method) && !"TRANSFER".equals(method))
            throw new CatalogValidationException("Chọn phương thức chi hợp lệ.");
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale()>0 || amount.precision()-amount.scale()>18)
            throw new CatalogValidationException("Số tiền chi phải là số nguyên dương.");
        var branch = lock(branchId,barberId);
        var ref = reference.strip();
        var existing = disbursements.findByBranchIdAndBarberIdAndReference(branchId,barberId,ref);
        if (existing.isPresent()) {
            var d = existing.get();
            if (amount.compareTo(d.getAmount())!=0 || !method.equals(d.getMethod()) || !adminId.equals(d.getAdminId())
                    || adjustments.existsByPayrollDisbursementId(d.getId()))
                throw new CatalogValidationException("Mã đối soát đã được sử dụng.");
            return d.getAmount();
        }
        var report = ledger.report(branch,periods.resolve(branch,month),barberId,null,false);
        if (report.page().totals().isEmpty() || amount.compareTo(report.page().totals().getFirst().payable())>0)
            throw new CatalogValidationException("Số tiền vượt số dư hiện có. Hãy kiểm tra lại bảng kê.");
        var admin = adminRepository.findById(adminId).orElseThrow(() -> new CatalogValidationException("Không tìm thấy quản trị viên."));
        var now = OffsetDateTime.now(clock);
        var d = new PayrollDisbursement();
        d.setBranchId(branchId);
        d.setBarberId(barberId);
        d.setAdminId(adminId);
        d.setReference(ref);
        d.setAmount(amount);
        d.setMethod(method);
        d.setPaidAt(now);
        disbursements.save(d);
        var remaining = amount;
        for (var part : report.fifo()) {
            if (remaining.signum()==0) break;
            var allocation = remaining.min(part.amount());
            var payout = new BarberCommissionPayout();
            payout.setCommission(part.credit());
            payout.setPayrollDisbursementId(d.getId());
            payout.setAdmin(admin);
            payout.setAmount(allocation);
            payout.setReference(ref);
            payout.setPaidAt(now);
            payoutRepository.save(payout);
            remaining = remaining.subtract(allocation);
        }
        if (remaining.signum()!=0) throw new CatalogValidationException("Không phân bổ hết số tiền chi.");
        return amount;
    }

    @Override
    @Transactional
    public void reverse(Long branchId, Long barberId, Long payoutId, Long adminId, String reason) {
        if (reason == null || reason.isBlank() || reason.length()>500)
            throw new CatalogValidationException("Nhập lý do điều chỉnh, tối đa 500 ký tự.");
        var branch = lock(branchId,barberId);
        var cycle = periods.advance(branch);
        var d = disbursements.findById(payoutId)
                .filter(x -> branchId.equals(x.getBranchId()) && barberId.equals(x.getBarberId()))
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy giao dịch chi."));
        if (adjustments.existsByPayrollDisbursementId(payoutId))
            throw new CatalogValidationException("Đã điều chỉnh giao dịch này.");
        var portions = payoutRepository.findByPayrollDisbursementId(payoutId);
        if (portions.stream().map(BarberCommissionPayout::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add)
                .compareTo(d.getAmount())!=0) throw new CatalogValidationException("Chi tiết chi không khớp.");
        for (var p : portions) {
            var x = new PayrollAdjustment();
            x.setPayrollPeriodId(cycle.getId());
            x.setBarberId(barberId);
            x.setBarberCommissionId(p.getCommission().getId());
            x.setPayrollDisbursementId(payoutId);
            x.setAdminId(adminId);
            x.setKind("CORRECTION");
            x.setAmount(p.getAmount());
            x.setReason(reason.strip());
            x.setSourceKey("VOID-" + p.getId());
            x.setRecordedAt(OffsetDateTime.now(clock));
            adjustments.save(x);
        }
    }
}
