package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.PaymentAllocationDto;
import com.BarbershopAppointmentBooking.mvc.dto.PaymentDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentAllocationLineForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentCollectionForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentRefundForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.PaymentViews;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.BookingHold;
import com.BarbershopAppointmentBooking.mvc.entity.Payment;
import com.BarbershopAppointmentBooking.mvc.entity.PaymentAllocation;
import com.BarbershopAppointmentBooking.mvc.entity.PaymentAllocationId;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BookingHoldRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentAllocationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentRepository;
import com.BarbershopAppointmentBooking.mvc.service.PaymentService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentServiceImpl implements PaymentService {
    private static final String COLLECTION = "COLLECTION";
    private static final String REFUND = "REFUND";
    private static final String SUCCEEDED = "SUCCEEDED";
    private static final String CANCELLED = "CANCELLED";
    private static final String WAITING = "WAITING";
    private static final String PAID = "PAID";
    private static final String EXPIRED = "EXPIRED";
    private static final String COMPLETED = "COMPLETED";
    private static final String PENDING = "PENDING";
    private static final String CONFIRMED = "CONFIRMED";
    private static final String CHECKED_IN = "CHECKED_IN";
    private static final String IN_PROGRESS = "IN_PROGRESS";
    private static final String NO_SHOW = "NO_SHOW";
    private static final String REJECTED = "REJECTED";
    private static final Set<String> INCOMPLETE_COLLECTIBLE_STATUSES =
            Set.of(PENDING, CONFIRMED, CHECKED_IN, IN_PROGRESS);
    private static final String IDEMPOTENCY_CONFLICT_MSG = "Khóa idempotency đã được dùng cho giao dịch khác.";
    private static final Set<String> ALLOWED_METHODS = Set.of("CASH", "BANK_TRANSFER", "CARD", "EWALLET");
    private static final BigDecimal MAX_MONEY = new BigDecimal("999999999999.99");

    private final PaymentRepository paymentRepository;
    private final PaymentAllocationRepository paymentAllocationRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentServiceRepository appointmentServiceRepository;
    private final BookingHoldRepository bookingHoldRepository;
    private final BranchRepository branchRepository;
    private final ScheduleService scheduleService;
    private final EntityManager entityManager;
    private final Clock clock;

    @Override
    public PaymentViews.AdminPageData getPaymentsPage(Long selectedAppointmentId,
                                                      String typeFilter,
                                                      String statusFilter,
                                                      String methodFilter,
                                                      String keyword) {
        List<Appointment> appointments = appointmentRepository.findAllByOrderByCreatedAtDesc();
        List<Long> appointmentIds = appointments.stream().map(Appointment::getId).toList();

        Map<Long, BigDecimal> agreedTotalByAppt = loadAgreedTotalsByAppointments(appointmentIds);
        Map<Long, BigDecimal> netPaidByAppt = loadNetPaidByAppointments(appointmentIds);
        Map<Long, BookingHold> holdByAppt = appointmentIds.isEmpty()
                ? Map.of()
                : bookingHoldRepository.findByAppointmentIdIn(appointmentIds).stream()
                        .collect(Collectors.toMap(h -> h.getAppointment().getId(), Function.identity(), (a, b) -> a));

        List<PaymentViews.AppointmentOption> options = appointments.stream()
                .map(appt -> {
                    BigDecimal agreed = agreedTotalByAppt.getOrDefault(appt.getId(), BigDecimal.ZERO);
                    BigDecimal netPaid = netPaidByAppt.getOrDefault(appt.getId(), BigDecimal.ZERO);
                    BigDecimal remaining = agreed.subtract(netPaid).max(BigDecimal.ZERO);
                    BookingHold hold = holdByAppt.get(appt.getId());
                    return new PaymentViews.AppointmentOption(
                            appt.getId(),
                            appt.getAppointmentCode(),
                            appt.getContactName(),
                            appt.getContactPhone(),
                            appt.getBranch().getName(),
                            appt.getStatus(),
                            agreed,
                            netPaid,
                            remaining,
                            hold != null ? hold.getStatus() : null
                    );
                })
                .toList();

        PaymentViews.AppointmentSummary selectedSummary = selectedAppointmentId == null
                ? null
                : getAppointmentSummary(selectedAppointmentId);

        List<Payment> allPayments = paymentRepository.findAllWithDetailsOrderByCreatedAtDesc();
        List<Long> paymentIds = allPayments.stream().map(Payment::getId).toList();
        List<PaymentAllocation> allAllocations = paymentIds.isEmpty()
                ? List.of()
                : paymentAllocationRepository.findByPaymentIdIn(paymentIds);

        Map<Long, List<PaymentAllocation>> allocsByPayment = allAllocations.stream()
                .collect(Collectors.groupingBy(pa -> pa.getPayment().getId()));

        Map<Long, BigDecimal> refundedByOriginalId = new HashMap<>();
        Map<Long, Map<Long, BigDecimal>> refundedByOrigAndLine = new HashMap<>();
        Map<Long, Map<Long, BigDecimal>> lineNetPaidByAppt = new HashMap<>();

        for (Payment p : allPayments) {
            if (!SUCCEEDED.equalsIgnoreCase(p.getStatus())) {
                continue;
            }
            Long apptId = p.getAppointment().getId();
            Map<Long, BigDecimal> apptLineMap = lineNetPaidByAppt.computeIfAbsent(apptId, ignored -> new HashMap<>());
            List<PaymentAllocation> pAllocs = allocsByPayment.getOrDefault(p.getId(), List.of());

            if (COLLECTION.equalsIgnoreCase(p.getType())) {
                for (PaymentAllocation pa : pAllocs) {
                    apptLineMap.merge(pa.getAppointmentService().getId(), pa.getAmount(), BigDecimal::add);
                }
            } else if (REFUND.equalsIgnoreCase(p.getType())) {
                for (PaymentAllocation pa : pAllocs) {
                    apptLineMap.merge(pa.getAppointmentService().getId(), pa.getAmount().negate(), BigDecimal::add);
                }
                if (p.getOriginalPayment() != null) {
                    Long origId = p.getOriginalPayment().getId();
                    refundedByOriginalId.merge(origId, p.getAmount(), BigDecimal::add);
                    Map<Long, BigDecimal> origLineRefunds = refundedByOrigAndLine.computeIfAbsent(origId, ignored -> new HashMap<>());
                    for (PaymentAllocation pa : pAllocs) {
                        origLineRefunds.merge(pa.getAppointmentService().getId(), pa.getAmount(), BigDecimal::add);
                    }
                }
            }
        }

        String normType = normalizeFilter(typeFilter);
        String normStatus = normalizeFilter(statusFilter);
        String normMethod = normalizeFilter(methodFilter);
        String normKeyword = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);

        List<PaymentViews.PaymentRow> rows = new ArrayList<>();
        BigDecimal totalCollected = BigDecimal.ZERO;
        BigDecimal totalRefunded = BigDecimal.ZERO;

        for (Payment p : allPayments) {
            if (!matchesFilter(p, normType, normStatus, normMethod, normKeyword)) {
                continue;
            }
            if (SUCCEEDED.equalsIgnoreCase(p.getStatus())) {
                if (COLLECTION.equalsIgnoreCase(p.getType())) {
                    totalCollected = totalCollected.add(p.getAmount());
                } else if (REFUND.equalsIgnoreCase(p.getType())) {
                    totalRefunded = totalRefunded.add(p.getAmount());
                }
            }
            rows.add(toPaymentRow(
                    p,
                    allocsByPayment.getOrDefault(p.getId(), List.of()),
                    refundedByOriginalId,
                    refundedByOrigAndLine,
                    lineNetPaidByAppt
            ));
        }

        return new PaymentViews.AdminPageData(
                options,
                selectedSummary,
                rows,
                totalCollected,
                totalRefunded,
                totalCollected.subtract(totalRefunded)
        );
    }

    @Override
    public PaymentViews.AppointmentSummary getAppointmentSummary(Long appointmentId) {
        if (appointmentId == null) {
            throw new Tv5ValidationException("Vui lòng chọn lịch hẹn.");
        }
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy lịch hẹn #" + appointmentId + "."));

        List<AppointmentService> lines = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointmentId);
        Map<Long, BigDecimal> lineNetPaid = loadLineNetPaid(appointmentId);
        BigDecimal collected = BigDecimal.ZERO;
        BigDecimal refunded = BigDecimal.ZERO;
        for (var payment : paymentRepository.findByAppointmentIdInAndStatus(List.of(appointmentId), SUCCEEDED)) {
            if (COLLECTION.equals(payment.getType())) collected = collected.add(payment.getAmount());
            if (REFUND.equals(payment.getType())) refunded = refunded.add(payment.getAmount());
        }
        BigDecimal apptNetPaid = collected.subtract(refunded);

        BigDecimal agreedTotal = BigDecimal.ZERO;
        List<PaymentViews.ServiceLineSummary> lineSummaries = new ArrayList<>();
        for (AppointmentService line : lines) {
            boolean cancelled = CANCELLED.equalsIgnoreCase(line.getStatus());
            if (!cancelled) {
                agreedTotal = agreedTotal.add(line.getAgreedPrice());
            }
            BigDecimal paid = lineNetPaid.getOrDefault(line.getId(), BigDecimal.ZERO);
            BigDecimal remaining = cancelled
                    ? BigDecimal.ZERO
                    : line.getAgreedPrice().subtract(paid).max(BigDecimal.ZERO);
            lineSummaries.add(new PaymentViews.ServiceLineSummary(
                    line.getId(),
                    line.getLineNo(),
                    line.getServiceNameSnapshot(),
                    line.getStatus(),
                    line.getAgreedPrice(),
                    paid,
                    remaining
            ));
        }

        BigDecimal apptRemaining = lineSummaries.stream().map(PaymentViews.ServiceLineSummary::remaining)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BookingHold hold = bookingHoldRepository.findByAppointmentId(appointmentId).orElse(null);
        PaymentViews.HoldInfo holdInfo = hold == null
                ? null
                : new PaymentViews.HoldInfo(
                        hold.getId(),
                        hold.getStatus(),
                        hold.getRequiredAmount(),
                        hold.getExpiresAt(),
                        hold.getResolvedAt()
                );
        CollectionEligibility eligibility = evaluateCollectionEligibility(
                appointment, lines, lineNetPaid, hold, OffsetDateTime.now(clock));

        return new PaymentViews.AppointmentSummary(
                appointment.getId(),
                appointment.getAppointmentCode(),
                appointment.getStatus(),
                appointment.getBranch().getName(),
                appointment.getContactName(),
                appointment.getContactPhone(),
                agreedTotal,
                collected,
                refunded,
                apptNetPaid,
                apptRemaining,
                holdInfo,
                lineSummaries,
                eligibility.canCollect(),
                eligibility.depositOnly(),
                eligibility.collectibleAmount(),
                eligibility.blockedReason()
        );
    }

    @Override
    @Transactional
    public PaymentViews.RecordedResult recordCollection(PaymentCollectionForm form) {
        if (form == null || form.getAppointmentId() == null) {
            throw new Tv5ValidationException("Vui lòng chọn lịch hẹn cần thu tiền.");
        }
        String method = validateMethod(form.getMethod());
        BigDecimal amount = validatePositiveMoney(form.getAmount(), "Số tiền thanh toán");
        String idempotencyKey = validateIdempotencyKey(form.getIdempotencyKey());
        String txRef = normalizeTxRef(form.getTransactionReference());

        Appointment appointment = appointmentRepository.findById(form.getAppointmentId())
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy lịch hẹn #" + form.getAppointmentId() + "."));

        branchRepository.findByIdForUpdate(appointment.getBranch().getId())
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy chi nhánh của lịch hẹn."));
        entityManager.flush();
        entityManager.refresh(appointment);

        List<AppointmentService> lines = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointment.getId());
        Map<Long, AppointmentService> lineMap = lines.stream()
                .collect(Collectors.toMap(AppointmentService::getId, Function.identity()));
        List<PaymentAllocationLineForm> activeInputs = extractActiveAllocations(form.getAllocations());

        Optional<Payment> existingOpt = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            return handleCollectionReplay(existingOpt.get(), appointment, method, amount, lines, activeInputs);
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        BookingHold holdBefore = bookingHoldRepository.findByAppointmentId(appointment.getId()).orElse(null);
        String holdStatusBefore = holdBefore != null ? holdBefore.getStatus() : null;
        Map<Long, BigDecimal> lineNetPaid = loadLineNetPaid(appointment.getId());
        CollectionEligibility eligibility = evaluateCollectionEligibility(appointment, lines, lineNetPaid, holdBefore, now);
        if (!eligibility.canCollect()) {
            throw new Tv5ValidationException(eligibility.blockedReason() != null
                    ? eligibility.blockedReason()
                    : "Số tiền thanh toán vượt quá số dư còn phải thu của lịch hẹn.");
        }
        if (amount.compareTo(eligibility.collectibleAmount()) > 0) {
            if (eligibility.depositOnly()) {
                throw new Tv5ValidationException(
                        "Lịch hẹn chưa hoàn thành, hiện chỉ được thu tối đa tiền cọc giữ chỗ còn lại ("
                                + formatVnd(eligibility.collectibleAmount()) + ").");
            }
            throw new Tv5ValidationException("Số tiền thanh toán vượt quá số dư còn phải thu của lịch hẹn.");
        }

        Map<Long, BigDecimal> allocationsMap = activeInputs.isEmpty()
                ? greedyAllocateCollection(lines, lineNetPaid, amount, eligibility.completedLinesOnly())
                : validateExplicitCollectionAllocations(
                        activeInputs, lineMap, lineNetPaid, amount, eligibility.completedLinesOnly());

        Payment payment = new Payment();
        payment.setAppointment(appointment);
        payment.setOriginalPayment(null);
        payment.setAmount(amount);
        payment.setMethod(method);
        payment.setType(COLLECTION);
        payment.setStatus(SUCCEEDED);
        payment.setTransactionReference(txRef);
        payment.setIdempotencyKey(idempotencyKey);
        payment.setPaidAt(now);
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);

        Payment savedPayment = paymentRepository.saveAndFlush(payment);
        List<PaymentAllocation> savedAllocations = saveAllocations(savedPayment, allocationsMap, lineMap);

        try {
            scheduleService.paymentRecorded(appointment.getId());
        } catch (ScheduleException ex) {
            throw new Tv5ValidationException(ex.getMessage(), ex);
        }
        entityManager.flush();

        Optional<BookingHold> holdAfterOpt = bookingHoldRepository.findByAppointmentId(appointment.getId());
        String holdStatusAfter = holdAfterOpt.map(BookingHold::getStatus).orElse(null);
        boolean holdConfirmedNow = WAITING.equalsIgnoreCase(holdStatusBefore) && PAID.equalsIgnoreCase(holdStatusAfter);
        String latestApptStatus = appointmentRepository.findById(appointment.getId())
                .map(Appointment::getStatus)
                .orElse(appointment.getStatus());

        return new PaymentViews.RecordedResult(
                PaymentDto.convertToDto(savedPayment),
                savedAllocations.stream().map(PaymentAllocationDto::convertToDto).toList(),
                false,
                holdConfirmedNow,
                holdStatusAfter,
                latestApptStatus
        );
    }

    @Override
    @Transactional
    public PaymentViews.RecordedResult recordRefund(Long originalPaymentId, PaymentRefundForm form) {
        if (originalPaymentId == null || form == null) {
            throw new Tv5ValidationException("Thiếu thông tin hoàn tiền.");
        }
        String method = validateMethod(form.getMethod());
        BigDecimal amount = validatePositiveMoney(form.getAmount(), "Số tiền hoàn");
        String idempotencyKey = validateIdempotencyKey(form.getIdempotencyKey());
        String txRef = normalizeTxRef(form.getTransactionReference());

        Payment original = paymentRepository.findById(originalPaymentId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy giao dịch thu gốc #" + originalPaymentId + "."));
        Appointment appointment = original.getAppointment();

        branchRepository.findByIdForUpdate(appointment.getBranch().getId())
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy chi nhánh của giao dịch."));
        entityManager.flush();
        entityManager.refresh(original);
        entityManager.refresh(appointment);

        List<PaymentAllocation> origAllocs = paymentAllocationRepository
                .findByPaymentIdOrderByAppointmentServiceLineNoAsc(original.getId());
        Map<Long, AppointmentService> origLineMap = origAllocs.stream()
                .collect(Collectors.toMap(pa -> pa.getAppointmentService().getId(), PaymentAllocation::getAppointmentService));
        List<PaymentAllocationLineForm> activeInputs = extractActiveAllocations(form.getAllocations());

        Optional<Payment> existingOpt = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            return handleRefundReplay(existingOpt.get(), original, appointment, method, amount, origAllocs, activeInputs);
        }

        if (!COLLECTION.equalsIgnoreCase(original.getType()) || !SUCCEEDED.equalsIgnoreCase(original.getStatus())) {
            throw new Tv5ValidationException("Chỉ có thể hoàn tiền cho giao dịch thu tiền đã thành công.");
        }
        if (origAllocs.isEmpty()) {
            throw new Tv5ValidationException("Giao dịch thu gốc không có chi tiết phân bổ dịch vụ để hoàn tiền.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        requireDepositRetained(appointment, original, amount, now);
        BigDecimal alreadyRefundedTotal = nvl(paymentRepository.sumSucceededRefundsForOriginal(original.getId()));
        BigDecimal remainingOriginal = original.getAmount().subtract(alreadyRefundedTotal);
        if (amount.compareTo(remainingOriginal) > 0) {
            throw new Tv5ValidationException("Số tiền hoàn vượt quá số dư còn có thể hoàn của giao dịch gốc.");
        }

        Map<Long, BigDecimal> priorOrigLineRefunds = loadOrigLineRefunds(original.getId());
        Map<Long, BigDecimal> lineNetPaid = loadLineNetPaid(appointment.getId());
        if (CANCELLED.equals(appointment.getStatus())) {
            lineNetPaid = cancellationRefundable(origAllocs, lineNetPaid);
        }

        Map<Long, BigDecimal> refundAllocations = activeInputs.isEmpty()
                ? greedyAllocateRefund(origAllocs, priorOrigLineRefunds, lineNetPaid, amount)
                : validateExplicitRefundAllocations(activeInputs, origAllocs, priorOrigLineRefunds, lineNetPaid, amount);

        Payment refund = new Payment();
        refund.setAppointment(appointment);
        refund.setOriginalPayment(original);
        refund.setAmount(amount);
        refund.setMethod(method);
        refund.setType(REFUND);
        refund.setStatus(SUCCEEDED);
        refund.setTransactionReference(txRef);
        refund.setIdempotencyKey(idempotencyKey);
        refund.setPaidAt(now);
        refund.setCreatedAt(now);
        refund.setUpdatedAt(now);

        Payment savedRefund = paymentRepository.saveAndFlush(refund);
        List<PaymentAllocation> savedAllocations = saveAllocations(savedRefund, refundAllocations, origLineMap);

        String holdStatus = bookingHoldRepository.findByAppointmentId(appointment.getId())
                .map(BookingHold::getStatus)
                .orElse(null);

        return new PaymentViews.RecordedResult(
                PaymentDto.convertToDto(savedRefund),
                savedAllocations.stream().map(PaymentAllocationDto::convertToDto).toList(),
                false,
                false,
                holdStatus,
                appointment.getStatus()
        );
    }

    private void requireDepositRetained(Appointment appointment, Payment original, BigDecimal refund, OffsetDateTime now) {
        if (!List.of("PENDING", "CONFIRMED", "CHECKED_IN", "IN_PROGRESS").contains(appointment.getStatus())) return;
        var hold = bookingHoldRepository.findByAppointmentId(appointment.getId()).orElse(null);
        if (hold == null || !List.of(WAITING, PAID).contains(hold.getStatus())) return;
        var collections = paymentRepository.findOnTimeCollections(appointment.getId(), hold.getCreatedAt(),
                hold.getExpiresAt(), now);
        if (collections.stream().anyMatch(payment -> payment.getId().equals(original.getId()))
                && paymentRepository.netCollected(collections, now).subtract(refund).compareTo(hold.getRequiredAmount()) < 0) {
            throw new Tv5ValidationException("Chỉ được hoàn phần tiền cọc sau khi hủy lịch.");
        }
    }

    private PaymentViews.RecordedResult handleCollectionReplay(Payment existing,
                                                              Appointment appointment,
                                                              String method,
                                                              BigDecimal amount,
                                                              List<AppointmentService> lines,
                                                              List<PaymentAllocationLineForm> activeInputs) {
        if (!existing.getAppointment().getId().equals(appointment.getId())
                || !COLLECTION.equalsIgnoreCase(existing.getType())
                || existing.getAmount().compareTo(amount) != 0
                || !method.equalsIgnoreCase(existing.getMethod())) {
            throw new Tv5ValidationException(IDEMPOTENCY_CONFLICT_MSG);
        }
        List<PaymentAllocation> existingAllocs = paymentAllocationRepository
                .findByPaymentIdOrderByAppointmentServiceLineNoAsc(existing.getId());
        Map<Long, BigDecimal> existingAllocMap = toAllocationMap(existingAllocs);

        Map<Long, BigDecimal> requestedAllocMap;
        if (activeInputs.isEmpty()) {
            Map<Long, BigDecimal> preExistingNetPaid = computeLineNetPaidBefore(appointment.getId(), existing.getId());
            requestedAllocMap = greedyAllocateCollection(
                    lines, preExistingNetPaid, amount, CANCELLED.equalsIgnoreCase(appointment.getStatus()));
        } else {
            requestedAllocMap = parseAllocationInputs(activeInputs);
        }
        if (!sameAllocations(existingAllocMap, requestedAllocMap)) {
            throw new Tv5ValidationException(IDEMPOTENCY_CONFLICT_MSG);
        }

        String holdStatus = bookingHoldRepository.findByAppointmentId(appointment.getId())
                .map(BookingHold::getStatus)
                .orElse(null);
        return new PaymentViews.RecordedResult(
                PaymentDto.convertToDto(existing),
                existingAllocs.stream().map(PaymentAllocationDto::convertToDto).toList(),
                true,
                false,
                holdStatus,
                appointment.getStatus()
        );
    }

    private PaymentViews.RecordedResult handleRefundReplay(Payment existing,
                                                          Payment original,
                                                          Appointment appointment,
                                                          String method,
                                                          BigDecimal amount,
                                                          List<PaymentAllocation> origAllocs,
                                                          List<PaymentAllocationLineForm> activeInputs) {
        if (!existing.getAppointment().getId().equals(appointment.getId())
                || !REFUND.equalsIgnoreCase(existing.getType())
                || existing.getOriginalPayment() == null
                || !existing.getOriginalPayment().getId().equals(original.getId())
                || existing.getAmount().compareTo(amount) != 0
                || !method.equalsIgnoreCase(existing.getMethod())) {
            throw new Tv5ValidationException(IDEMPOTENCY_CONFLICT_MSG);
        }
        List<PaymentAllocation> existingAllocs = paymentAllocationRepository
                .findByPaymentIdOrderByAppointmentServiceLineNoAsc(existing.getId());
        Map<Long, BigDecimal> existingAllocMap = toAllocationMap(existingAllocs);

        Map<Long, BigDecimal> requestedAllocMap;
        if (activeInputs.isEmpty() && CANCELLED.equals(appointment.getStatus())) {
            // Cancellation can change the refundable amounts since the original request.
            requestedAllocMap = existingAllocMap;
        } else if (activeInputs.isEmpty()) {
            Map<Long, BigDecimal> preLineNetPaid = computeLineNetPaidBefore(appointment.getId(), existing.getId());
            Map<Long, BigDecimal> preOrigLineRefunds = computeOrigLineRefundsBefore(appointment.getId(), original.getId(), existing.getId());
            requestedAllocMap = greedyAllocateRefund(origAllocs, preOrigLineRefunds, preLineNetPaid, amount);
        } else {
            requestedAllocMap = parseAllocationInputs(activeInputs);
        }
        if (!sameAllocations(existingAllocMap, requestedAllocMap)) {
            throw new Tv5ValidationException(IDEMPOTENCY_CONFLICT_MSG);
        }

        String holdStatus = bookingHoldRepository.findByAppointmentId(appointment.getId())
                .map(BookingHold::getStatus)
                .orElse(null);
        return new PaymentViews.RecordedResult(
                PaymentDto.convertToDto(existing),
                existingAllocs.stream().map(PaymentAllocationDto::convertToDto).toList(),
                true,
                false,
                holdStatus,
                appointment.getStatus()
        );
    }

    private record CollectionEligibility(
            boolean canCollect,
            boolean depositOnly,
            boolean completedLinesOnly,
            BigDecimal collectibleAmount,
            String blockedReason
    ) {}

    private CollectionEligibility evaluateCollectionEligibility(Appointment appointment,
                                                                  List<AppointmentService> lines,
                                                                  Map<Long, BigDecimal> lineNetPaid,
                                                                  BookingHold hold,
                                                                  OffsetDateTime now) {
        if (lines.isEmpty()) {
            return new CollectionEligibility(false, false, false, BigDecimal.ZERO,
                    "Lịch hẹn chưa có dịch vụ nào để phân bổ thanh toán.");
        }
        String status = appointment.getStatus() == null ? "" : appointment.getStatus().trim().toUpperCase(Locale.ROOT);
        BigDecimal invoiceRemaining = BigDecimal.ZERO;
        BigDecimal completedLinesRemaining = BigDecimal.ZERO;
        boolean hasQualifiedCompletedLine = false;
        for (AppointmentService line : lines) {
            if (CANCELLED.equalsIgnoreCase(line.getStatus())) {
                continue;
            }
            BigDecimal paid = lineNetPaid.getOrDefault(line.getId(), BigDecimal.ZERO);
            BigDecimal remaining = line.getAgreedPrice().subtract(paid).max(BigDecimal.ZERO);
            invoiceRemaining = invoiceRemaining.add(remaining);
            if (COMPLETED.equalsIgnoreCase(line.getStatus()) && line.getAgreedPrice().signum() > 0) {
                hasQualifiedCompletedLine = true;
                completedLinesRemaining = completedLinesRemaining.add(remaining);
            }
        }

        if (CANCELLED.equals(status)) {
            if (!hasQualifiedCompletedLine) {
                return new CollectionEligibility(false, false, true, BigDecimal.ZERO,
                        "Không thể ghi nhận thanh toán cho lịch hẹn đã hủy.");
            }
            if (hold != null) {
                if (EXPIRED.equalsIgnoreCase(hold.getStatus())) {
                    return new CollectionEligibility(false, false, true, BigDecimal.ZERO,
                            "Giữ chỗ đặt lịch đã hết hạn, không thể ghi nhận thanh toán.");
                }
                if (WAITING.equalsIgnoreCase(hold.getStatus()) && !now.isBefore(hold.getExpiresAt())) {
                    return new CollectionEligibility(false, false, true, BigDecimal.ZERO,
                            "Giữ chỗ đặt lịch đã quá hạn thanh toán.");
                }
            }
            if (completedLinesRemaining.signum() <= 0) {
                return new CollectionEligibility(false, false, true, BigDecimal.ZERO, null);
            }
            return new CollectionEligibility(true, false, true, completedLinesRemaining, null);
        }

        if (NO_SHOW.equals(status)) {
            return new CollectionEligibility(false, false, false, BigDecimal.ZERO,
                    "Không thể thu tiền cho lịch hẹn khách vắng mặt (NO_SHOW).");
        }
        if (REJECTED.equals(status)) {
            return new CollectionEligibility(false, false, false, BigDecimal.ZERO,
                    "Không thể thu tiền cho lịch hẹn đã bị từ chối.");
        }

        if (hold != null) {
            if (EXPIRED.equalsIgnoreCase(hold.getStatus())) {
                return new CollectionEligibility(false, false, false, BigDecimal.ZERO,
                        "Giữ chỗ đặt lịch đã hết hạn, không thể ghi nhận thanh toán.");
            }
            if (WAITING.equalsIgnoreCase(hold.getStatus()) && !now.isBefore(hold.getExpiresAt())) {
                return new CollectionEligibility(false, false, false, BigDecimal.ZERO,
                        "Giữ chỗ đặt lịch đã quá hạn thanh toán.");
            }
        }

        if (COMPLETED.equals(status)) {
            if (invoiceRemaining.signum() <= 0) {
                return new CollectionEligibility(false, false, false, BigDecimal.ZERO, null);
            }
            return new CollectionEligibility(true, false, false, invoiceRemaining, null);
        }

        if (!INCOMPLETE_COLLECTIBLE_STATUSES.contains(status)) {
            return new CollectionEligibility(false, false, false, BigDecimal.ZERO,
                    "Trạng thái lịch hẹn (" + status + ") hiện không cho phép thu tiền.");
        }

        if (invoiceRemaining.signum() <= 0) {
            return new CollectionEligibility(false, false, false, BigDecimal.ZERO, null);
        }

        if (hold == null || !WAITING.equalsIgnoreCase(hold.getStatus())) {
            String msg = hold != null && PAID.equalsIgnoreCase(hold.getStatus())
                    ? "Đã thu đủ tiền cọc giữ chỗ. Phần còn lại chỉ được thu sau khi lịch hẹn hoàn thành (COMPLETED)."
                    : "Chưa thể thu tiền khi lịch hẹn chưa hoàn thành (COMPLETED).";
            return new CollectionEligibility(false, false, false, BigDecimal.ZERO, msg);
        }

        var onTimeCollections = paymentRepository.findOnTimeCollections(
                appointment.getId(), hold.getCreatedAt(), hold.getExpiresAt(), now);
        BigDecimal onTimeNet = paymentRepository.netCollected(onTimeCollections, now);
        BigDecimal holdRemaining = hold.getRequiredAmount().subtract(onTimeNet).max(BigDecimal.ZERO);
        BigDecimal depositCap = holdRemaining.min(invoiceRemaining);
        if (depositCap.signum() <= 0) {
            return new CollectionEligibility(false, false, false, BigDecimal.ZERO,
                    "Đã thu đủ tiền cọc giữ chỗ. Phần còn lại chỉ được thu sau khi lịch hẹn hoàn thành (COMPLETED).");
        }
        return new CollectionEligibility(true, true, false, depositCap, null);
    }

    private String formatVnd(BigDecimal amount) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        format.setMaximumFractionDigits(2);
        return format.format(amount) + " VNĐ";
    }

    private Map<Long, BigDecimal> greedyAllocateCollection(List<AppointmentService> lines,
                                                         Map<Long, BigDecimal> lineNetPaid,
                                                         BigDecimal targetAmount,
                                                         boolean completedLinesOnly) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal remaining = targetAmount;
        for (AppointmentService line : lines) {
            if (CANCELLED.equalsIgnoreCase(line.getStatus())) {
                continue;
            }
            if (completedLinesOnly && !COMPLETED.equalsIgnoreCase(line.getStatus())) {
                continue;
            }
            BigDecimal paid = lineNetPaid.getOrDefault(line.getId(), BigDecimal.ZERO);
            BigDecimal lineRemaining = line.getAgreedPrice().subtract(paid);
            if (lineRemaining.signum() > 0) {
                BigDecimal alloc = remaining.min(lineRemaining).setScale(2, RoundingMode.UNNECESSARY);
                if (alloc.signum() > 0) {
                    result.put(line.getId(), alloc);
                    remaining = remaining.subtract(alloc);
                }
                if (remaining.signum() == 0) {
                    break;
                }
            }
        }
        if (remaining.signum() > 0) {
            throw new Tv5ValidationException("Số tiền thanh toán vượt quá số dư còn phải thu của lịch hẹn.");
        }
        return result;
    }

    private Map<Long, BigDecimal> validateExplicitCollectionAllocations(List<PaymentAllocationLineForm> inputs,
                                                                        Map<Long, AppointmentService> lineMap,
                                                                        Map<Long, BigDecimal> lineNetPaid,
                                                                        BigDecimal expectedAmount,
                                                                        boolean completedLinesOnly) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (PaymentAllocationLineForm input : inputs) {
            Long lineId = input.getAppointmentServiceId();
            if (lineId == null) {
                throw new Tv5ValidationException("Thiếu mã dịch vụ cần phân bổ.");
            }
            AppointmentService line = lineMap.get(lineId);
            if (line == null) {
                throw new Tv5ValidationException("Dòng dịch vụ #" + lineId + " không thuộc lịch hẹn này.");
            }
            if (CANCELLED.equalsIgnoreCase(line.getStatus())) {
                throw new Tv5ValidationException("Không thể phân bổ thanh toán cho dịch vụ đã hủy.");
            }
            if (completedLinesOnly && !COMPLETED.equalsIgnoreCase(line.getStatus())) {
                throw new Tv5ValidationException("Lịch hẹn đã hủy chỉ được thu tiền cho dịch vụ đã hoàn thành.");
            }
            BigDecimal alloc = validatePositiveMoney(input.getAmount(), "Số tiền phân bổ");
            if (result.containsKey(lineId)) {
                throw new Tv5ValidationException("Không được trùng dòng dịch vụ trong cùng giao dịch phân bổ.");
            }
            BigDecimal paid = lineNetPaid.getOrDefault(lineId, BigDecimal.ZERO);
            BigDecimal lineRemaining = line.getAgreedPrice().subtract(paid);
            if (alloc.compareTo(lineRemaining) > 0) {
                throw new Tv5ValidationException("Số tiền phân bổ cho '" + line.getServiceNameSnapshot()
                        + "' vượt quá số tiền còn lại.");
            }
            result.put(lineId, alloc);
            sum = sum.add(alloc);
        }
        if (sum.compareTo(expectedAmount) != 0) {
            throw new Tv5ValidationException("Tổng tiền phân bổ (" + sum + ") phải bằng số tiền thanh toán (" + expectedAmount + ").");
        }
        return result;
    }

    private Map<Long, BigDecimal> greedyAllocateRefund(List<PaymentAllocation> origAllocs,
                                                     Map<Long, BigDecimal> priorOrigLineRefunds,
                                                     Map<Long, BigDecimal> lineNetPaid,
                                                     BigDecimal targetRefund) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal remaining = targetRefund;
        for (PaymentAllocation oa : origAllocs) {
            Long lineId = oa.getAppointmentService().getId();
            BigDecimal origRemaining = oa.getAmount().subtract(priorOrigLineRefunds.getOrDefault(lineId, BigDecimal.ZERO));
            BigDecimal currentPaid = lineNetPaid.getOrDefault(lineId, BigDecimal.ZERO);
            BigDecimal lineCap = origRemaining.min(currentPaid).max(BigDecimal.ZERO);
            if (lineCap.signum() > 0) {
                BigDecimal alloc = remaining.min(lineCap).setScale(2, RoundingMode.UNNECESSARY);
                if (alloc.signum() > 0) {
                    result.put(lineId, alloc);
                    remaining = remaining.subtract(alloc);
                }
                if (remaining.signum() == 0) {
                    break;
                }
            }
        }
        if (remaining.signum() > 0) {
            throw new Tv5ValidationException("Số tiền hoàn vượt quá số dư còn có thể hoàn trên từng dịch vụ.");
        }
        return result;
    }

    private Map<Long, BigDecimal> cancellationRefundable(List<PaymentAllocation> allocations, Map<Long, BigDecimal> paid) {
        return allocations.stream().map(PaymentAllocation::getAppointmentService)
                .collect(Collectors.toMap(AppointmentService::getId,
                        line -> cancellationRefundable(line, paid)));
    }

    private BigDecimal cancellationRefundable(AppointmentService line, Map<Long, BigDecimal> paid) {
        BigDecimal charge = CANCELLED.equals(line.getStatus()) ? BigDecimal.ZERO : line.getAgreedPrice();
        return paid.getOrDefault(line.getId(), BigDecimal.ZERO).subtract(charge).max(BigDecimal.ZERO);
    }

    private Map<Long, BigDecimal> validateExplicitRefundAllocations(List<PaymentAllocationLineForm> inputs,
                                                                    List<PaymentAllocation> origAllocs,
                                                                    Map<Long, BigDecimal> priorOrigLineRefunds,
                                                                    Map<Long, BigDecimal> lineNetPaid,
                                                                    BigDecimal expectedAmount) {
        Map<Long, PaymentAllocation> origByLine = origAllocs.stream()
                .collect(Collectors.toMap(pa -> pa.getAppointmentService().getId(), Function.identity()));
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal sum = BigDecimal.ZERO;

        for (PaymentAllocationLineForm input : inputs) {
            Long lineId = input.getAppointmentServiceId();
            if (lineId == null) {
                throw new Tv5ValidationException("Thiếu mã dịch vụ cần hoàn tiền.");
            }
            PaymentAllocation origAlloc = origByLine.get(lineId);
            if (origAlloc == null) {
                throw new Tv5ValidationException("Dịch vụ #" + lineId + " không nằm trong giao dịch thu gốc.");
            }
            BigDecimal alloc = validatePositiveMoney(input.getAmount(), "Số tiền hoàn phân bổ");
            if (result.containsKey(lineId)) {
                throw new Tv5ValidationException("Không được trùng dòng dịch vụ trong cùng giao dịch hoàn tiền.");
            }
            BigDecimal origRemaining = origAlloc.getAmount()
                    .subtract(priorOrigLineRefunds.getOrDefault(lineId, BigDecimal.ZERO));
            if (alloc.compareTo(origRemaining) > 0) {
                throw new Tv5ValidationException("Số tiền hoàn cho '"
                        + origAlloc.getAppointmentService().getServiceNameSnapshot()
                        + "' vượt quá phần còn lại của giao dịch gốc.");
            }
            BigDecimal currentPaid = lineNetPaid.getOrDefault(lineId, BigDecimal.ZERO);
            if (alloc.compareTo(currentPaid) > 0) {
                throw new Tv5ValidationException("Số tiền hoàn cho '"
                        + origAlloc.getAppointmentService().getServiceNameSnapshot()
                        + "' vượt quá số tiền thực thu hiện tại của dịch vụ.");
            }
            result.put(lineId, alloc);
            sum = sum.add(alloc);
        }
        if (sum.compareTo(expectedAmount) != 0) {
            throw new Tv5ValidationException("Tổng tiền phân bổ hoàn (" + sum + ") phải bằng số tiền hoàn (" + expectedAmount + ").");
        }
        return result;
    }

    private Map<Long, BigDecimal> parseAllocationInputs(List<PaymentAllocationLineForm> inputs) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        for (PaymentAllocationLineForm input : inputs) {
            if (input.getAppointmentServiceId() == null) {
                throw new Tv5ValidationException("Thiếu mã dòng dịch vụ cần phân bổ.");
            }
            BigDecimal amount = validatePositiveMoney(input.getAmount(), "Số tiền phân bổ");
            if (result.putIfAbsent(input.getAppointmentServiceId(), amount) != null) {
                throw new Tv5ValidationException("Không được trùng dòng dịch vụ trong cùng giao dịch phân bổ.");
            }
        }
        return result;
    }

    private List<PaymentAllocationLineForm> extractActiveAllocations(List<PaymentAllocationLineForm> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        List<PaymentAllocationLineForm> active = new ArrayList<>();
        for (PaymentAllocationLineForm item : raw) {
            if (item == null || item.getAmount() == null) {
                continue;
            }
            active.add(item);
        }
        return active;
    }

    private List<PaymentAllocation> saveAllocations(Payment savedPayment,
                                                    Map<Long, BigDecimal> allocationsMap,
                                                    Map<Long, AppointmentService> lineMap) {
        List<PaymentAllocation> saved = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : allocationsMap.entrySet()) {
            Long lineId = entry.getKey();
            AppointmentService line = lineMap.get(lineId);
            PaymentAllocationId id = new PaymentAllocationId();
            id.setPaymentId(savedPayment.getId());
            id.setAppointmentServiceId(lineId);

            PaymentAllocation allocation = new PaymentAllocation();
            allocation.setId(id);
            allocation.setPayment(savedPayment);
            allocation.setAppointmentService(line);
            allocation.setAmount(entry.getValue());
            saved.add(paymentAllocationRepository.save(allocation));
        }
        paymentAllocationRepository.flush();
        return saved;
    }

    private Map<Long, BigDecimal> loadAgreedTotalsByAppointments(Collection<Long> appointmentIds) {
        if (appointmentIds.isEmpty()) {
            return Map.of();
        }
        List<Object[]> rows = entityManager.createQuery("""
                select aps.appointment.id, coalesce(sum(aps.agreedPrice), 0)
                from AppointmentService aps
                where aps.appointment.id in :ids
                  and aps.status <> 'CANCELLED'
                group by aps.appointment.id
                """, Object[].class)
                .setParameter("ids", appointmentIds)
                .getResultList();
        Map<Long, BigDecimal> result = new HashMap<>();
        for (Object[] row : rows) {
            result.put((Long) row[0], (BigDecimal) row[1]);
        }
        return result;
    }

    private Map<Long, BigDecimal> loadNetPaidByAppointments(Collection<Long> appointmentIds) {
        if (appointmentIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, BigDecimal> map = new HashMap<>();
        for (PaymentRepository.AppointmentNetPaidProjection p : paymentRepository.summarizeNetPaidByAppointments(appointmentIds)) {
            map.put(p.getAppointmentId(), nvl(p.getNetPaid()));
        }
        return map;
    }

    private Map<Long, BigDecimal> loadLineNetPaid(Long appointmentId) {
        Map<Long, BigDecimal> map = new HashMap<>();
        for (PaymentAllocationRepository.ServiceLineAmountProjection p : paymentAllocationRepository.summarizeNetPaidByServiceLine(appointmentId)) {
            map.put(p.getAppointmentServiceId(), nvl(p.getAmount()));
        }
        return map;
    }

    private Map<Long, BigDecimal> loadOrigLineRefunds(Long originalPaymentId) {
        Map<Long, BigDecimal> map = new HashMap<>();
        for (PaymentAllocationRepository.ServiceLineAmountProjection p : paymentAllocationRepository.summarizeSucceededRefundsByOriginalLine(originalPaymentId)) {
            map.put(p.getAppointmentServiceId(), nvl(p.getAmount()));
        }
        return map;
    }

    private Map<Long, BigDecimal> computeLineNetPaidBefore(Long appointmentId, Long beforePaymentId) {
        List<Payment> priorPayments = paymentRepository.findByAppointmentIdOrderByCreatedAtDescIdDesc(appointmentId).stream()
                .filter(p -> SUCCEEDED.equalsIgnoreCase(p.getStatus()) && p.getId() < beforePaymentId)
                .toList();
        if (priorPayments.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Payment> byId = priorPayments.stream().collect(Collectors.toMap(Payment::getId, Function.identity()));
        Map<Long, BigDecimal> netByLine = new HashMap<>();
        for (PaymentAllocation pa : paymentAllocationRepository.findByPaymentIdIn(byId.keySet())) {
            Payment p = byId.get(pa.getPayment().getId());
            if (p == null) {
                continue;
            }
            BigDecimal delta = REFUND.equalsIgnoreCase(p.getType()) ? pa.getAmount().negate() : pa.getAmount();
            netByLine.merge(pa.getAppointmentService().getId(), delta, BigDecimal::add);
        }
        return netByLine;
    }

    private Map<Long, BigDecimal> computeOrigLineRefundsBefore(Long appointmentId, Long originalPaymentId, Long beforePaymentId) {
        List<Long> priorRefundIds = paymentRepository.findByAppointmentIdOrderByCreatedAtDescIdDesc(appointmentId).stream()
                .filter(p -> SUCCEEDED.equalsIgnoreCase(p.getStatus())
                        && REFUND.equalsIgnoreCase(p.getType())
                        && p.getOriginalPayment() != null
                        && p.getOriginalPayment().getId().equals(originalPaymentId)
                        && p.getId() < beforePaymentId)
                .map(Payment::getId)
                .toList();
        if (priorRefundIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, BigDecimal> refunds = new HashMap<>();
        for (PaymentAllocation pa : paymentAllocationRepository.findByPaymentIdIn(priorRefundIds)) {
            refunds.merge(pa.getAppointmentService().getId(), pa.getAmount(), BigDecimal::add);
        }
        return refunds;
    }

    private PaymentViews.PaymentRow toPaymentRow(Payment p,
                                                List<PaymentAllocation> pAllocs,
                                                Map<Long, BigDecimal> refundedByOriginalId,
                                                Map<Long, Map<Long, BigDecimal>> refundedByOrigAndLine,
                                                Map<Long, Map<Long, BigDecimal>> lineNetPaidByAppt) {
        boolean isSucceededCollection = COLLECTION.equalsIgnoreCase(p.getType()) && SUCCEEDED.equalsIgnoreCase(p.getStatus());
        BigDecimal refundedTotal = isSucceededCollection
                ? refundedByOriginalId.getOrDefault(p.getId(), BigDecimal.ZERO)
                : BigDecimal.ZERO;
        Map<Long, BigDecimal> origLineRefunds = refundedByOrigAndLine.getOrDefault(p.getId(), Map.of());
        Map<Long, BigDecimal> apptLinePaid = lineNetPaidByAppt.getOrDefault(p.getAppointment().getId(), Map.of());

        List<PaymentViews.AllocationView> allocViews = pAllocs.stream()
                .map(pa -> {
                    Long lineId = pa.getAppointmentService().getId();
                    BigDecimal lineRefunded = isSucceededCollection
                            ? origLineRefunds.getOrDefault(lineId, BigDecimal.ZERO)
                            : BigDecimal.ZERO;
                    BigDecimal lineCap = CANCELLED.equals(p.getAppointment().getStatus())
                            ? cancellationRefundable(pa.getAppointmentService(), apptLinePaid)
                            : apptLinePaid.getOrDefault(lineId, BigDecimal.ZERO);
                    BigDecimal lineRefundable = isSucceededCollection
                            ? pa.getAmount().subtract(lineRefunded).min(lineCap).max(BigDecimal.ZERO)
                            : BigDecimal.ZERO;
                    return new PaymentViews.AllocationView(
                            lineId,
                            pa.getAppointmentService().getServiceNameSnapshot(),
                            pa.getAmount(),
                            lineRefunded,
                            lineRefundable
                    );
                })
                .toList();
        var paymentRefundable = allocViews.stream().map(PaymentViews.AllocationView::refundableRemaining)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new PaymentViews.PaymentRow(
                p.getId(),
                p.getAppointment().getId(),
                p.getAppointment().getAppointmentCode(),
                p.getAppointment().getContactName(),
                p.getAppointment().getContactPhone(),
                p.getAppointment().getBranch().getName(),
                p.getOriginalPayment() != null ? p.getOriginalPayment().getId() : null,
                p.getType(),
                p.getStatus(),
                p.getMethod(),
                p.getAmount(),
                p.getTransactionReference(),
                p.getIdempotencyKey(),
                p.getPaidAt(),
                p.getCreatedAt(),
                refundedTotal,
                paymentRefundable,
                allocViews
        );
    }

    private boolean matchesFilter(Payment p, String typeFilter, String statusFilter, String methodFilter, String keyword) {
        if (typeFilter != null && !typeFilter.equalsIgnoreCase(p.getType())) {
            return false;
        }
        if (statusFilter != null && !statusFilter.equalsIgnoreCase(p.getStatus())) {
            return false;
        }
        if (methodFilter != null && !methodFilter.equalsIgnoreCase(p.getMethod())) {
            return false;
        }
        if (keyword.isEmpty()) {
            return true;
        }
        return containsIgnoreCase(String.valueOf(p.getId()), keyword)
                || containsIgnoreCase(p.getAppointment().getAppointmentCode(), keyword)
                || containsIgnoreCase(p.getAppointment().getContactName(), keyword)
                || containsIgnoreCase(p.getAppointment().getContactPhone(), keyword)
                || containsIgnoreCase(p.getTransactionReference(), keyword)
                || containsIgnoreCase(p.getIdempotencyKey(), keyword);
    }

    private Map<Long, BigDecimal> toAllocationMap(List<PaymentAllocation> allocs) {
        Map<Long, BigDecimal> map = new LinkedHashMap<>();
        for (PaymentAllocation pa : allocs) {
            map.put(pa.getAppointmentService().getId(), pa.getAmount().setScale(2, RoundingMode.UNNECESSARY));
        }
        return map;
    }

    private boolean sameAllocations(Map<Long, BigDecimal> left, Map<Long, BigDecimal> right) {
        if (left.size() != right.size()) {
            return false;
        }
        for (Map.Entry<Long, BigDecimal> entry : left.entrySet()) {
            BigDecimal other = right.get(entry.getKey());
            if (other == null || entry.getValue().compareTo(other) != 0) {
                return false;
            }
        }
        return true;
    }

    private String validateMethod(String method) {
        if (method == null || method.isBlank()) {
            throw new Tv5ValidationException("Vui lòng chọn phương thức thanh toán.");
        }
        String normalized = method.strip().toUpperCase(Locale.ROOT);
        if (!ALLOWED_METHODS.contains(normalized)) {
            throw new Tv5ValidationException("Phương thức thanh toán không hợp lệ: " + method);
        }
        return normalized;
    }

    private BigDecimal validatePositiveMoney(BigDecimal value, String label) {
        if (value == null || value.signum() <= 0) {
            throw new Tv5ValidationException(label + " phải lớn hơn 0.");
        }
        if (value.stripTrailingZeros().scale() > 2 || value.compareTo(MAX_MONEY) > 0) {
            throw new Tv5ValidationException(label + " chỉ được có tối đa 12 chữ số nguyên và 2 chữ số thập phân.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    private String validateIdempotencyKey(String key) {
        if (key == null || key.isBlank()) {
            throw new Tv5ValidationException("Thiếu khóa idempotency.");
        }
        String trimmed = key.strip();
        if (trimmed.length() > 100) {
            throw new Tv5ValidationException("Khóa idempotency không được vượt quá 100 ký tự.");
        }
        return trimmed;
    }

    private String normalizeTxRef(String txRef) {
        if (txRef == null || txRef.isBlank()) {
            return null;
        }
        String trimmed = txRef.strip();
        if (trimmed.length() > 100) {
            throw new Tv5ValidationException("Mã tham chiếu giao dịch tối đa 100 ký tự.");
        }
        return trimmed;
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank() || "ALL".equalsIgnoreCase(value.strip())) {
            return null;
        }
        return value.strip();
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
