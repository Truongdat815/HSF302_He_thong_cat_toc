package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.AppointmentDetailDto;
import com.BarbershopAppointmentBooking.mvc.dto.AppointmentDto;
import com.BarbershopAppointmentBooking.mvc.dto.AppointmentScheduleDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentChangeView;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentScheduleViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingDraftDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.RescheduleRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.StageBookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.TimeSlotDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentChangeProposal;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.BookingConflictException;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentDetailRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentChangeProposalRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.repository.NotificationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceStageRepository;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.NotificationService;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import com.BarbershopAppointmentBooking.mvc.utils.AppointmentTiming;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {
    private final EntityManager entityManager;
    private final AppointmentChangeProposalRepository proposals;

    protected static final int BOOKING_DAYS = 14;
    protected static final int SLOT_STEP_MINUTES = 30;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter ICS_UTC_FMT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    protected final AppointmentRepository appointmentRepository;
    protected final AppointmentServiceRepository appointmentServiceRepository;
    protected final AppointmentScheduleRepository appointmentScheduleRepository;
    protected final AppointmentDetailRepository appointmentDetailRepository;
    protected final BarberRepository barberRepository;
    protected final BarberServiceRepository barberServiceRepository;
    protected final BranchRepository branchRepository;
    protected final CustomerRepository customerRepository;
    protected final ServiceRepository serviceRepository;
    protected final ServiceStageRepository serviceStageRepository;
    protected final NotificationRepository notificationRepository;
    protected final PricingService pricingService;
    protected final NotificationService notificationService;
    protected final ScheduleService scheduleService;
    private final PayrollService payroll;
    protected final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<Branch> getActiveBranches() {
        return branchRepository.findByStatusOrderByIdAsc("ACTIVE");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Service> getActiveServices(Long branchId) {
        if (branchId == null) {
            return serviceRepository.findByStatusOrderByIdAsc("ACTIVE");
        }
        return serviceRepository.findByBranchIdAndStatusOrderByIdAsc(branchId, "ACTIVE");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Barber> getEligibleBarbers(Long branchId, List<Long> serviceIds) {
        List<Barber> barbers = branchId != null
                ? barberRepository.findByBranchIdAndStatusOrderByIdAsc(branchId, "ACTIVE")
                : barberRepository.findByStatusOrderByIdAsc("ACTIVE");
        if (serviceIds == null || serviceIds.isEmpty()) {
            return barbers;
        }
        var uniqueIds = new HashSet<>(serviceIds);
        var withSkills = new HashSet<>(barberServiceRepository.findBarberIdsWithAllServices(uniqueIds, uniqueIds.size()));
        return barbers.stream().filter(barber -> withSkills.contains(barber.getId())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceStage> getServiceStages(Long serviceId) {
        return serviceStageRepository.findByServiceIdOrderBySequenceOrderAsc(serviceId);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal resolveServicePrice(Long serviceId, Long barberId) {
        return pricingService.resolvePrice(serviceId, barberId);
    }

    @Override
    @Transactional(readOnly = true)
    public int calculateTotalDurationMinutes(List<Long> serviceIds) {
        if (serviceIds == null || serviceIds.isEmpty()) {
            return SLOT_STEP_MINUTES;
        }
        int total = 0;
        for (Long serviceId : serviceIds) {
            List<ServiceStage> stages = serviceStageRepository.findByServiceIdOrderBySequenceOrderAsc(serviceId);
            if (stages.isEmpty()) {
                total += SLOT_STEP_MINUTES;
            } else {
                for (ServiceStage stage : stages) {
                    if (Boolean.TRUE.equals(stage.getIsRequired())) {
                        total += stage.getEstimatedDurationMinutes();
                    }
                }
            }
        }
        return total > 0 ? total : SLOT_STEP_MINUTES;
    }

    @Override
    @Transactional
    public List<TimeSlotDto> getAvailableSlots(Long branchId, List<Long> serviceIds, Long barberId, LocalDate date) {
        if (date == null) {
            return Collections.emptyList();
        }
        Optional<Branch> branchOpt = findBranchForLookup(branchId);
        if (branchOpt.isEmpty()) {
            return Collections.emptyList();
        }
        Branch branch = branchOpt.get();
        ZoneId zone = resolveZone(branch);
        OffsetDateTime now = nowForZone(zone);
        LocalDate today = now.toLocalDate();
        LocalDate maxDate = now.plusDays(BOOKING_DAYS).toLocalDate();
        if (date.isBefore(today) || date.isAfter(maxDate)) {
            return Collections.emptyList();
        }
        int durationMinutes = calculateTotalDurationMinutes(serviceIds);
        return computeSlotsForDuration(branch, serviceIds, barberId, date, durationMinutes, null, zone);
    }

    private Optional<Branch> findBranchForLookup(Long branchId) {
        if (branchId != null) {
            return branchRepository.findById(branchId)
                    .filter(branch -> "ACTIVE".equalsIgnoreCase(branch.getStatus()));
        }
        List<Branch> activeBranches = branchRepository.findByStatusOrderByIdAsc("ACTIVE");
        return activeBranches.isEmpty() ? Optional.empty() : Optional.of(activeBranches.get(0));
    }

    @Override
    @Transactional
    public AppointmentViewDto createBooking(BookingRequestDto request) {
        validateBasicBookingRequest(request);
        if (request.getServiceIds() == null || request.getServiceIds().isEmpty()) {
            throw new BookingException("SERVICES_REQUIRED", "Please select at least one service");
        }
        if (request.getAppointmentDate() == null || request.getStartTime() == null) {
            throw new BookingException("TIME_REQUIRED", "Please select appointment date and time");
        }
        validateSlotGridAlignment(request.getStartTime());

        Branch branch = resolveBranch(request.getBranchId());
        branchRepository.findByIdForUpdate(branch.getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."));
        Customer customer = resolveCustomer(request.getCustomerId());
        ZoneId zone = resolveZone(branch);
        OffsetDateTime now = nowForZone(zone);

        List<Service> services = loadValidatedServices(request.getServiceIds(), branch.getId());
        Map<Long, List<ServiceStage>> stagesByService = loadRequiredStages(services);
        int totalDuration = computeTotalDurationFromStages(stagesByService.values());

        OffsetDateTime startsAt = request.getAppointmentDate().atTime(request.getStartTime()).atZone(zone).toOffsetDateTime();
        OffsetDateTime endsAt = startsAt.plusMinutes(totalDuration);
        validateScheduleTimeRange(startsAt, now);
        scheduleService.expireBookingHolds(branch.getId());
        validateNoCustomerOverlap(customer.getId(), null, startsAt, endsAt);

        Barber assignedBarber = lockAndAssignBarber(branch, request.getServiceIds(), request.getBarberId(), startsAt, endsAt, request.getAppointmentDate(), totalDuration, zone);

        boolean hasDepositHold = request.getDepositAmount() != null && request.getDepositAmount().signum() > 0;
        String initialStatus = hasDepositHold ? "PENDING" : "CONFIRMED";

        Appointment appointment = buildAppointment(branch, customer, request, initialStatus, now);
        appointment = appointmentRepository.saveAndFlush(appointment);

        OffsetDateTime cursor = startsAt;
        int lineNo = 1;
        for (Service service : services) {
            BigDecimal agreedPrice = resolvePriceForBarber(service, assignedBarber);
            AppointmentService appointmentService = buildAppointmentService(appointment, service, lineNo++, assignedBarber, agreedPrice, initialStatus, now);
            appointmentService = appointmentServiceRepository.saveAndFlush(appointmentService);

            List<ServiceStage> stages = stagesByService.get(service.getId());
            for (ServiceStage stage : stages) {
                OffsetDateTime stageStart = cursor;
                OffsetDateTime stageEnd = stageStart.plusMinutes(stage.getEstimatedDurationMinutes());
                cursor = stageEnd;

                AppointmentSchedule schedule = buildAppointmentSchedule(appointmentService, stage, stageStart, stageEnd, request.getNote(), initialStatus, now);
                schedule = appointmentScheduleRepository.saveAndFlush(schedule);

                AppointmentDetail detail = buildAppointmentDetail(schedule, assignedBarber, service.getName() + " - " + stage.getName(), stageStart, stageEnd, request.getNote(), initialStatus, now);
                detail.setBarberRequested(request.getBarberId() != null);
                detail = appointmentDetailRepository.saveAndFlush(detail);

                reserveAppointmentDetail(detail.getId());

                enqueueNotification(schedule, appointment, "BOOKED", now);
            }
        }

        if (hasDepositHold) {
            createDepositHold(appointment, request.getDepositAmount());
        }

        return mapToAppointmentView(appointment);
    }

    @Override
    @Transactional
    public AppointmentViewDto createMultiStageBooking(BookingRequestDto request) {
        validateBasicBookingRequest(request);
        if (request.getStageBookings() == null || request.getStageBookings().isEmpty()) {
            throw new BookingException("STAGES_REQUIRED", "Please configure at least one service stage");
        }

        Branch branch = resolveBranch(request.getBranchId());
        branchRepository.findByIdForUpdate(branch.getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."));
        Customer customer = resolveCustomer(request.getCustomerId());
        ZoneId zone = resolveZone(branch);
        OffsetDateTime now = nowForZone(zone);

        Map<Long, List<StagePlan>> plansByService = new LinkedHashMap<>();
        Set<Long> lockBarberIds = new TreeSet<>();
        Map<Long, Service> serviceCache = new HashMap<>();

        for (StageBookingRequestDto item : request.getStageBookings()) {
            if (item == null || item.getServiceId() == null || item.getServiceStageId() == null || item.getAppointmentDate() == null || item.getStartTime() == null) {
                throw new BookingException("INVALID_STAGE", "Each stage requires service, stage, date, and start time");
            }
            validateSlotGridAlignment(item.getStartTime());
            Service service = serviceCache.computeIfAbsent(item.getServiceId(), id ->
                    serviceRepository.findById(id).orElseThrow(() -> new BookingException("SERVICE_NOT_FOUND", "Service not found: " + id)));
            if (!"ACTIVE".equals(service.getStatus())) throw new BookingException("SERVICE_INACTIVE", "Dịch vụ đã ngừng hoạt động.");
            if (!Objects.equals(service.getBranch().getId(), branch.getId())) {
                throw new BookingException("BRANCH_MISMATCH", "Service does not belong to selected branch");
            }
            ServiceStage stage = serviceStageRepository.findById(item.getServiceStageId())
                    .orElseThrow(() -> new BookingException("STAGE_NOT_FOUND", "Service stage not found: " + item.getServiceStageId()));
            if (!Objects.equals(stage.getService().getId(), service.getId())) {
                throw new BookingException("STAGE_MISMATCH", "Stage does not belong to service");
            }
            OffsetDateTime startsAt = item.getAppointmentDate().atTime(item.getStartTime()).atZone(zone).toOffsetDateTime();
            OffsetDateTime endsAt = startsAt.plusMinutes(stage.getEstimatedDurationMinutes());
            validateScheduleTimeRange(startsAt, now);

            var stageEligible = serviceStageRepository.findEligibleBarbers(stage.getId());
            var candidates = stageEligible.stream()
                    .filter(barber -> item.getBarberId() == null || barber.getId().equals(item.getBarberId())).toList();
            if (candidates.isEmpty()) {
                if (item.getBarberId() != null) throw new BookingException("BARBER_UNAVAILABLE", "Thợ không đủ chuyên môn cho công đoạn này.");
                throw new BookingException("NO_BARBER", "No eligible barber available for stage " + stage.getName());
            }
            plansByService.computeIfAbsent(service.getId(), k -> new ArrayList<>())
                    .add(new StagePlan(service, stage, item.getBarberId(), stageEligible, candidates, item.getAppointmentDate(), startsAt, endsAt, item.getNote()));
        }

        Map<Long, List<Barber>> comboCandidatesByService = new HashMap<>();
        Map<Long, Long> comboRequestedBarberByService = new HashMap<>();
        for (Map.Entry<Long, List<StagePlan>> entry : plansByService.entrySet()) {
            Long serviceId = entry.getKey();
            Service service = serviceCache.get(serviceId);
            List<StagePlan> plans = entry.getValue();
            plans.sort(Comparator.comparing(p -> p.stage.getSequenceOrder()));

            List<ServiceStage> allStages = serviceStageRepository.findByServiceIdOrderBySequenceOrderAsc(serviceId);
            Set<Long> includedStageIds = new LinkedHashSet<>();
            for (StagePlan p : plans) {
                if (!includedStageIds.add(p.stage.getId())) {
                    throw new BookingException("INVALID_STAGE", "Không thể trùng lặp công đoạn trong cùng một dịch vụ.");
                }
            }
            for (ServiceStage s : allStages) {
                if (Boolean.TRUE.equals(s.getIsRequired()) && !includedStageIds.contains(s.getId())) {
                    throw new BookingException("MISSING_REQUIRED_STAGE", "Required stage missing: " + s.getName());
                }
            }
            for (int i = 1; i < plans.size(); i++) {
                StagePlan prev = plans.get(i - 1);
                StagePlan curr = plans.get(i);
                long gapMinutes = Duration.between(prev.endsAt, curr.startsAt).toMinutes();
                int minGap = curr.stage.getMinimumGapMinutes() != null ? curr.stage.getMinimumGapMinutes() : 0;
                if (gapMinutes < minGap) {
                    throw new BookingException("MIN_GAP_VIOLATION", "Stage " + curr.stage.getName() + " requires at least " + minGap + " minutes after previous stage");
                }
            }

            if (Boolean.TRUE.equals(service.getIsCombo())) {
                // Nghiệp vụ 1 Combo = 1 Thợ duy nhất: mọi công đoạn trong cùng gói Combo phải do 1 thợ đảm nhiệm trọn gói.
                Set<Long> distinctRequested = new LinkedHashSet<>();
                for (StagePlan p : plans) {
                    if (p.requestedBarberId != null) {
                        distinctRequested.add(p.requestedBarberId);
                    }
                }
                if (distinctRequested.size() > 1) {
                    throw new BookingException("COMBO_SINGLE_BARBER_REQUIRED",
                            "Mỗi gói Combo chỉ do một thợ duy nhất đảm nhiệm toàn bộ các công đoạn.");
                }
                Long comboRequestedBarberId = distinctRequested.isEmpty() ? null : distinctRequested.iterator().next();
                List<Barber> commonEligible = intersectEligibleBarbers(plans.stream().map(p -> p.stageEligible).toList());
                if (comboRequestedBarberId != null) {
                    commonEligible = commonEligible.stream()
                            .filter(b -> comboRequestedBarberId.equals(b.getId()))
                            .toList();
                }
                if (commonEligible.isEmpty()) {
                    if (comboRequestedBarberId != null) {
                        throw new BookingException("BARBER_UNAVAILABLE",
                                "Thợ đã chọn không đủ chuyên môn cho toàn bộ công đoạn của gói Combo.");
                    }
                    throw new BookingException("NO_BARBER",
                            "Hiện chưa có thợ nào đủ chuyên môn đảm nhiệm trọn gói Combo này.");
                }
                comboCandidatesByService.put(serviceId, commonEligible);
                if (comboRequestedBarberId != null) {
                    comboRequestedBarberByService.put(serviceId, comboRequestedBarberId);
                }
                commonEligible.forEach(barber -> lockBarberIds.add(barber.getId()));
            } else {
                for (StagePlan p : plans) {
                    p.candidates.forEach(barber -> lockBarberIds.add(barber.getId()));
                }
            }
        }

        // Validate toàn bộ công đoạn/dịch vụ trong cùng 1 lịch hẹn phải cùng 1 ngày và không trùng khung giờ
        List<StagePlan> allPlansChrono = new ArrayList<>();
        LocalDate appointmentDay = null;
        for (List<StagePlan> plans : plansByService.values()) {
            for (StagePlan p : plans) {
                if (appointmentDay == null) {
                    appointmentDay = p.date;
                } else if (!appointmentDay.equals(p.date)) {
                    throw new BookingException("SAME_DAY_REQUIRED",
                            "Tất cả các công đoạn và dịch vụ trong cùng một lịch hẹn phải nằm trong cùng một ngày.");
                }
                allPlansChrono.add(p);
            }
        }
        allPlansChrono.sort(Comparator.comparing((StagePlan p) -> p.startsAt).thenComparing(p -> p.endsAt));
        for (int i = 1; i < allPlansChrono.size(); i++) {
            StagePlan prev = allPlansChrono.get(i - 1);
            StagePlan curr = allPlansChrono.get(i);
            if (curr.startsAt.isBefore(prev.endsAt)) {
                throw new BookingException("STAGE_TIME_OVERLAP",
                        "Các công đoạn giữa các dịch vụ/combo không được trùng khung giờ với nhau.");
            }
        }

        List<Barber> lockedBarbers = barberRepository.findAllByIdInOrderByIdAscForUpdate(lockBarberIds);
        Map<Long, Barber> lockedMap = new HashMap<>();
        for (Barber b : lockedBarbers) {
            lockedMap.put(b.getId(), b);
        }

        Map<Long, List<TimeInterval>> reservedInRequest = new HashMap<>();
        scheduleService.expireBookingHolds(branch.getId());
        for (StagePlan plan : allPlansChrono) {
            validateNoCustomerOverlap(customer.getId(), null, plan.startsAt, plan.endsAt);
        }
        for (Map.Entry<Long, List<StagePlan>> entry : plansByService.entrySet()) {
            Long serviceId = entry.getKey();
            Service service = serviceCache.get(serviceId);
            List<StagePlan> plans = entry.getValue();

            if (Boolean.TRUE.equals(service.getIsCombo())) {
                Long comboRequestedBarberId = comboRequestedBarberByService.get(serviceId);
                List<Barber> commonEligible = comboCandidatesByService.getOrDefault(serviceId, List.of());
                List<Barber> orderedCandidates = new ArrayList<>();
                for (Barber c : commonEligible) {
                    Barber locked = lockedMap.get(c.getId());
                    if (locked != null && "ACTIVE".equalsIgnoreCase(locked.getStatus())
                            && Objects.equals(locked.getBranch().getId(), branch.getId())) {
                        orderedCandidates.add(locked);
                    }
                }
                if (comboRequestedBarberId == null) {
                    orderedCandidates = orderByMonthlyWorkload(orderedCandidates, plans.get(0).date, zone, reservedInRequest);
                }

                Barber chosen = null;
                for (Barber candidate : orderedCandidates) {
                    boolean availableForAllStages = true;
                    for (StagePlan plan : plans) {
                        if (!isBarberFreeForInterval(branch, candidate, plan.date, plan.startsAt, plan.endsAt, null, zone)
                                || overlapsInMemory(reservedInRequest.get(candidate.getId()), plan.startsAt, plan.endsAt)) {
                            availableForAllStages = false;
                            break;
                        }
                    }
                    if (availableForAllStages) {
                        chosen = candidate;
                        break;
                    }
                }
                if (chosen == null) {
                    StagePlan firstPlan = plans.get(0);
                    List<TimeSlotDto> refreshed = computeSlotsForCandidates(
                            branch,
                            commonEligible,
                            comboRequestedBarberId,
                            firstPlan.date,
                            firstPlan.stage.getEstimatedDurationMinutes(),
                            null,
                            zone);
                    throw new BookingConflictException(
                            "Không còn thợ đủ chuyên môn rảnh xuyên suốt tất cả công đoạn của gói Combo ở khung giờ này.",
                            refreshed);
                }
                for (StagePlan plan : plans) {
                    plan.assignedBarber = chosen;
                    plan.effectiveBarberRequested = comboRequestedBarberId != null;
                    reservedInRequest.computeIfAbsent(chosen.getId(), k -> new ArrayList<>())
                            .add(new TimeInterval(plan.startsAt, plan.endsAt));
                }
            } else {
                for (StagePlan plan : plans) {
                    Barber chosen = null;
                    List<Barber> orderedCandidates = new ArrayList<>();
                    for (Barber c : plan.candidates) {
                        Barber locked = lockedMap.get(c.getId());
                        if (locked != null && "ACTIVE".equalsIgnoreCase(locked.getStatus())
                                && Objects.equals(locked.getBranch().getId(), branch.getId())) {
                            orderedCandidates.add(locked);
                        }
                    }
                    if (plan.requestedBarberId == null) {
                        orderedCandidates = orderByMonthlyWorkload(orderedCandidates, plan.date, zone, reservedInRequest);
                    }

                    for (Barber candidate : orderedCandidates) {
                        if (isBarberFreeForInterval(branch, candidate, plan.date, plan.startsAt, plan.endsAt, null, zone)
                                && !overlapsInMemory(reservedInRequest.get(candidate.getId()), plan.startsAt, plan.endsAt)) {
                            chosen = candidate;
                            break;
                        }
                    }
                    if (chosen == null) {
                        List<TimeSlotDto> refreshed = computeSlotsForCandidates(
                                branch,
                                plan.candidates,
                                plan.requestedBarberId,
                                plan.date,
                                plan.stage.getEstimatedDurationMinutes(),
                                null,
                                zone);
                        throw new BookingConflictException("Selected slot is no longer available for stage " + plan.stage.getName(), refreshed);
                    }
                    plan.assignedBarber = chosen;
                    plan.effectiveBarberRequested = plan.requestedBarberId != null;
                    reservedInRequest.computeIfAbsent(chosen.getId(), k -> new ArrayList<>())
                            .add(new TimeInterval(plan.startsAt, plan.endsAt));
                }
            }
        }

        boolean hasDepositHold = request.getDepositAmount() != null && request.getDepositAmount().signum() > 0;
        String initialStatus = hasDepositHold ? "PENDING" : "CONFIRMED";

        Appointment appointment = buildAppointment(branch, customer, request, initialStatus, now);
        appointment = appointmentRepository.saveAndFlush(appointment);

        int lineNo = 1;
        for (Map.Entry<Long, List<StagePlan>> entry : plansByService.entrySet()) {
            List<StagePlan> plans = entry.getValue();
            Service service = serviceCache.get(entry.getKey());
            Barber pricingBarber = plans.get(0).assignedBarber;
            BigDecimal agreedPrice = resolvePriceForBarber(service, pricingBarber);

            AppointmentService appointmentService = buildAppointmentService(appointment, service, lineNo++, pricingBarber, agreedPrice, initialStatus, now);
            appointmentService = appointmentServiceRepository.saveAndFlush(appointmentService);

            for (StagePlan plan : plans) {
                AppointmentSchedule schedule = buildAppointmentSchedule(appointmentService, plan.stage, plan.startsAt, plan.endsAt, plan.note, initialStatus, now);
                schedule = appointmentScheduleRepository.saveAndFlush(schedule);

                AppointmentDetail detail = buildAppointmentDetail(schedule, plan.assignedBarber, service.getName() + " - " + plan.stage.getName(), plan.startsAt, plan.endsAt, plan.note, initialStatus, now);
                detail.setBarberRequested(plan.effectiveBarberRequested);
                detail = appointmentDetailRepository.saveAndFlush(detail);

                reserveAppointmentDetail(detail.getId());

                enqueueNotification(schedule, appointment, "BOOKED", now);
            }
        }

        if (hasDepositHold) {
            createDepositHold(appointment, request.getDepositAmount());
        }

        return mapToAppointmentView(appointment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentViewDto> getCustomerAppointments(Long customerId, String tab, String keyword) {
        if (customerId == null) {
            // TV1: không có khách đăng nhập thì không trả lịch của ai.
            return new ArrayList<>();
        }
        List<Appointment> appointments = appointmentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);

        String normalizedTab = tab == null ? "ALL" : tab.trim().toUpperCase(Locale.ROOT);
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);

        List<AppointmentViewDto> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            AppointmentViewDto view = mapToAppointmentView(appointment);
            if (!matchesCustomerTab(view, normalizedTab)) {
                continue;
            }
            if (!matchesKeyword(view, normalizedKeyword)) {
                continue;
            }
            result.add(view);
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentViewDto> getAdminAppointments(Long branchId, Long barberId, String status, LocalDate date, String keyword) {
        List<Appointment> appointments;
        String filter = status == null || status.isBlank() ? "ALL" : status.trim().toUpperCase(Locale.ROOT);
        boolean storedStatus = !"ALL".equals(filter) && !"OVERDUE".equals(filter);
        if (branchId != null && storedStatus) {
            appointments = appointmentRepository.findByBranchIdAndStatusOrderByCreatedAtDesc(branchId, filter);
        } else if (branchId != null) {
            appointments = appointmentRepository.findByBranchIdOrderByCreatedAtDesc(branchId);
        } else if (storedStatus) {
            appointments = appointmentRepository.findByStatusOrderByCreatedAtDesc(filter);
        } else {
            appointments = appointmentRepository.findAllByOrderByCreatedAtDesc();
        }

        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<AppointmentViewDto> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            AppointmentViewDto view = mapToAppointmentView(appointment);
            if (!"ALL".equals(filter) && !filter.equals(view.getDisplayStatus())) {
                continue;
            }
            if (barberId != null && !containsBarber(view, barberId)) {
                continue;
            }
            if (date != null && !occursOnDate(view, date, resolveZone(appointment.getBranch()))) {
                continue;
            }
            if (!matchesKeyword(view, normalizedKeyword)) {
                continue;
            }
            result.add(view);
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentViewDto getAppointmentViewById(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Appointment not found: " + appointmentId));
        return mapToAppointmentView(appointment);
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentViewDto getCustomerAppointment(Long appointmentId, Long customerId) {
        return appointmentRepository.findByIdAndCustomerId(appointmentId, customerId)
                .map(this::mapToAppointmentView)
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Appointment not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentViewDto getAppointmentViewByCode(String appointmentCode) {
        Appointment appointment = appointmentRepository.findByAppointmentCode(appointmentCode)
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Appointment not found: " + appointmentCode));
        return mapToAppointmentView(appointment);
    }

    @Override
    @Transactional
    public void proposeReschedule(RescheduleRequestDto request) {
        if (request == null || request.getAppointmentScheduleId() == null || request.getNewDate() == null || request.getNewStartTime() == null) {
            throw new BookingException("INVALID_RESCHEDULE", "Cần công đoạn, ngày và giờ mới.");
        }
        validateSlotGridAlignment(request.getNewStartTime());
        var schedule = appointmentScheduleRepository.findById(request.getAppointmentScheduleId())
                .orElseThrow(() -> new BookingException("SCHEDULE_NOT_FOUND", "Không tìm thấy công đoạn cần đổi lịch."));
        var line = schedule.getAppointmentService();
        var branch = line.getAppointment().getBranch();
        branchRepository.findByIdForUpdate(branch.getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        entityManager.refresh(schedule);
        scheduleService.expireBookingHolds(branch.getId());
        var zone = resolveZone(branch);
        var now = nowForZone(zone);
        var detail = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(schedule.getId()).stream()
                .findFirst().orElseThrow(() -> new BookingException("DETAIL_NOT_FOUND", "Không tìm thấy thợ phụ trách."));
        if (!List.of("PENDING", "CONFIRMED").contains(detail.getStatus()) || !detail.getStartsAt().isAfter(now)) {
            throw new BookingException("SCHEDULE_IMMUTABLE", "Chỉ đề xuất cho công đoạn chưa bắt đầu.");
        }

        boolean wholeCombo = isComboService(line);
        List<AppointmentSchedule> targetSchedules = resolveTargetSchedulesForChange(line, schedule, wholeCombo);
        List<AppointmentDetail> targetDetails = new ArrayList<>();
        for (AppointmentSchedule targetSchedule : targetSchedules) {
            entityManager.refresh(targetSchedule);
            var targetDetail = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(targetSchedule.getId()).stream()
                    .findFirst().orElseThrow(() -> new BookingException("DETAIL_NOT_FOUND", "Không tìm thấy thợ phụ trách."));
            if (!List.of("PENDING", "CONFIRMED").contains(targetDetail.getStatus()) || !targetDetail.getStartsAt().isAfter(now)) {
                throw new BookingException("SCHEDULE_IMMUTABLE", "Chỉ đề xuất đổi khi toàn bộ công đoạn của gói chưa bắt đầu.");
            }
            targetDetails.add(targetDetail);
        }

        var newStart = request.getNewDate().atTime(request.getNewStartTime()).atZone(zone).toOffsetDateTime();
        Duration shift = Duration.between(schedule.getStartsAt(), newStart);
        List<OffsetDateTime> shiftedStarts = new ArrayList<>();
        List<OffsetDateTime> shiftedEnds = new ArrayList<>();
        for (AppointmentSchedule targetSchedule : targetSchedules) {
            OffsetDateTime sStart = targetSchedule.getStartsAt().plus(shift);
            OffsetDateTime sEnd = targetSchedule.getEndsAt().plus(shift);
            validateScheduleTimeRange(sStart, now);
            shiftedStarts.add(sStart);
            shiftedEnds.add(sEnd);
        }
        if (targetSchedules.size() == 1) {
            validateSiblingStageOrdering(line.getId(), schedule, shiftedStarts.get(0), shiftedEnds.get(0));
        } else {
            validateShiftedGroupAgainstNonActiveSiblings(line.getId(), targetSchedules, shiftedStarts, shiftedEnds);
        }

        var original = detail.getBarber();
        var requested = request.getNewBarberId();
        var sameTime = newStart.isEqual(detail.getStartsAt());
        var dutySubstitution = request.isDutySubstitution();
        if (dutySubstitution) {
            boolean validDuty = requested != null;
            for (int i = 0; i < targetSchedules.size() && validDuty; i++) {
                var targetDetail = targetDetails.get(i);
                var originalLocalDate = targetDetail.getStartsAt().atZoneSameInstant(zone).toLocalDate();
                var shiftedLocalDate = shiftedStarts.get(i).atZoneSameInstant(zone).toLocalDate();
                var shiftedEndDate = shiftedEnds.get(i).minusNanos(1).atZoneSameInstant(zone).toLocalDate();
                validDuty = originalLocalDate.equals(shiftedLocalDate)
                        && originalLocalDate.equals(shiftedEndDate)
                        && scheduleService.isDutySubstitution(branch.getId(), shiftedLocalDate, targetDetail.getBarber().getId(), requested);
            }
            if (!validDuty) {
                throw new BookingException("INVALID_DUTY_SUBSTITUTION", "Chọn rõ thợ dự phòng ngoài danh sách trực và giữ lịch trong cùng ngày.");
            }
        }
        // Existing rows have no recorded preference, so offer a new time with their assigned barber.
        var fixedBarber = targetDetails.stream().anyMatch(d -> !Boolean.FALSE.equals(d.getBarberRequested()));
        if (fixedBarber && requested != null && !original.getId().equals(requested)) {
            throw new BookingException("BARBER_PREFERENCE", "Lịch này cần giữ thợ hiện tại. Hãy đề xuất một giờ khác.");
        }

        List<List<Barber>> stageBarberLists = targetSchedules.stream()
                .map(s -> serviceStageRepository.findEligibleBarbers(s.getServiceStage().getId()))
                .toList();
        var eligible = intersectEligibleBarbers(stageBarberLists).stream()
                .filter(b -> !fixedBarber || original.getId().equals(b.getId()))
                .filter(b -> requested == null || requested.equals(b.getId()))
                .filter(b -> !sameTime || !original.getId().equals(b.getId()))
                .toList();
        var ordered = orderByMonthlyWorkload(eligible, request.getNewDate(), zone, Map.of());
        var proposedBarber = ordered.stream().filter(b -> {
                    for (int i = 0; i < targetSchedules.size(); i++) {
                        if (!isBarberAvailableForShiftedStage(branch.getId(), b.getId(),
                                shiftedStarts.get(i), shiftedEnds.get(i), targetDetails, dutySubstitution)) {
                            return false;
                        }
                    }
                    return true;
                }).findFirst()
                .orElseThrow(() -> new BookingException("CHANGE_SLOT_UNAVAILABLE", fixedBarber
                        ? "Thợ hiện tại chưa rảnh vào giờ này. Hãy chọn giờ khác."
                        : (wholeCombo
                        ? "Không còn thợ đủ chuyên môn rảnh xuyên suốt gói Combo ở khung giờ này. Hãy chọn giờ khác."
                        : "Không còn thợ phù hợp ở khung giờ này. Hãy chọn giờ khác.")));

        for (AppointmentDetail targetDetail : targetDetails) {
            cancelPendingProposals(targetDetail.getId(), now);
        }
        var proposal = new AppointmentChangeProposal();
        proposal.setDetail(detail);
        proposal.setOriginalBarber(original);
        proposal.setProposedBarber(proposedBarber);
        proposal.setOriginalStart(detail.getStartsAt());
        proposal.setProposedStart(newStart);
        proposal.setDutySubstitution(dutySubstitution);
        var note = request.getReason();
        if (note != null && note.length() > 400) {
            throw new BookingException("INVALID_REQUEST", "Ghi chú tối đa 400 ký tự.");
        }
        proposal.setNote(note);
        proposal.setStatus("PENDING");
        proposal.setCreatedAt(now);
        proposals.save(proposal);
    }

    @Override
    @Transactional
    public void respondToReschedule(Long appointmentId, Long proposalId, Long customerId, boolean accept) {
        var proposal = proposals.findForCustomer(proposalId, appointmentId, customerId)
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Không tìm thấy đề xuất đổi lịch."));
        var detail = proposal.getDetail();
        var schedule = detail.getAppointmentSchedule();
        var branch = schedule.getAppointmentService().getAppointment().getBranch();
        branchRepository.findByIdForUpdate(branch.getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        scheduleService.expireBookingHolds(branch.getId());
        entityManager.refresh(proposal);
        var decision = accept ? "ACCEPTED" : "DECLINED";
        if (decision.equals(proposal.getStatus())) return;
        var zone = resolveZone(branch);
        var now = nowForZone(zone);
        entityManager.refresh(detail);
        if (!"PENDING".equals(proposal.getStatus()) || !List.of("PENDING", "CONFIRMED").contains(detail.getStatus())
                || !detail.getStartsAt().isEqual(proposal.getOriginalStart())
                || !detail.getBarber().getId().equals(proposal.getOriginalBarber().getId())) {
            throw new BookingException("CHANGE_UNAVAILABLE", "Đề xuất này đã hết hiệu lực.");
        }
        proposal.setStatus(decision);
        proposal.setResolvedAt(now);
        if (accept) {
            if (!detail.getStartsAt().isAfter(now)) {
                throw new BookingException("CHANGE_UNAVAILABLE", "Giờ của lịch hẹn gốc đã qua. Vui lòng liên hệ chi nhánh.");
            }
            var time = proposal.getProposedStart().atZoneSameInstant(zone);
            rescheduleSchedule(RescheduleRequestDto.builder().appointmentScheduleId(schedule.getId())
                    .newBarberId(proposal.getProposedBarber().getId()).newDate(time.toLocalDate())
                    .newStartTime(time.toLocalTime()).reason(proposal.getNote()).build(), customerId, true,
                    proposal.isDutySubstitution());
        }
    }

    @Override
    @Transactional
    public void allowBarberReassignment(Long appointmentId, Long customerId) {
        if (appointmentId == null || customerId == null) {
            throw new BookingException("INVALID_REQUEST", "Thiếu thông tin lịch hẹn hoặc khách hàng.");
        }
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Không tìm thấy lịch hẹn."));
        if (!Objects.equals(appointment.getCustomer().getId(), customerId)) {
            throw new BookingException("FORBIDDEN", "Bạn không có quyền thay đổi lịch hẹn này.");
        }
        branchRepository.findByIdForUpdate(appointment.getBranch().getId())
                .orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        ZoneId zone = resolveZone(appointment.getBranch());
        OffsetDateTime now = nowForZone(zone);
        List<AppointmentDetail> details = appointmentDetailRepository.findForAppointment(appointmentId);
        int updated = 0;
        for (AppointmentDetail detail : details) {
            if (List.of("PENDING", "CONFIRMED").contains(detail.getStatus()) && detail.getStartsAt().isAfter(now)) {
                detail.setBarberRequested(false);
                detail.setUpdatedAt(now);
                appointmentDetailRepository.save(detail);
                updated++;
            }
        }
        if (updated == 0) {
            throw new BookingException("SCHEDULE_IMMUTABLE", "Lịch hẹn không còn công đoạn sắp tới để mở quyền đổi thợ.");
        }
    }

    @Override
    @Transactional
    public List<TimeSlotDto> getReassignmentSlots(Long appointmentScheduleId, Long targetBarberId,
                                                  LocalDate date, boolean dutySubstitution,
                                                  Long actorCustomerId, boolean isAdmin) {
        return getReassignmentSlots(appointmentScheduleId, targetBarberId, date, dutySubstitution, false, actorCustomerId, isAdmin);
    }

    @Override
    @Transactional
    public List<TimeSlotDto> getReassignmentSlots(Long appointmentScheduleId, Long targetBarberId,
                                                  LocalDate date, boolean dutySubstitution,
                                                  boolean perStage,
                                                  Long actorCustomerId, boolean isAdmin) {
        if (appointmentScheduleId == null || date == null) {
            return List.of();
        }
        var scheduleOpt = appointmentScheduleRepository.findById(appointmentScheduleId);
        if (scheduleOpt.isEmpty()) {
            return List.of();
        }
        var schedule = scheduleOpt.get();
        var line = schedule.getAppointmentService();
        var appointment = line.getAppointment();
        if (!isAdmin && (actorCustomerId == null || !Objects.equals(appointment.getCustomer().getId(), actorCustomerId))) {
            throw new BookingException("FORBIDDEN", "Bạn không có quyền xem khung giờ đổi lịch của đơn này.");
        }
        var branch = appointment.getBranch();
        var zone = resolveZone(branch);
        var now = nowForZone(zone);
        var today = LocalDate.now(clock.withZone(zone));
        if (date.isBefore(today) || date.isAfter(today.plusDays(BOOKING_DAYS))) {
            return List.of();
        }
        boolean wholeCombo = isComboService(line);
        List<AppointmentSchedule> eligibilitySchedules = resolveTargetSchedulesForChange(line, schedule, wholeCombo);
        List<AppointmentSchedule> targetSchedules = perStage ? List.of(schedule) : eligibilitySchedules;
        List<AppointmentDetail> targetDetails = new ArrayList<>();
        for (AppointmentSchedule targetSchedule : targetSchedules) {
            var targetDetail = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(targetSchedule.getId())
                    .stream().findFirst().orElse(null);
            if (targetDetail == null || !List.of("PENDING", "CONFIRMED").contains(targetDetail.getStatus())) {
                return List.of();
            }
            targetDetails.add(targetDetail);
        }
        if (targetDetails.isEmpty()) {
            return List.of();
        }
        var originalDetail = targetDetails.get(0);
        if (dutySubstitution) {
            var origDate = originalDetail.getStartsAt().atZoneSameInstant(zone).toLocalDate();
            if (!origDate.equals(date)) {
                return List.of();
            }
        }
        List<List<Barber>> stageBarberLists = eligibilitySchedules.stream()
                .map(s -> serviceStageRepository.findEligibleBarbers(s.getServiceStage().getId()))
                .toList();
        List<Barber> candidates = intersectEligibleBarbers(stageBarberLists).stream()
                .filter(b -> "ACTIVE".equalsIgnoreCase(b.getStatus())
                        && b.getBranch() != null && Objects.equals(b.getBranch().getId(), branch.getId()))
                .filter(b -> targetBarberId == null || targetBarberId.equals(b.getId()))
                .filter(b -> !dutySubstitution || scheduleService.isDutySubstitution(
                        branch.getId(), date, originalDetail.getBarber().getId(), b.getId()))
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        var allOwnDetails = appointmentDetailRepository.findForAppointment(appointment.getId()).stream()
                .filter(d -> List.of("PENDING", "CONFIRMED").contains(d.getStatus()))
                .toList();
        boolean hasMultipleServices = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointment.getId()).size() > 1;
        var available = new java.util.TreeMap<OffsetDateTime, TimeSlotDto>();
        for (int mins = 6 * 60; mins <= 23 * 60 + 30; mins += SLOT_STEP_MINUTES) {
            LocalTime candidateTime = LocalTime.of(mins / 60, mins % 60);
            OffsetDateTime newStart = date.atTime(candidateTime).atZone(zone).toOffsetDateTime();
            if (!newStart.isAfter(now)) {
                continue;
            }
            Duration shift = Duration.between(schedule.getStartsAt(), newStart);
            List<OffsetDateTime> shiftedStarts = new ArrayList<>(targetSchedules.size());
            List<OffsetDateTime> shiftedEnds = new ArrayList<>(targetSchedules.size());
            boolean rangeValid = true;
            for (AppointmentSchedule targetSchedule : targetSchedules) {
                OffsetDateTime sStart = targetSchedule.getStartsAt().plus(shift);
                OffsetDateTime sEnd = targetSchedule.getEndsAt().plus(shift);
                if (sStart.isBefore(now) || sStart.isAfter(now.plusDays(BOOKING_DAYS))) {
                    rangeValid = false;
                    break;
                }
                if (dutySubstitution && !sEnd.minusNanos(1).atZoneSameInstant(zone).toLocalDate().equals(date)) {
                    rangeValid = false;
                    break;
                }
                shiftedStarts.add(sStart);
                shiftedEnds.add(sEnd);
            }
            if (!rangeValid) {
                continue;
            }
            if (!perStage) {
                try {
                    if (targetSchedules.size() == 1) {
                        validateSiblingStageOrdering(line.getId(), schedule, shiftedStarts.get(0), shiftedEnds.get(0));
                    } else {
                        validateShiftedGroupAgainstNonActiveSiblings(line.getId(), targetSchedules, shiftedStarts, shiftedEnds);
                    }
                } catch (BookingException ignored) {
                    continue;
                }
            }
            boolean sameTime = newStart.isEqual(originalDetail.getStartsAt());
            for (Barber candidate : candidates) {
                if (!perStage && !hasMultipleServices && sameTime && candidate.getId().equals(originalDetail.getBarber().getId())) {
                    continue;
                }
                boolean fitsAll = true;
                for (int i = 0; i < targetSchedules.size(); i++) {
                    if (!isBarberAvailableForShiftedStage(branch.getId(), candidate.getId(),
                            shiftedStarts.get(i), shiftedEnds.get(i), allOwnDetails, dutySubstitution)) {
                        fitsAll = false;
                        break;
                    }
                }
                if (fitsAll) {
                    OffsetDateTime totalEnd = shiftedEnds.get(shiftedEnds.size() - 1);
                    available.putIfAbsent(newStart, TimeSlotDto.builder()
                            .startsAt(newStart)
                            .endsAt(totalEnd)
                            .startTime(candidateTime)
                            .endTime(totalEnd.atZoneSameInstant(zone).toLocalTime())
                            .available(true)
                            .build());
                    break;
                }
            }
        }
        return new ArrayList<>(available.values());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentChangeView> getLatestAppointmentChanges(List<Long> appointmentIds) {
        if (appointmentIds.isEmpty()) return List.of();
        return proposals.findLatestForAppointments(appointmentIds).stream().map(p -> {
            var stage = p.getDetail().getAppointmentSchedule();
            var appointment = stage.getAppointmentService().getAppointment();
            var zone = resolveZone(appointment.getBranch());
            String status = p.getStatus();
            if ("PENDING".equals(status) && !List.of("PENDING", "CONFIRMED").contains(p.getDetail().getStatus())) status = "CANCELLED";
            var appService = stage.getAppointmentService();
            String displayLabel = isComboService(appService)
                    ? "Gói Combo: " + appService.getServiceNameSnapshot() + " (trọn gói)"
                    : stage.getServiceStage().getName();
            return new AppointmentChangeView(p.getId(), appointment.getId(), p.getDetail().getId(),
                    displayLabel, p.getOriginalBarber().getAccount().getFullName(),
                    p.getProposedBarber().getAccount().getFullName(), p.getOriginalStart().atZoneSameInstant(zone).toOffsetDateTime(),
                    p.getProposedStart().atZoneSameInstant(zone).toOffsetDateTime(), p.getNote(), status);
        }).toList();
    }

    private void cancelPendingProposals(Long detailId, OffsetDateTime now) {
        proposals.findByDetailIdAndStatus(detailId, "PENDING")
                .forEach(p -> { p.setStatus("CANCELLED"); p.setResolvedAt(now); });
    }

    @Override
    @Transactional
    public AppointmentViewDto rescheduleSchedule(RescheduleRequestDto request, Long actorCustomerId, boolean isAdmin) {
        return rescheduleSchedule(request, actorCustomerId, isAdmin, false);
    }

    private AppointmentViewDto rescheduleSchedule(RescheduleRequestDto request, Long actorCustomerId, boolean isAdmin,
                                                   boolean approvedDutySubstitution) {
        if (request == null || request.getAppointmentScheduleId() == null || request.getNewDate() == null || request.getNewStartTime() == null) {
            throw new BookingException("INVALID_RESCHEDULE", "Schedule, new date, and new start time are required");
        }
        validateSlotGridAlignment(request.getNewStartTime());
        if (request.getReason() != null && request.getReason().length() > 400) {
            throw new BookingException("INVALID_REQUEST", "Lý do đổi lịch tối đa 400 ký tự.");
        }

        AppointmentSchedule schedule = appointmentScheduleRepository.findById(request.getAppointmentScheduleId())
                .orElseThrow(() -> new BookingException("SCHEDULE_NOT_FOUND", "Appointment schedule not found"));
        AppointmentService appointmentService = schedule.getAppointmentService();
        Appointment appointment = appointmentService.getAppointment();
        Branch branch = appointment.getBranch();
        branchRepository.findByIdForUpdate(branch.getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."));
        var latestSchedule=refreshDto(appointmentScheduleRepository.findById(schedule.getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), AppointmentScheduleDto::convertToDto);
        if (!List.of("PENDING","CONFIRMED").contains(latestSchedule.getStatus()))
            throw new BookingException("SCHEDULE_IMMUTABLE", "Only pending or confirmed work can be rescheduled");
        ZoneId zone = resolveZone(branch);
        OffsetDateTime now = nowForZone(zone);

        if (!isAdmin && (actorCustomerId == null || !Objects.equals(appointment.getCustomer().getId(), actorCustomerId))) {
            throw new BookingException("FORBIDDEN", "You do not have permission to reschedule this appointment");
        }
        if ("COMPLETED".equalsIgnoreCase(schedule.getStatus()) || "CANCELLED".equalsIgnoreCase(schedule.getStatus())) {
            throw new BookingException("SCHEDULE_IMMUTABLE", "Completed or cancelled schedules cannot be rescheduled");
        }

        int noticeMinutes = appointment.getCancelNoticeMinutes() != null ? appointment.getCancelNoticeMinutes() : 120;
        if (!isAdmin && now.plusMinutes(noticeMinutes).isAfter(schedule.getStartsAt())) {
            throw new BookingException("NOTICE_WINDOW_VIOLATION", "Rescheduling requires at least " + noticeMinutes + " minutes notice before start time");
        }

        boolean wholeCombo = isComboService(appointmentService);
        List<AppointmentSchedule> targetSchedules = resolveTargetSchedulesForChange(appointmentService, schedule, wholeCombo);
        List<AppointmentDetail> targetDetails = new ArrayList<>();
        for (AppointmentSchedule targetSchedule : targetSchedules) {
            List<AppointmentDetail> schDetails = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(targetSchedule.getId());
            if (schDetails.isEmpty()) {
                throw new BookingException("DETAIL_NOT_FOUND", "Appointment detail not found for schedule");
            }
            AppointmentDetail schDetail = schDetails.get(0);
            if (!List.of("PENDING", "CONFIRMED").contains(schDetail.getStatus()) || !schDetail.getStartsAt().isAfter(now)) {
                throw new BookingException("SCHEDULE_IMMUTABLE", "Chỉ có thể đổi lịch khi toàn bộ công đoạn chưa bắt đầu.");
            }
            targetDetails.add(schDetail);
        }

        List<AppointmentDetail> details = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(schedule.getId());
        if (details.isEmpty()) {
            throw new BookingException("DETAIL_NOT_FOUND", "Appointment detail not found for schedule");
        }
        AppointmentDetail detail = details.get(0);
        Barber oldBarber = detail.getBarber();

        int durationMinutes = (int) Duration.between(schedule.getStartsAt(), schedule.getEndsAt()).toMinutes();
        if (durationMinutes <= 0) {
            durationMinutes = schedule.getServiceStage().getEstimatedDurationMinutes();
        }
        OffsetDateTime newStartsAt = request.getNewDate().atTime(request.getNewStartTime()).atZone(zone).toOffsetDateTime();
        Duration shift = Duration.between(schedule.getStartsAt(), newStartsAt);

        List<OffsetDateTime> shiftedStarts = new ArrayList<>();
        List<OffsetDateTime> shiftedEnds = new ArrayList<>();
        for (AppointmentSchedule targetSchedule : targetSchedules) {
            OffsetDateTime sStart = targetSchedule.getStartsAt().plus(shift);
            OffsetDateTime sEnd = targetSchedule.getEndsAt().plus(shift);
            if (!sEnd.isAfter(sStart)) {
                sEnd = sStart.plusMinutes(targetSchedule.getServiceStage().getEstimatedDurationMinutes());
            }
            validateScheduleTimeRange(sStart, now);
            shiftedStarts.add(sStart);
            shiftedEnds.add(sEnd);
        }

        if (targetSchedules.size() == 1) {
            validateSiblingStageOrdering(appointmentService.getId(), schedule, shiftedStarts.get(0), shiftedEnds.get(0));
        } else {
            validateShiftedGroupAgainstNonActiveSiblings(appointmentService.getId(), targetSchedules, shiftedStarts, shiftedEnds);
        }

        Long targetBarberId = request.getNewBarberId() != null ? request.getNewBarberId() : oldBarber.getId();
        if (newStartsAt.isEqual(detail.getStartsAt()) && Objects.equals(targetBarberId, oldBarber.getId())) {
            throw new BookingException("INVALID_RESCHEDULE", "Lịch mới trùng với thợ và khung giờ hiện tại.");
        }
        Set<Long> lockIds = new TreeSet<>();
        for (AppointmentDetail targetDetail : targetDetails) {
            lockIds.add(targetDetail.getBarber().getId());
        }
        lockIds.add(targetBarberId);

        List<Barber> lockedBarbers = barberRepository.findAllByIdInOrderByIdAscForUpdate(lockIds);

        Barber targetBarber = null;
        for (Barber b : lockedBarbers) {
            if (Objects.equals(b.getId(), targetBarberId)) {
                targetBarber = b;
                break;
            }
        }
        if (targetBarber == null || !"ACTIVE".equalsIgnoreCase(targetBarber.getStatus())) {
            throw new BookingException("BARBER_UNAVAILABLE", "Selected barber is not active");
        }
        if (!Objects.equals(targetBarber.getBranch().getId(), branch.getId())) {
            throw new BookingException("BRANCH_MISMATCH", "Selected barber does not belong to this branch");
        }
        for (AppointmentSchedule targetSchedule : targetSchedules) {
            if (serviceStageRepository.findEligibleBarbers(targetSchedule.getServiceStage().getId()).stream()
                    .noneMatch(b -> b.getId().equals(targetBarberId))) {
                throw new BookingException("BARBER_UNAVAILABLE",
                        wholeCombo ? "Thợ đã chọn không đủ chuyên môn cho toàn bộ công đoạn của gói Combo."
                                : "Selected barber is not eligible for this service");
            }
        }

        boolean dutySubstitution = approvedDutySubstitution;
        for (int i = 0; i < targetSchedules.size(); i++) {
            OffsetDateTime sStart = shiftedStarts.get(i);
            OffsetDateTime sEnd = shiftedEnds.get(i);
            AppointmentDetail targetDetail = targetDetails.get(i);
            LocalDate sDate = sStart.atZoneSameInstant(zone).toLocalDate();
            boolean stageDutySub = dutySubstitution
                    && sDate.equals(sEnd.minusNanos(1).atZoneSameInstant(zone).toLocalDate())
                    && scheduleService.isDutySubstitution(branch.getId(), sDate, targetDetail.getBarber().getId(), targetBarberId);
            if (!isBarberAvailableForShiftedStage(branch.getId(), targetBarberId, sStart, sEnd, targetDetails, stageDutySub)) {
                List<TimeSlotDto> refreshed = computeSlotsForCandidates(
                        branch,
                        List.of(targetBarber),
                        targetBarber.getId(),
                        request.getNewDate(),
                        durationMinutes,
                        detail.getId(),
                        zone);
                throw new BookingConflictException("Selected new time slot conflicts with another booking or schedule", refreshed);
            }
        }

        // Dịch tiến (shift > 0) cập nhật từ công đoạn cuối về đầu; dịch lùi cập nhật từ đầu đến cuối để tránh tự đè lock cùng thợ.
        boolean reverseOrder = shift.isPositive();
        for (int step = 0; step < targetSchedules.size(); step++) {
            int i = reverseOrder ? (targetSchedules.size() - 1 - step) : step;
            AppointmentSchedule targetSchedule = targetSchedules.get(i);
            AppointmentDetail targetDetail = targetDetails.get(i);
            OffsetDateTime sStart = shiftedStarts.get(i);
            OffsetDateTime sEnd = shiftedEnds.get(i);
            LocalDate sDate = sStart.atZoneSameInstant(zone).toLocalDate();
            boolean stageDutySub = dutySubstitution
                    && sDate.equals(sEnd.minusNanos(1).atZoneSameInstant(zone).toLocalDate())
                    && scheduleService.isDutySubstitution(branch.getId(), sDate, targetDetail.getBarber().getId(), targetBarberId);

            targetSchedule.setStartsAt(sStart);
            targetSchedule.setEndsAt(sEnd);
            if (request.getReason() != null && !request.getReason().isBlank()) {
                targetSchedule.setNote(request.getReason().trim());
            }
            targetSchedule.setUpdatedAt(now);
            appointmentScheduleRepository.saveAndFlush(targetSchedule);

            targetDetail.setBarber(targetBarber);
            targetDetail.setStartsAt(sStart);
            targetDetail.setEndsAt(sEnd);
            targetDetail.setUpdatedAt(now);
            if (!isAdmin && request.getNewBarberId() != null) targetDetail.setBarberRequested(true);
            targetDetail = appointmentDetailRepository.saveAndFlush(targetDetail);

            reserveAppointmentDetail(targetDetail.getId(), stageDutySub);
            cancelPendingProposals(targetDetail.getId(), now);

            cancelPendingNotifications(targetSchedule.getId(), now);
            enqueueNotification(targetSchedule, appointment, "CHANGED", now);
        }

        if (wholeCombo) {
            appointmentService.setPricingBarber(targetBarber);
            appointmentService.setUpdatedAt(now);
            appointmentServiceRepository.save(appointmentService);
        }

        appointment.setUpdatedAt(now);
        appointmentRepository.save(appointment);

        return mapToAppointmentView(appointment);
    }

    @Override
    @Transactional
    public AppointmentViewDto rescheduleAppointment(Long appointmentId, LocalDate newDate,
                                                    List<RescheduleItemRequest> items,
                                                    String reason, Long actorCustomerId, boolean isAdmin) {
        if (appointmentId == null || newDate == null || items == null || items.isEmpty()) {
            throw new BookingException("INVALID_RESCHEDULE", "Thiếu thông tin ngày hoặc khung giờ cần đổi.");
        }
        if (reason != null && reason.length() > 400) {
            throw new BookingException("INVALID_REQUEST", "Ghi chú tối đa 400 ký tự.");
        }

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Không tìm thấy lịch hẹn."));
        Branch branch = appointment.getBranch();
        branchRepository.findByIdForUpdate(branch.getId())
                .orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        entityManager.refresh(appointment);

        if (!isAdmin && (actorCustomerId == null || !Objects.equals(appointment.getCustomer().getId(), actorCustomerId))) {
            throw new BookingException("FORBIDDEN", "Bạn không có quyền đổi lịch hẹn này.");
        }
        if ("CANCELLED".equalsIgnoreCase(appointment.getStatus()) || "COMPLETED".equalsIgnoreCase(appointment.getStatus())) {
            throw new BookingException("INVALID_STATE", "Không thể đổi lịch hẹn đã hoàn thành hoặc đã hủy.");
        }

        ZoneId zone = resolveZone(branch);
        OffsetDateTime now = nowForZone(zone);
        scheduleService.expireBookingHolds(branch.getId());

        record StageMove(AppointmentService line, AppointmentSchedule schedule, AppointmentDetail detail,
                         Barber targetBarber, OffsetDateTime newStart, OffsetDateTime newEnd, boolean barberChanged) {}

        List<StageMove> moves = new ArrayList<>();
        Set<Long> lockBarberIds = new TreeSet<>();
        Set<Long> seenScheduleIds = new LinkedHashSet<>();

        for (RescheduleItemRequest item : items) {
            if (item == null || item.appointmentScheduleId() == null || item.newStartTime() == null) {
                throw new BookingException("INVALID_RESCHEDULE", "Vui lòng chọn đầy đủ khung giờ cho tất cả dịch vụ và công đoạn.");
            }
            validateSlotGridAlignment(item.newStartTime());
            AppointmentSchedule s = appointmentScheduleRepository.findById(item.appointmentScheduleId())
                    .orElseThrow(() -> new BookingException("SCHEDULE_NOT_FOUND", "Không tìm thấy lịch trình dịch vụ."));
            AppointmentService line = s.getAppointmentService();
            if (!Objects.equals(line.getAppointment().getId(), appointment.getId())) {
                throw new BookingException("FORBIDDEN", "Dịch vụ không thuộc lịch hẹn này.");
            }
            if (!seenScheduleIds.add(s.getId())) {
                throw new BookingException("INVALID_RESCHEDULE", "Không thể trùng lặp công đoạn trong yêu cầu đổi lịch.");
            }
            boolean wholeCombo = isComboService(line);
            List<AppointmentSchedule> eligibilitySchedules = resolveTargetSchedulesForChange(line, s, wholeCombo);
            List<List<Barber>> stageBarbers = eligibilitySchedules.stream()
                    .map(es -> serviceStageRepository.findEligibleBarbers(es.getServiceStage().getId()))
                    .toList();
            List<Barber> commonEligible = intersectEligibleBarbers(stageBarbers);

            AppointmentDetail d = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(s.getId())
                    .stream().findFirst()
                    .orElseThrow(() -> new BookingException("DETAIL_NOT_FOUND", "Không tìm thấy phân công thợ."));
            if (!List.of("PENDING", "CONFIRMED").contains(d.getStatus())) {
                throw new BookingException("INVALID_STATE", "Chỉ có thể đổi lịch cho công đoạn chưa bắt đầu.");
            }
            if (!isAdmin) {
                int notice = appointment.getCancelNoticeMinutes() != null ? appointment.getCancelNoticeMinutes() : 120;
                if (now.plusMinutes(notice).isAfter(s.getStartsAt())) {
                    throw new BookingException("NOTICE_WINDOW_VIOLATION",
                            "Cần báo trước ít nhất " + notice + " phút trước giờ hẹn để đổi lịch.");
                }
            }
            long durationMinutes = Duration.between(s.getStartsAt(), s.getEndsAt()).toMinutes();
            OffsetDateTime sStart = newDate.atTime(item.newStartTime()).atZone(zone).toOffsetDateTime();
            OffsetDateTime sEnd = sStart.plusMinutes(durationMinutes);
            validateScheduleTimeRange(sStart, now);
            if (!sStart.atZoneSameInstant(zone).toLocalDate().equals(newDate)) {
                throw new BookingException("SAME_DAY_REQUIRED", "Tất cả dịch vụ trong cùng lịch hẹn phải nằm trong cùng một ngày.");
            }

            Barber targetBarber = item.newBarberId() != null
                    ? barberRepository.findById(item.newBarberId())
                        .orElseThrow(() -> new BookingException("BARBER_NOT_FOUND", "Không tìm thấy thợ đã chọn."))
                    : d.getBarber();
            if (!"ACTIVE".equalsIgnoreCase(targetBarber.getStatus())
                    || !Objects.equals(targetBarber.getBranch().getId(), branch.getId())) {
                throw new BookingException("BARBER_UNAVAILABLE", "Thợ đã chọn không hoạt động tại chi nhánh này.");
            }
            boolean eligible = commonEligible.stream().anyMatch(b -> b.getId().equals(targetBarber.getId()));
            if (!eligible) {
                throw new BookingException("BARBER_UNAVAILABLE",
                        wholeCombo ? "Thợ đã chọn không đủ chuyên môn cho toàn bộ gói Combo."
                                : "Thợ đã chọn không đủ chuyên môn cho dịch vụ này.");
            }
            lockBarberIds.add(d.getBarber().getId());
            lockBarberIds.add(targetBarber.getId());
            moves.add(new StageMove(line, s, d, targetBarber, sStart, sEnd, !Objects.equals(d.getBarber().getId(), targetBarber.getId())));
        }

        // Đảm bảo request bao phủ toàn bộ công đoạn đang mở (PENDING/CONFIRMED) của lịch hẹn (chống giả mạo F12 gửi thiếu công đoạn)
        long activeDetailCount = appointmentDetailRepository.findForAppointment(appointment.getId()).stream()
                .filter(d -> List.of("PENDING", "CONFIRMED").contains(d.getStatus()))
                .count();
        if (moves.size() != activeDetailCount) {
            throw new BookingException("INVALID_RESCHEDULE", "Vui lòng chọn đầy đủ khung giờ cho tất cả dịch vụ và công đoạn trong lịch hẹn.");
        }

        // Kiểm tra xem khách có thay đổi ít nhất 1 thông tin (ngày, thợ hoặc giờ) so với chính lịch hiện tại hay không
        boolean hasAnyChange = moves.stream().anyMatch(m -> m.barberChanged()
                || !m.newStart().truncatedTo(java.time.temporal.ChronoUnit.MINUTES)
                        .isEqual(m.schedule().getStartsAt().truncatedTo(java.time.temporal.ChronoUnit.MINUTES)));
        if (!hasAnyChange) {
            throw new BookingException("NO_CHANGE", "Lịch mới đang trùng hoàn toàn với lịch hiện tại (cùng ngày, thợ và khung giờ). Vui lòng chọn thay đổi khác.");
        }

        // Kiểm tra quy tắc trong từng gói Combo: 1 Combo = 1 Thợ & đúng thứ tự + khoảng chờ minimumGapMinutes
        Map<Long, List<StageMove>> movesByLine = new LinkedHashMap<>();
        for (StageMove m : moves) {
            movesByLine.computeIfAbsent(m.line().getId(), k -> new ArrayList<>()).add(m);
        }
        for (List<StageMove> lineMoves : movesByLine.values()) {
            AppointmentService line = lineMoves.get(0).line();
            lineMoves.sort(Comparator.comparing(m -> m.schedule().getServiceStage().getSequenceOrder()));
            if (isComboService(line)) {
                Set<Long> comboBarberIds = lineMoves.stream().map(m -> m.targetBarber().getId()).collect(java.util.stream.Collectors.toSet());
                if (comboBarberIds.size() > 1) {
                    throw new BookingException("COMBO_SINGLE_BARBER_REQUIRED",
                            "Mỗi gói Combo chỉ do một thợ duy nhất đảm nhiệm toàn bộ các công đoạn.");
                }
            }
            for (int i = 1; i < lineMoves.size(); i++) {
                StageMove prev = lineMoves.get(i - 1);
                StageMove curr = lineMoves.get(i);
                int minGap = curr.schedule().getServiceStage().getMinimumGapMinutes() != null
                        ? curr.schedule().getServiceStage().getMinimumGapMinutes() : 0;
                long actualGap = Duration.between(prev.newEnd(), curr.newStart()).toMinutes();
                if (actualGap < minGap) {
                    throw new BookingException("MIN_GAP_VIOLATION",
                            "Công đoạn \"" + curr.schedule().getServiceStage().getName()
                                    + "\" phải bắt đầu sau công đoạn trước ít nhất " + minGap + " phút.");
                }
            }
        }

        // Kiểm tra các khung giờ mới trong cùng lịch hẹn không đè lên nhau
        List<StageMove> chrono = new ArrayList<>(moves);
        chrono.sort(Comparator.comparing(StageMove::newStart).thenComparing(StageMove::newEnd));
        for (int i = 1; i < chrono.size(); i++) {
            if (chrono.get(i).newStart().isBefore(chrono.get(i - 1).newEnd())) {
                throw new BookingException("STAGE_TIME_OVERLAP",
                        "Các dịch vụ/công đoạn mới chọn đang bị trùng khung giờ với nhau. Vui lòng chọn giờ nối tiếp nhau.");
            }
        }

        // Kiểm tra không trùng với đơn hàng KHÁC của cùng khách hàng
        for (StageMove m : chrono) {
            validateNoCustomerOverlap(appointment.getCustomer().getId(), appointment.getId(), m.newStart(), m.newEnd());
        }

        // Khóa thợ theo thứ tự ID tăng dần (chống Deadlock)
        barberRepository.findAllByIdInOrderByIdAscForUpdate(lockBarberIds);

        // Tạm nhả toàn bộ slot cũ của chính lịch hẹn này trong transaction (nếu lỗi sẽ rollback tự động!)
        Map<Long, String> originalDetailStatuses = new HashMap<>();
        for (StageMove m : moves) {
            originalDetailStatuses.put(m.detail().getId(), m.detail().getStatus());
            m.detail().setStatus("CANCELLED");
            appointmentDetailRepository.saveAndFlush(m.detail());
            scheduleService.releaseBooking(m.detail().getId());
        }
        entityManager.flush();

        // Kiểm tra từng slot mới với lịch làm việc của thợ & các khách khác (kèm chống trùng trong chính request)
        Map<Long, List<TimeInterval>> reservedNow = new HashMap<>();
        for (StageMove m : moves) {
            if (!isBarberFreeForInterval(branch, m.targetBarber(), newDate, m.newStart(), m.newEnd(), m.detail().getId(), zone)
                    || overlapsInMemory(reservedNow.get(m.targetBarber().getId()), m.newStart(), m.newEnd())) {
                throw new BookingException("SLOT_UNAVAILABLE",
                        "Thợ " + (m.targetBarber().getAccount() != null ? m.targetBarber().getAccount().getFullName() : "#" + m.targetBarber().getId())
                                + " không còn trống vào khung giờ " + m.newStart().atZoneSameInstant(zone).toLocalTime() + ".");
            }
            reservedNow.computeIfAbsent(m.targetBarber().getId(), k -> new ArrayList<>())
                    .add(new TimeInterval(m.newStart(), m.newEnd()));
        }

        // Khôi phục trạng thái, lưu toàn bộ lịch mới và khóa slot mới
        for (StageMove m : moves) {
            m.schedule().setStartsAt(m.newStart());
            m.schedule().setEndsAt(m.newEnd());
            m.schedule().setUpdatedAt(now);
            appointmentScheduleRepository.saveAndFlush(m.schedule());

            m.detail().setStatus(originalDetailStatuses.get(m.detail().getId()));
            m.detail().setBarber(m.targetBarber());
            m.detail().setStartsAt(m.newStart());
            m.detail().setEndsAt(m.newEnd());
            if (m.barberChanged()) {
                m.detail().setBarberRequested(true);
            }
            if (reason != null && !reason.isBlank()) {
                m.detail().setNote(reason.trim());
            }
            m.detail().setUpdatedAt(now);
            appointmentDetailRepository.saveAndFlush(m.detail());

            cancelPendingProposals(m.detail().getId(), now);
            reserveAppointmentDetail(m.detail().getId());
        }

        appointment.setUpdatedAt(now);
        appointmentRepository.saveAndFlush(appointment);
        return mapToAppointmentView(appointment);
    }

    @Override
    @Transactional
    public AppointmentViewDto cancelAppointment(CancelRequestDto request, Long actorCustomerId, boolean isAdmin) {
        if (request == null || request.getAppointmentId() == null) {
            throw new BookingException("INVALID_CANCEL", "Appointment ID is required");
        }
        if (request.getReason() != null && request.getReason().length() > 400) {
            throw new BookingException("INVALID_REQUEST", "Lý do hủy tối đa 400 ký tự.");
        }

        Appointment appointment = appointmentRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Appointment not found: " + request.getAppointmentId()));

        lockAppointment(appointment);
        if (!isAdmin && (actorCustomerId == null || !Objects.equals(appointment.getCustomer().getId(), actorCustomerId))) {
            throw new BookingException("FORBIDDEN", "You do not have permission to cancel this appointment");
        }
        if ("CANCELLED".equalsIgnoreCase(appointment.getStatus())) {
            throw new BookingException("ALREADY_CANCELLED", "Appointment is already cancelled");
        }
        if ("COMPLETED".equals(appointment.getStatus())) {
            throw new BookingException("ALREADY_COMPLETED", "Lịch đã phục vụ xong. Hãy xử lý hoàn tiền trên hóa đơn nếu cần.");
        }

        ZoneId zone = resolveZone(appointment.getBranch());
        OffsetDateTime now = nowForZone(zone);
        List<AppointmentService> appServices = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointment.getId());
        List<AppointmentSchedule> allSchedules = appointmentScheduleRepository.findByAppointmentServiceAppointmentIdOrderByStartsAtAsc(appointment.getId());

        boolean overdue = AppointmentTiming.overdue(appointment.getStatus(), lastEnd(allSchedules), now);
        if (!(isAdmin && overdue) && appointmentDetailRepository.findForAppointment(appointment.getId()).stream()
                .anyMatch(d -> "IN_PROGRESS".equals(d.getStatus()))) {
            throw new BookingException("WORK_IN_PROGRESS", "Cannot cancel work currently in progress; contact the administrator");
        }
        if (!isAdmin && overdue) {
            throw new BookingException("NOTICE_WINDOW_VIOLATION", "Lịch hẹn đã quá giờ kết thúc.");
        }

        OffsetDateTime earliestPendingStart = null;
        for (AppointmentSchedule s : allSchedules) {
            if (!"COMPLETED".equalsIgnoreCase(s.getStatus()) && !"CANCELLED".equalsIgnoreCase(s.getStatus())) {
                if (earliestPendingStart == null || s.getStartsAt().isBefore(earliestPendingStart)) {
                    earliestPendingStart = s.getStartsAt();
                }
            }
        }

        int noticeMinutes = appointment.getCancelNoticeMinutes() != null ? appointment.getCancelNoticeMinutes() : 120;
        if (!isAdmin && earliestPendingStart != null && now.plusMinutes(noticeMinutes).isAfter(earliestPendingStart)) {
            throw new BookingException("NOTICE_WINDOW_VIOLATION", "Cancellation requires at least " + noticeMinutes + " minutes notice before start time");
        }
        if (isAdmin && (request.getReason() == null || request.getReason().isBlank())) {
            throw new BookingException("REASON_REQUIRED", "Cancellation reason is required for admin override");
        }

        String reason = request.getReason() != null && !request.getReason().isBlank()
                ? request.getReason().trim() : "Cancelled by customer";
        cancelRemainingWork(appointment, appServices, allSchedules, reason, now);
        return mapToAppointmentView(appointment);
    }

    private static OffsetDateTime lastEnd(List<AppointmentSchedule> schedules) {
        return schedules.stream().map(AppointmentSchedule::getEndsAt).max(OffsetDateTime::compareTo).orElse(null);
    }

    private void cancelRemainingWork(Appointment appointment, List<AppointmentService> appServices,
                                     List<AppointmentSchedule> allSchedules, String reason, OffsetDateTime now) {
        AppointmentSchedule notificationTarget = null;
        List<Long> partiallyCompletedLines = new ArrayList<>();
        for (AppointmentService appService : appServices) {
            var schedules = allSchedules.stream()
                    .filter(s -> s.getAppointmentService().getId().equals(appService.getId())).toList();
            var completed = schedules.stream().filter(s -> "COMPLETED".equals(s.getStatus())).toList();
            if (!completed.isEmpty() && completed.size() < schedules.size()) {
                if (completed.stream().anyMatch(s -> s.getCommissionBaseAmount() == null)) {
                    throw new BookingException("STAGE_PRICE_REQUIRED", "Cần cấu hình giá cho các công đoạn đã phục vụ trước khi chốt hủy.");
                }
                var servedPrice = completed.stream().map(AppointmentSchedule::getCommissionBaseAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                appService.setAgreedPrice(servedPrice.min(appService.getAgreedPrice()));
                appService.setStatus("COMPLETED");
                appService.setUpdatedAt(now);
                partiallyCompletedLines.add(appService.getId());
            }
            for (AppointmentSchedule schedule : schedules) {
                if ("COMPLETED".equalsIgnoreCase(schedule.getStatus())) {
                    continue;
                }
                if (!"CANCELLED".equalsIgnoreCase(schedule.getStatus())) {
                    schedule.setStatus("CANCELLED");
                    schedule.setUpdatedAt(now);
                    appointmentScheduleRepository.save(schedule);
                    notificationTarget = schedule;
                }
                List<AppointmentDetail> details = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(schedule.getId());
                for (AppointmentDetail detail : details) {
                    if (!"COMPLETED".equalsIgnoreCase(detail.getStatus())) {
                        detail.setStatus("CANCELLED");
                        detail.setUpdatedAt(now);
                        appointmentDetailRepository.saveAndFlush(detail);
                        scheduleService.releaseBooking(detail.getId());
                        cancelPendingProposals(detail.getId(), now);
                    }
                }
                cancelPendingNotifications(schedule.getId(), now);
            }
            if (completed.isEmpty() && !"CANCELLED".equalsIgnoreCase(appService.getStatus())) {
                appService.setStatus("CANCELLED");
                appService.setUpdatedAt(now);
                appointmentServiceRepository.save(appService);
            }
        }

        appointment.setStatus("CANCELLED");
        appointment.setCancelledAt(now);
        appointment.setCancellationReason(reason);
        appointment.setUpdatedAt(now);
        appointmentRepository.saveAndFlush(appointment);
        partiallyCompletedLines.forEach(lineId -> payroll.creditCompletedParts(lineId, now));

        if (notificationTarget != null) {
            enqueueNotification(notificationTarget, appointment, "CANCELLED", now);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canBarberCancelPendingChange(Long detailId, Long barberId) {
        return proposals.countPendingForAssignedBarber(detailId, barberId) > 0;
    }

    @Override
    @Transactional
    public void cancelPendingChangeAsBarber(Long detailId, Long barberId, String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 400) {
            throw new BookingException("BARBER_CANCEL_REASON", "Nhập lý do hủy, tối đa 400 ký tự.");
        }
        var detail = appointmentDetailRepository.findById(detailId)
                .orElseThrow(() -> new BookingException("DETAIL_NOT_FOUND", "Không tìm thấy phân công."));
        var appointment = detail.getAppointmentSchedule().getAppointmentService().getAppointment();
        branchRepository.findByIdForUpdate(appointment.getBranch().getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        if (!canBarberCancelPendingChange(detailId, barberId)) {
            throw new BookingException("BARBER_CANCEL_UNAVAILABLE", "Chỉ thợ phụ trách mới có thể hủy lịch đang chờ khách xác nhận đổi.");
        }
        if (AppointmentTiming.overdue(appointment.getStatus(), appointmentRepository.findLastEnd(appointment.getId()),
                OffsetDateTime.now(clock))) {
            throw new BookingException("CONFIRM_REQUIRED", "Lịch đã quá giờ. Vui lòng xác nhận hủy lịch hẹn.");
        }
        cancelAppointment(CancelRequestDto.builder().appointmentId(appointment.getId())
                .reason("Thợ phụ trách hủy: " + reason.trim()).build(), null, true);
    }

    @Override
    @Transactional
    public void cancelOverdueAsBarber(Long detailId, Long barberId, String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 400) {
            throw new BookingException("BARBER_CANCEL_REASON", "Nhập lý do hủy, tối đa 400 ký tự.");
        }
        var detail = appointmentDetailRepository.findById(detailId)
                .orElseThrow(() -> new BookingException("DETAIL_NOT_FOUND", "Không tìm thấy phân công."));
        var appointment = lockAppointment(detail.getAppointmentSchedule().getAppointmentService().getAppointment());
        entityManager.refresh(detail);
        if (barberId == null || detail.getBarber() == null || !barberId.equals(detail.getBarber().getId())
                || !appointment.getBranch().getId().equals(detail.getBarber().getBranch().getId())) {
            throw new BookingException("FORBIDDEN", "Chỉ thợ phụ trách mới có thể hủy lịch.");
        }
        if (!AppointmentTiming.OPEN.contains(detail.getStatus())
                || !cancelOverdue(appointment, Duration.ZERO, "Thợ phụ trách hủy: " + reason.strip())) {
            throw new BookingException("OVERDUE_UNAVAILABLE", "Lịch chưa quá giờ kết thúc hoặc đã được xử lý.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findExpiredAppointmentIds() {
        return appointmentRepository.findExpiredIds(AppointmentTiming.OPEN,
                OffsetDateTime.now(clock).minus(AppointmentTiming.AUTO_CANCEL_DELAY));
    }

    @Override
    @Transactional
    public boolean cancelIfExpired(Long appointmentId) {
        var appointment = appointmentRepository.findById(appointmentId).orElse(null);
        return appointment != null && cancelOverdue(lockAppointment(appointment), AppointmentTiming.AUTO_CANCEL_DELAY,
                "Hệ thống tự hủy vì lịch chưa hoàn thành sau giờ kết thúc 2 tiếng.");
    }

    // Use the same branch lock as serving, rescheduling and payment. Recheck the deadline under the lock.
    private Appointment lockAppointment(Appointment appointment) {
        branchRepository.findByIdForUpdate(appointment.getBranch().getId())
                .orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        entityManager.refresh(appointment);
        return appointment;
    }

    private boolean cancelOverdue(Appointment appointment, Duration delay, String reason) {
        var now = nowForZone(resolveZone(appointment.getBranch()));
        var schedules = appointmentScheduleRepository.findByAppointmentServiceAppointmentIdOrderByStartsAtAsc(appointment.getId());
        if (!AppointmentTiming.overdue(appointment.getStatus(), lastEnd(schedules), now.minus(delay))) {
            return false;
        }
        var lines = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointment.getId());
        cancelRemainingWork(appointment, lines, schedules, reason, now);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public BookingDraftDto prepareRebookDraft(Long appointmentId, Long customerId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Appointment not found: " + appointmentId));
        if (customerId == null || !Objects.equals(appointment.getCustomer().getId(), customerId)) {
            throw new BookingException("FORBIDDEN", "You do not have permission to rebook this appointment");
        }
        List<AppointmentService> appServices = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointment.getId());
        List<Long> activeServiceIds = new ArrayList<>();
        Long preferredBarberId = null;
        for (AppointmentService appService : appServices) {
            Service svc = appService.getService();
            if (svc != null && "ACTIVE".equalsIgnoreCase(svc.getStatus())) {
                activeServiceIds.add(svc.getId());
            }
            if (preferredBarberId == null && appService.getPricingBarber() != null
                    && "ACTIVE".equalsIgnoreCase(appService.getPricingBarber().getStatus())) {
                preferredBarberId = appService.getPricingBarber().getId();
            }
        }

        return BookingDraftDto.builder()
                .branchId(appointment.getBranch().getId())
                .serviceIds(activeServiceIds)
                .barberId(preferredBarberId)
                .contactName(appointment.getContactName())
                .contactPhone(appointment.getContactPhone())
                .note(appointment.getNote())
                .build();
    }

    private boolean isBarberAvailableForShiftedStage(Long branchId,
                                                     Long barberId,
                                                     OffsetDateTime sStart,
                                                     OffsetDateTime sEnd,
                                                     List<AppointmentDetail> targetDetails,
                                                     boolean dutySubstitution) {
        List<AppointmentDetail> overlapping = targetDetails.stream()
                .filter(d -> d.getBarber() != null && barberId.equals(d.getBarber().getId()))
                .filter(d -> d.getStartsAt().isBefore(sEnd) && d.getEndsAt().isAfter(sStart))
                .sorted(Comparator.comparing(AppointmentDetail::getStartsAt))
                .toList();
        if (overlapping.isEmpty()) {
            return scheduleService.isBookingIntervalAvailable(
                    new ScheduleRequests.AvailabilityCheck(branchId, barberId, sStart, sEnd, null),
                    dutySubstitution);
        }
        if (overlapping.size() == 1) {
            return scheduleService.isBookingIntervalAvailable(
                    new ScheduleRequests.AvailabilityCheck(branchId, barberId, sStart, sEnd, overlapping.get(0).getId()),
                    dutySubstitution);
        }
        OffsetDateTime cursor = sStart;
        for (int i = 0; i < overlapping.size(); i++) {
            AppointmentDetail current = overlapping.get(i);
            OffsetDateTime segEnd = (i + 1 < overlapping.size())
                    ? overlapping.get(i + 1).getStartsAt()
                    : sEnd;
            if (segEnd.isAfter(sEnd)) {
                segEnd = sEnd;
            }
            if (segEnd.isAfter(cursor)) {
                if (!scheduleService.isBookingIntervalAvailable(
                        new ScheduleRequests.AvailabilityCheck(branchId, barberId, cursor, segEnd, current.getId()),
                        dutySubstitution)) {
                    return false;
                }
                cursor = segEnd;
            }
        }
        return true;
    }

    private boolean isComboService(AppointmentService line) {
        return line != null && line.getService() != null && Boolean.TRUE.equals(line.getService().getIsCombo());
    }

    private List<AppointmentSchedule> resolveTargetSchedulesForChange(AppointmentService line,
                                                                      AppointmentSchedule anchorSchedule,
                                                                      boolean wholeCombo) {
        if (!wholeCombo) {
            return List.of(anchorSchedule);
        }
        List<AppointmentSchedule> all = appointmentScheduleRepository.findByAppointmentServiceIdOrderByStartsAtAsc(line.getId());
        for (AppointmentSchedule s : all) {
            if ("IN_PROGRESS".equalsIgnoreCase(s.getStatus())) {
                throw new BookingException("WORK_IN_PROGRESS", "Gói Combo đang được phục vụ, không thể đổi lịch.");
            }
            List<AppointmentDetail> dList = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(s.getId());
            if (dList.stream().anyMatch(d -> "IN_PROGRESS".equalsIgnoreCase(d.getStatus()))) {
                throw new BookingException("WORK_IN_PROGRESS", "Gói Combo đang được phục vụ, không thể đổi lịch.");
            }
        }
        List<AppointmentSchedule> active = all.stream()
                .filter(s -> List.of("PENDING", "CONFIRMED").contains(s.getStatus()))
                .toList();
        return active.isEmpty() ? List.of(anchorSchedule) : active;
    }

    private void validateShiftedGroupAgainstNonActiveSiblings(Long appointmentServiceId,
                                                              List<AppointmentSchedule> shiftedSchedules,
                                                              List<OffsetDateTime> shiftedStarts,
                                                              List<OffsetDateTime> shiftedEnds) {
        Set<Long> shiftedIds = new HashSet<>();
        for (AppointmentSchedule s : shiftedSchedules) {
            shiftedIds.add(s.getId());
        }
        List<AppointmentSchedule> siblings = appointmentScheduleRepository.findByAppointmentServiceIdOrderByStartsAtAsc(appointmentServiceId);
        for (int i = 0; i < shiftedSchedules.size(); i++) {
            AppointmentSchedule current = shiftedSchedules.get(i);
            OffsetDateTime newStartsAt = shiftedStarts.get(i);
            OffsetDateTime newEndsAt = shiftedEnds.get(i);
            int currentSeq = current.getServiceStage().getSequenceOrder();
            int currentMinGap = current.getServiceStage().getMinimumGapMinutes() != null ? current.getServiceStage().getMinimumGapMinutes() : 0;
            for (AppointmentSchedule sibling : siblings) {
                if (shiftedIds.contains(sibling.getId()) || "CANCELLED".equalsIgnoreCase(sibling.getStatus())) {
                    continue;
                }
                int siblingSeq = sibling.getServiceStage().getSequenceOrder();
                if (siblingSeq < currentSeq) {
                    long gap = Duration.between(sibling.getEndsAt(), newStartsAt).toMinutes();
                    if (gap < currentMinGap) {
                        throw new BookingException("MIN_GAP_VIOLATION", "New time must be at least " + currentMinGap + " minutes after previous stage");
                    }
                } else if (siblingSeq > currentSeq) {
                    int nextMinGap = sibling.getServiceStage().getMinimumGapMinutes() != null ? sibling.getServiceStage().getMinimumGapMinutes() : 0;
                    long gap = Duration.between(newEndsAt, sibling.getStartsAt()).toMinutes();
                    if (gap < nextMinGap) {
                        throw new BookingException("MIN_GAP_VIOLATION", "New time conflicts with minimum gap required before the next stage");
                    }
                }
            }
        }
    }

    private void validateSiblingStageOrdering(Long appointmentServiceId,
                                              AppointmentSchedule current,
                                              OffsetDateTime newStartsAt,
                                              OffsetDateTime newEndsAt) {
        List<AppointmentSchedule> siblings = appointmentScheduleRepository.findByAppointmentServiceIdOrderByStartsAtAsc(appointmentServiceId);
        int currentSeq = current.getServiceStage().getSequenceOrder();
        int currentMinGap = current.getServiceStage().getMinimumGapMinutes() != null ? current.getServiceStage().getMinimumGapMinutes() : 0;

        for (AppointmentSchedule sibling : siblings) {
            if (Objects.equals(sibling.getId(), current.getId()) || "CANCELLED".equalsIgnoreCase(sibling.getStatus())) {
                continue;
            }
            int siblingSeq = sibling.getServiceStage().getSequenceOrder();
            if (siblingSeq < currentSeq) {
                long gap = Duration.between(sibling.getEndsAt(), newStartsAt).toMinutes();
                if (gap < currentMinGap) {
                    throw new BookingException("MIN_GAP_VIOLATION", "New time must be at least " + currentMinGap + " minutes after previous stage");
                }
            } else if (siblingSeq > currentSeq) {
                int nextMinGap = sibling.getServiceStage().getMinimumGapMinutes() != null ? sibling.getServiceStage().getMinimumGapMinutes() : 0;
                long gap = Duration.between(newEndsAt, sibling.getStartsAt()).toMinutes();
                if (gap < nextMinGap) {
                    throw new BookingException("MIN_GAP_VIOLATION", "New time conflicts with minimum gap required before the next stage");
                }
            }
        }
    }

    private void cancelPendingNotifications(Long scheduleId, OffsetDateTime now) {
        List<Notification> pending = notificationRepository.findByAppointmentScheduleIdAndStatus(scheduleId, "PENDING");
        for (Notification n : pending) {
            notificationService.cancel(n.getId());
        }
    }

    private boolean matchesCustomerTab(AppointmentViewDto view, String tab) {
        if ("ALL".equals(tab) || tab.isEmpty()) {
            return true;
        }
        String st = view.getStatus() == null ? "" : view.getStatus().toUpperCase(Locale.ROOT);
        if ("UPCOMING".equals(tab)) {
            return view.isUpcoming();
        }
        if ("OVERDUE".equals(tab)) {
            return view.isOverdue();
        }
        if ("COMPLETED".equals(tab)) {
            return "COMPLETED".equals(st);
        }
        if ("CANCELLED".equals(tab)) {
            return "CANCELLED".equals(st) || "NO_SHOW".equals(st);
        }
        return st.equals(tab);
    }

    private boolean matchesKeyword(AppointmentViewDto view, String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            return true;
        }
        if (view.getAppointmentCode() != null && view.getAppointmentCode().toLowerCase(Locale.ROOT).contains(keyword)) {
            return true;
        }
        if (view.getContactName() != null && view.getContactName().toLowerCase(Locale.ROOT).contains(keyword)) {
            return true;
        }
        if (view.getContactPhone() != null && view.getContactPhone().toLowerCase(Locale.ROOT).contains(keyword)) {
            return true;
        }
        if (view.getPrimaryBarberName() != null && view.getPrimaryBarberName().toLowerCase(Locale.ROOT).contains(keyword)) {
            return true;
        }
        for (String s : view.getServiceNames()) {
            if (s != null && s.toLowerCase(Locale.ROOT).contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsBarber(AppointmentViewDto view, Long barberId) {
        if (Objects.equals(view.getPrimaryBarberId(), barberId)) {
            return true;
        }
        for (AppointmentScheduleViewDto s : view.getSchedules()) {
            if (Objects.equals(s.getBarberId(), barberId)) {
                return true;
            }
        }
        return false;
    }

    private boolean occursOnDate(AppointmentViewDto view, LocalDate date, ZoneId zone) {
        for (AppointmentScheduleViewDto s : view.getSchedules()) {
            if (s.getStartsAt() != null && s.getStartsAt().atZoneSameInstant(zone).toLocalDate().equals(date)) {
                return true;
            }
        }
        return false;
    }

    protected List<TimeSlotDto> computeSlotsForDuration(Branch branch,
                                                        List<Long> serviceIds,
                                                        Long barberId,
                                                        LocalDate date,
                                                        int durationMinutes,
                                                        Long excludeDetailId,
                                                        ZoneId zone) {
        return computeSlotsForCandidates(branch, getEligibleBarbers(branch.getId(), serviceIds),
                barberId, date, durationMinutes, excludeDetailId, zone);
    }

    private List<TimeSlotDto> computeSlotsForCandidates(Branch branch, List<Barber> candidates, Long barberId,
                                                        LocalDate date, int durationMinutes, Long excludeDetailId, ZoneId zone) {
        ZoneId branchZone=ZoneId.of(branch.getTimezone());
        LocalDate today=LocalDate.now(clock.withZone(branchZone));
        if (date==null || date.isBefore(today) || date.isAfter(today.plusDays(14))) return List.of();
        if (barberId!=null) candidates=candidates.stream().filter(b->barberId.equals(b.getId())).toList();
        var available=new java.util.TreeMap<OffsetDateTime,TimeSlotDto>();
        for (Barber candidate:candidates) {
            try {
                var result=scheduleService.getAvailableSlots(new ScheduleRequests.SlotQuery(
                        branch.getId(),candidate.getId(),date,durationMinutes,excludeDetailId));
                for (var slot:result.slots()) available.putIfAbsent(slot.start(),TimeSlotDto.builder()
                        .startsAt(slot.start()).endsAt(slot.end()).startTime(slot.start().atZoneSameInstant(branchZone).toLocalTime())
                        .endTime(slot.end().atZoneSameInstant(branchZone).toLocalTime()).available(true).build());
            } catch (ScheduleException ignored) {
                // Skip candidate if out of branch/window constraints.
            }
        }
        return new ArrayList<>(available.values());
    }

    private void reserveAppointmentDetail(Long detailId) {
        reserveAppointmentDetail(detailId, false);
    }

    private void reserveAppointmentDetail(Long detailId, boolean dutySubstitution) {
        try {
            scheduleService.reserveBooking(detailId, dutySubstitution);
        } catch (ScheduleException ex) {
            throw new BookingConflictException(ex.getMessage(),List.of());
        }
    }

    protected Barber lockAndAssignBarber(Branch branch,
                                         List<Long> serviceIds,
                                         Long requestedBarberId,
                                         OffsetDateTime startsAt,
                                         OffsetDateTime endsAt,
                                         LocalDate date,
                                         int durationMinutes,
                                         ZoneId zone) {
        List<Long> lockIds = new ArrayList<>();
        var eligibleIds=getEligibleBarbers(branch.getId(),serviceIds).stream().map(Barber::getId).toList();
        if (requestedBarberId != null) {
            if (!eligibleIds.contains(requestedBarberId))
                throw new BookingException("BARBER_UNAVAILABLE", "Selected barber is not eligible for these services at this branch");
            lockIds.add(requestedBarberId);
        } else {
            lockIds.addAll(eligibleIds);
        }
        if (lockIds.isEmpty()) {
            throw new BookingException("NO_BARBER", "No active barber available at this branch");
        }
        Collections.sort(lockIds);
        List<Barber> lockedBarbers = barberRepository.findAllByIdInOrderByIdAscForUpdate(lockIds);

        if (requestedBarberId == null) {
            scheduleService.expireBookingHolds(branch.getId());
            lockedBarbers = orderByMonthlyWorkload(lockedBarbers, date, zone, Map.of());
        }

        for (Barber candidate : lockedBarbers) {
            if (!"ACTIVE".equalsIgnoreCase(candidate.getStatus())) {
                continue;
            }
            if (!Objects.equals(candidate.getBranch().getId(), branch.getId())) {
                continue;
            }
            if (isBarberFreeForInterval(branch, candidate, date, startsAt, endsAt, null, zone)) {
                return candidate;
            }
        }

        List<TimeSlotDto> refreshed = computeSlotsForDuration(branch, serviceIds, requestedBarberId, date, durationMinutes, null, zone);
        throw new BookingConflictException("This time slot was just booked by another customer. Please choose another available slot.", refreshed);
    }

    protected boolean isBarberFreeForInterval(Branch branch,
                                              Barber barber,
                                              LocalDate date,
                                              OffsetDateTime startsAt,
                                              OffsetDateTime endsAt,
                                              Long excludeDetailId,
                                              ZoneId zone) {
        return scheduleService.isBookingIntervalAvailable(new ScheduleRequests.AvailabilityCheck(
                branch.getId(),barber.getId(),startsAt,endsAt,excludeDetailId));
    }

    private List<Barber> orderByMonthlyWorkload(List<Barber> candidates, LocalDate date, ZoneId zone,
                                               Map<Long, List<TimeInterval>> reservedInRequest) {
        if (candidates.size() < 2) return candidates;
        var month = date.withDayOfMonth(1);
        var from = month.atStartOfDay(zone).toOffsetDateTime();
        var to = month.plusMonths(1).atStartOfDay(zone).toOffsetDateTime();
        var ids = candidates.stream().map(Barber::getId).toList();
        Map<Long, Long> workload = new HashMap<>();
        for (var slot : appointmentDetailRepository.findBarberServiceTimes(ids, from, to)) {
            workload.merge(slot.getBarberId(), serviceSeconds(slot.getStartsAt(), slot.getEndsAt(), from, to), Long::sum);
        }
        for (var id : ids) {
            for (var reserved : reservedInRequest.getOrDefault(id, List.of())) {
                workload.merge(id, serviceSeconds(reserved.start, reserved.end, from, to), Long::sum);
            }
        }
        var ordered = new ArrayList<>(candidates);
        Collections.shuffle(ordered, RANDOM);
        ordered.sort(Comparator.comparingLong(barber -> workload.getOrDefault(barber.getId(), 0L)));
        return ordered;
    }

    private static long serviceSeconds(OffsetDateTime start, OffsetDateTime end, OffsetDateTime from, OffsetDateTime to) {
        var clippedStart = start.isBefore(from) ? from : start;
        var clippedEnd = end.isAfter(to) ? to : end;
        return Math.max(0, Duration.between(clippedStart, clippedEnd).getSeconds());
    }

    protected boolean overlapsInMemory(List<TimeInterval> intervals, OffsetDateTime start, OffsetDateTime end) {
        if (intervals == null || intervals.isEmpty()) {
            return false;
        }
        for (TimeInterval interval : intervals) {
            if (interval.start.isBefore(end) && interval.end.isAfter(start)) {
                return true;
            }
        }
        return false;
    }

    protected void validateBasicBookingRequest(BookingRequestDto request) {
        if (request == null) {
            throw new BookingException("INVALID_REQUEST", "Booking request is required");
        }
        if (!request.isPolicyAccepted()) {
            throw new BookingException("POLICY_REQUIRED", "You must accept the cancellation policy before confirming");
        }
        if (request.getContactName() == null || request.getContactName().isBlank()) {
            throw new BookingException("CONTACT_NAME_REQUIRED", "Contact name is required");
        }
        if (request.getContactName().trim().length() > 100) {
            throw new BookingException("INVALID_CONTACT_NAME", "Họ và tên liên hệ tối đa 100 ký tự.");
        }
        if (request.getContactPhone() == null || request.getContactPhone().isBlank()) {
            throw new BookingException("CONTACT_PHONE_REQUIRED", "Contact phone is required");
        }
        String normalizedPhone = request.getContactPhone().trim().replaceAll("[\\s.\\-]", "");
        if (!normalizedPhone.matches("^\\+?[0-9]{9,15}$")) {
            throw new BookingException("INVALID_CONTACT_PHONE", "Số điện thoại liên hệ phải gồm 9 đến 15 chữ số.");
        }
        if (request.getDepositAmount() != null) {
            if (request.getDepositAmount().signum() < 0) {
                throw new BookingException("INVALID_DEPOSIT_HOLD", "Số tiền đặt cọc không được âm.");
            }
            if (request.getDepositAmount().signum() > 0) {
                if (request.getDepositAmount().stripTrailingZeros().scale() > 0) {
                    throw new BookingException("INVALID_DEPOSIT_HOLD", "Số tiền đặt cọc phải là số nguyên VNĐ.");
                }
                if (request.getDepositAmount().compareTo(new BigDecimal("1000")) < 0
                        || request.getDepositAmount().compareTo(new BigDecimal("50000")) > 0) {
                    throw new BookingException("INVALID_DEPOSIT_HOLD", "Tiền đặt cọc phải từ 1.000 đến 50.000 VNĐ.");
                }
            }
        }
        if (request.getNote() != null && request.getNote().length() > 1000) {
            throw new BookingException("INVALID_NOTE", "Ghi chú tối đa 1000 ký tự.");
        }
    }

    protected void validateSlotGridAlignment(LocalTime time) {
        if (time == null || time.getMinute() % SLOT_STEP_MINUTES != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new BookingException("INVALID_TIME_SLOT", "Giờ hẹn phải nằm đúng mốc khung giờ 30 phút (VD: 09:00, 09:30).");
        }
    }

    protected Branch resolveBranch(Long branchId) {
        if (branchId != null) {
            Branch branch = branchRepository.findById(branchId)
                    .orElseThrow(() -> new BookingException("BRANCH_NOT_FOUND", "Branch not found: " + branchId));
            if (!"ACTIVE".equalsIgnoreCase(branch.getStatus())) {
                throw new BookingException("BRANCH_INACTIVE", "Chi nhánh đã ngừng hoạt động.");
            }
            return branch;
        }
        List<Branch> activeBranches = branchRepository.findByStatusOrderByIdAsc("ACTIVE");
        if (activeBranches.isEmpty()) {
            throw new BookingException("BRANCH_NOT_FOUND", "No active branch configured");
        }
        return activeBranches.get(0);
    }

    protected Customer resolveCustomer(Long customerId) {
        // TV1: bắt buộc có khách cụ thể, không tự gán cho khách đầu tiên trong DB.
        if (customerId == null) {
            throw new BookingException("CUSTOMER_REQUIRED", "Please sign in as a customer to book an appointment");
        }
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new BookingException("CUSTOMER_NOT_FOUND", "Customer not found: " + customerId));
        if (customer.getAccount() != null && !"ACTIVE".equalsIgnoreCase(customer.getAccount().getStatus())) {
            throw new BookingException("CUSTOMER_INACTIVE", "Tài khoản khách hàng đã bị khóa và không thể đặt lịch.");
        }
        return customer;
    }

    protected ZoneId resolveZone(Branch branch) {
        if (branch == null || branch.getTimezone() == null || branch.getTimezone().isBlank()) {
            return ZoneId.of("Asia/Ho_Chi_Minh");
        }
        return ZoneId.of(branch.getTimezone());
    }

    protected List<Service> loadValidatedServices(List<Long> serviceIds, Long branchId) {
        List<Service> services = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (Long serviceId : serviceIds) {
            if (serviceId == null) {
                throw new BookingException("SERVICES_REQUIRED", "Dịch vụ không hợp lệ.");
            }
            if (!seen.add(serviceId)) {
                throw new BookingException("DUPLICATE_SERVICE", "Không thể chọn trùng cùng một dịch vụ trong một lịch hẹn.");
            }
            Service service = serviceRepository.findById(serviceId)
                    .orElseThrow(() -> new BookingException("SERVICE_NOT_FOUND", "Service not found: " + serviceId));
            if (!"ACTIVE".equalsIgnoreCase(service.getStatus())) {
                throw new BookingException("SERVICE_INACTIVE", "Service is not active: " + service.getName());
            }
            if (!Objects.equals(service.getBranch().getId(), branchId)) {
                throw new BookingException("BRANCH_MISMATCH", "Service does not belong to selected branch");
            }
            services.add(service);
        }
        return services;
    }

    protected Map<Long, List<ServiceStage>> loadRequiredStages(List<Service> services) {
        Map<Long, List<ServiceStage>> result = new LinkedHashMap<>();
        for (Service service : services) {
            List<ServiceStage> all = serviceStageRepository.findByServiceIdOrderBySequenceOrderAsc(service.getId());
            List<ServiceStage> required = new ArrayList<>();
            for (ServiceStage stage : all) {
                if (Boolean.TRUE.equals(stage.getIsRequired())) {
                    required.add(stage);
                }
            }
            if (required.isEmpty()) {
                if (all.isEmpty()) {
                    throw new BookingException("NO_SERVICE_STAGE", "Service has no configured stages: " + service.getName());
                }
                required.add(all.get(0));
            }
            result.put(service.getId(), required);
        }
        return result;
    }

    protected int computeTotalDurationFromStages(Collection<List<ServiceStage>> stageGroups) {
        int total = 0;
        for (List<ServiceStage> stages : stageGroups) {
            for (ServiceStage stage : stages) {
                total += stage.getEstimatedDurationMinutes();
            }
        }
        return total > 0 ? total : SLOT_STEP_MINUTES;
    }

    protected BigDecimal resolvePriceForBarber(Service service, Barber barber) {
        return pricingService.resolvePrice(service.getId(), barber != null ? barber.getId() : null);
    }

    protected OffsetDateTime nowForZone(ZoneId zone) {
        return OffsetDateTime.now(clock.withZone(zone));
    }

    private void validateNoCustomerOverlap(Long customerId, Long excludeAppointmentId, OffsetDateTime startsAt, OffsetDateTime endsAt) {
        if (customerId != null && startsAt != null && endsAt != null
                && appointmentScheduleRepository.existsActiveCustomerOverlap(customerId, excludeAppointmentId, startsAt, endsAt)) {
            throw new BookingException("CUSTOMER_TIME_OVERLAP",
                    "Bạn đã có một lịch hẹn khác trùng khung giờ này. Vui lòng chọn khung giờ khác.");
        }
    }

    protected void validateScheduleTimeRange(OffsetDateTime startsAt, OffsetDateTime now) {
        if (startsAt.isBefore(now)) {
            throw new BookingException("PAST_TIME", "Cannot book a time slot in the past");
        }
        if (startsAt.isAfter(now.plusDays(BOOKING_DAYS))) {
            throw new BookingException("BOOKING_WINDOW_EXCEEDED",
                    "Appointments can only be booked up to " + BOOKING_DAYS + " days in advance");
        }
    }

    protected void createDepositHold(Appointment appointment, BigDecimal depositAmount) {
        try {
            scheduleService.createBookingHold(appointment.getId(), depositAmount);
        } catch (ScheduleException ex) {
            throw new BookingException("INVALID_DEPOSIT_HOLD", ex.getMessage());
        }
    }

    protected Appointment buildAppointment(Branch branch, Customer customer, BookingRequestDto request, String status, OffsetDateTime now) {
        Appointment appointment = new Appointment();
        appointment.setAppointmentCode(generateUniqueAppointmentCode(now));
        appointment.setCustomer(customer);
        appointment.setBranch(branch);
        appointment.setStatus(status);
        appointment.setContactName(request.getContactName().trim());
        appointment.setContactPhone(request.getContactPhone().trim());
        appointment.setNote(request.getNote());
        appointment.setCancelNoticeMinutes(branch.getCancellationNoticeMinutes() != null ? branch.getCancellationNoticeMinutes() : 120);
        appointment.setPolicyAcceptedAt(now);
        appointment.setCreatedAt(now);
        appointment.setUpdatedAt(now);
        return appointment;
    }

    protected AppointmentService buildAppointmentService(Appointment appointment,
                                                         Service service,
                                                         int lineNo,
                                                         Barber pricingBarber,
                                                         BigDecimal agreedPrice,
                                                         String status,
                                                         OffsetDateTime now) {
        AppointmentService appointmentService = new AppointmentService();
        appointmentService.setAppointment(appointment);
        appointmentService.setService(service);
        appointmentService.setLineNo(lineNo);
        appointmentService.setPricingBarber(pricingBarber);
        appointmentService.setAgreedPrice(agreedPrice);
        appointmentService.setServiceNameSnapshot(service.getName());
        appointmentService.setStatus(status);
        appointmentService.setCreatedAt(now);
        appointmentService.setUpdatedAt(now);
        return appointmentService;
    }

    protected AppointmentSchedule buildAppointmentSchedule(AppointmentService appointmentService,
                                                           ServiceStage stage,
                                                           OffsetDateTime startsAt,
                                                           OffsetDateTime endsAt,
                                                           String note,
                                                           String status,
                                                           OffsetDateTime now) {
        AppointmentSchedule schedule = new AppointmentSchedule();
        schedule.setAppointmentService(appointmentService);
        schedule.setServiceStage(stage);
        schedule.setCommissionBaseAmount(stage.getCommissionBaseAmount());
        schedule.setStartsAt(startsAt);
        schedule.setEndsAt(endsAt);
        schedule.setStatus(status);
        schedule.setNote(note);
        schedule.setCreatedAt(now);
        schedule.setUpdatedAt(now);
        return schedule;
    }

    protected AppointmentDetail buildAppointmentDetail(AppointmentSchedule schedule,
                                                       Barber barber,
                                                       String taskDescription,
                                                       OffsetDateTime startsAt,
                                                       OffsetDateTime endsAt,
                                                       String note,
                                                       String status,
                                                       OffsetDateTime now) {
        AppointmentDetail detail = new AppointmentDetail();
        detail.setAppointmentSchedule(schedule);
        detail.setBarber(barber);
        detail.setTaskDescription(taskDescription);
        detail.setStartsAt(startsAt);
        detail.setEndsAt(endsAt);
        detail.setStatus(status);
        detail.setNote(note);
        detail.setCreatedAt(now);
        detail.setUpdatedAt(now);
        return detail;
    }

    protected void enqueueNotification(AppointmentSchedule schedule, Appointment appointment, String type, OffsetDateTime now) {
        notificationService.enqueue(schedule.getId(), type);
    }

    protected String generateUniqueAppointmentCode(OffsetDateTime now) {
        String datePart = now.format(CODE_DATE_FMT);
        for (int attempt = 0; attempt < 20; attempt++) {
            int suffix = 1000 + RANDOM.nextInt(9000);
            String candidate = "BH-" + datePart + "-" + suffix;
            if (!appointmentRepository.existsByAppointmentCode(candidate)) {
                return candidate;
            }
        }
        return "BH-" + datePart + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    protected AppointmentViewDto mapToAppointmentView(Appointment appointment) {
        ZoneId zone = resolveZone(appointment.getBranch());
        List<AppointmentService> appServices = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointment.getId());
        List<AppointmentScheduleViewDto> scheduleViews = new ArrayList<>();
        List<String> serviceNames = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;
        int totalDuration = 0;
        OffsetDateTime firstStartsAt = null;
        OffsetDateTime lastEndsAt = null;
        String primaryBarberName = null;
        Long primaryBarberId = null;

        for (AppointmentService appService : appServices) {
            serviceNames.add(appService.getServiceNameSnapshot());
            if (!"CANCELLED".equalsIgnoreCase(appService.getStatus())) {
                totalPrice = totalPrice.add(appService.getAgreedPrice());
            }
            List<AppointmentSchedule> schedules = appointmentScheduleRepository.findByAppointmentServiceIdOrderByStartsAtAsc(appService.getId());
            boolean lineIsCombo = isComboService(appService);
            boolean comboPrimaryAssigned = false;
            for (AppointmentSchedule schedule : schedules) {
                List<AppointmentDetail> details = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(schedule.getId());
                Barber barber = !details.isEmpty() ? details.get(0).getBarber() : appService.getPricingBarber();
                String barberName = barber != null && barber.getAccount() != null ? barber.getAccount().getFullName() : "";
                if (primaryBarberName == null && barber != null) {
                    primaryBarberName = barberName;
                    primaryBarberId = barber.getId();
                }
                OffsetDateTime localStartsAt = schedule.getStartsAt() != null
                        ? schedule.getStartsAt().atZoneSameInstant(zone).toOffsetDateTime() : null;
                OffsetDateTime localEndsAt = schedule.getEndsAt() != null
                        ? schedule.getEndsAt().atZoneSameInstant(zone).toOffsetDateTime() : null;
                int minutes = (localStartsAt != null && localEndsAt != null)
                        ? (int) Duration.between(localStartsAt, localEndsAt).toMinutes() : 0;
                totalDuration += Math.max(minutes, 0);
                if (localStartsAt != null && (firstStartsAt == null || localStartsAt.isBefore(firstStartsAt))) {
                    firstStartsAt = localStartsAt;
                }
                if (localEndsAt != null && (lastEndsAt == null || localEndsAt.isAfter(lastEndsAt))) {
                    lastEndsAt = localEndsAt;
                }
                String detailStatus = !details.isEmpty() ? details.get(0).getStatus() : null;
                boolean isEditableDetail = "PENDING".equals(detailStatus) || "CONFIRMED".equals(detailStatus);
                boolean primaryAction = !lineIsCombo || (!comboPrimaryAssigned && isEditableDetail);
                if (lineIsCombo && primaryAction) {
                    comboPrimaryAssigned = true;
                }
                scheduleViews.add(AppointmentScheduleViewDto.builder()
                        .scheduleId(schedule.getId())
                        .appointmentDetailId(!details.isEmpty() ? details.get(0).getId() : null)
                        .detailStatus(detailStatus)
                        .appointmentServiceId(appService.getId())
                        .serviceId(appService.getService().getId())
                        .serviceName(appService.getServiceNameSnapshot())
                        .serviceStageId(schedule.getServiceStage().getId())
                        .stageName(schedule.getServiceStage().getName())
                        .sequenceOrder(schedule.getServiceStage().getSequenceOrder())
                        .barberId(barber != null ? barber.getId() : null)
                        .barberName(barberName)
                        .barberRequested(details.isEmpty() ? null : details.getFirst().getBarberRequested())
                        .startsAt(localStartsAt)
                        .endsAt(localEndsAt)
                        .status(schedule.getStatus())
                        .agreedPrice(appService.getAgreedPrice())
                        .durationMinutes(minutes)
                        .combo(lineIsCombo)
                        .comboPrimaryAction(primaryAction)
                        .build());
            }
        }

        OffsetDateTime now = nowForZone(zone);
        int noticeMinutes = appointment.getCancelNoticeMinutes() != null ? appointment.getCancelNoticeMinutes() : 120;
        boolean statusModifiable = "PENDING".equalsIgnoreCase(appointment.getStatus()) || "CONFIRMED".equalsIgnoreCase(appointment.getStatus());
        boolean withinNotice = firstStartsAt != null && !now.plusMinutes(noticeMinutes).isAfter(firstStartsAt);

        return AppointmentViewDto.builder()
                .appointmentId(appointment.getId())
                .appointmentCode(appointment.getAppointmentCode())
                .status(appointment.getStatus())
                .customerId(appointment.getCustomer() != null ? appointment.getCustomer().getId() : null)
                .contactName(appointment.getContactName())
                .contactPhone(appointment.getContactPhone())
                .branchId(appointment.getBranch() != null ? appointment.getBranch().getId() : null)
                .branchName(appointment.getBranch() != null ? appointment.getBranch().getName() : "")
                .branchAddress(appointment.getBranch() != null ? appointment.getBranch().getAddress() : "")
                .note(appointment.getNote())
                .cancelNoticeMinutes(noticeMinutes)
                .cancellationReason(appointment.getCancellationReason())
                .totalPrice(totalPrice)
                .totalDurationMinutes(totalDuration)
                .overdue(AppointmentTiming.overdue(appointment.getStatus(), lastEndsAt, now))
                .canCancelOrReschedule(statusModifiable && withinNotice)
                .serviceNames(serviceNames)
                .primaryBarberName(primaryBarberName != null ? primaryBarberName : "")
                .primaryBarberId(primaryBarberId)
                .firstStartsAt(firstStartsAt)
                .lastEndsAt(lastEndsAt)
                .schedules(scheduleViews)
                .createdAt(appointment.getCreatedAt() != null
                        ? appointment.getCreatedAt().atZoneSameInstant(zone).toOffsetDateTime() : null)
                .build();
    }

    protected static class TimeInterval {
        final OffsetDateTime start;
        final OffsetDateTime end;

        TimeInterval(OffsetDateTime start, OffsetDateTime end) {
            this.start = start;
            this.end = end;
        }
    }

    private List<Barber> intersectEligibleBarbers(List<List<Barber>> stageBarberLists) {
        if (stageBarberLists == null || stageBarberLists.isEmpty()) {
            return List.of();
        }
        Map<Long, Barber> byId = new LinkedHashMap<>();
        for (Barber b : stageBarberLists.get(0)) {
            byId.put(b.getId(), b);
        }
        for (int i = 1; i < stageBarberLists.size(); i++) {
            Set<Long> allowed = new HashSet<>();
            for (Barber b : stageBarberLists.get(i)) {
                allowed.add(b.getId());
            }
            byId.keySet().retainAll(allowed);
            if (byId.isEmpty()) {
                return List.of();
            }
        }
        return new ArrayList<>(byId.values());
    }

    private static class StagePlan {
        final Service service;
        final ServiceStage stage;
        final Long requestedBarberId;
        final List<Barber> stageEligible;
        final List<Barber> candidates;
        final LocalDate date;
        final OffsetDateTime startsAt;
        final OffsetDateTime endsAt;
        final String note;
        Barber assignedBarber;
        boolean effectiveBarberRequested;

        StagePlan(Service service,
                  ServiceStage stage,
                  Long requestedBarberId,
                  List<Barber> stageEligible,
                  List<Barber> candidates,
                  LocalDate date,
                  OffsetDateTime startsAt,
                  OffsetDateTime endsAt,
                  String note) {
            this.service = service;
            this.stage = stage;
            this.requestedBarberId = requestedBarberId;
            this.stageEligible = stageEligible;
            this.candidates = candidates;
            this.date = date;
            this.startsAt = startsAt;
            this.endsAt = endsAt;
            this.note = note;
        }
    }

    private <E, D> D refreshDto(E entity, Function<E, D> convertToDto) {
        entityManager.flush();
        entityManager.refresh(entity);
        return convertToDto.apply(entity);
    }
}
