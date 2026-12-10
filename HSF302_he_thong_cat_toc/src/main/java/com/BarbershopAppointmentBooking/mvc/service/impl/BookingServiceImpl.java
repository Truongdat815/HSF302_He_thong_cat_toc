package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.ScheduleAvailabilityDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentScheduleViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingDraftDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.RescheduleRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.StageBookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.TimeSlotDto;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.BranchSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.BookingConflictException;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentDetailRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.repository.NotificationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceStageRepository;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.NotificationService;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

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
import java.util.Locale;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    protected static final List<String> BLOCKING_TYPES = List.of("BOOKING", "BREAK", "LEAVE", "PERSONAL");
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
    protected final BarberScheduleRepository barberScheduleRepository;
    protected final BarberServiceRepository barberServiceRepository;
    protected final BranchRepository branchRepository;
    protected final BranchScheduleRepository branchScheduleRepository;
    protected final CustomerRepository customerRepository;
    protected final ServiceRepository serviceRepository;
    protected final ServiceStageRepository serviceStageRepository;
    protected final NotificationRepository notificationRepository;
    protected final PricingService pricingService;
    protected final NotificationService notificationService;
    protected final ScheduleService scheduleService;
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
        List<Barber> eligible = new ArrayList<>();
        for (Barber barber : barbers) {
            boolean canDoAll = true;
            for (Long serviceId : serviceIds) {
                if (!barberServiceRepository.existsByIdBarberIdAndIdServiceId(barber.getId(), serviceId)) {
                    canDoAll = false;
                    break;
                }
            }
            if (canDoAll) {
                eligible.add(barber);
            }
        }
        return eligible.isEmpty() ? barbers : eligible;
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

        Branch branch = resolveBranch(request.getBranchId());
        Customer customer = resolveCustomer(request.getCustomerId());
        ZoneId zone = resolveZone(branch);
        OffsetDateTime now = nowForZone(zone);

        List<Service> services = loadValidatedServices(request.getServiceIds(), branch.getId());
        Map<Long, List<ServiceStage>> stagesByService = loadRequiredStages(services);
        int totalDuration = computeTotalDurationFromStages(stagesByService.values());

        OffsetDateTime startsAt = request.getAppointmentDate().atTime(request.getStartTime()).atZone(zone).toOffsetDateTime();
        OffsetDateTime endsAt = startsAt.plusMinutes(totalDuration);
        validateScheduleTimeRange(startsAt, now);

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
                detail = appointmentDetailRepository.saveAndFlush(detail);

                reserveDetailBooking(branch, assignedBarber, List.of(service.getId()), detail, stageStart, stageEnd,
                        stageStart.atZoneSameInstant(zone).toLocalDate(), stage.getEstimatedDurationMinutes(),
                        appointment.getAppointmentCode(), now, zone);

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
        Customer customer = resolveCustomer(request.getCustomerId());
        ZoneId zone = resolveZone(branch);
        OffsetDateTime now = nowForZone(zone);

        Map<Long, List<StagePlan>> plansByService = new LinkedHashMap<>();
        Set<Long> lockBarberIds = new TreeSet<>();
        Set<LocalDate> requestedDates = new TreeSet<>();
        Map<Long, Service> serviceCache = new HashMap<>();

        for (StageBookingRequestDto item : request.getStageBookings()) {
            if (item.getServiceId() == null || item.getServiceStageId() == null || item.getAppointmentDate() == null || item.getStartTime() == null) {
                throw new BookingException("INVALID_STAGE", "Each stage requires service, stage, date, and start time");
            }
            Service service = serviceCache.computeIfAbsent(item.getServiceId(), id ->
                    serviceRepository.findById(id).orElseThrow(() -> new BookingException("SERVICE_NOT_FOUND", "Service not found: " + id)));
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
            requestedDates.add(item.getAppointmentDate());

            List<Barber> candidates;
            if (item.getBarberId() != null) {
                Barber barber = barberRepository.findById(item.getBarberId())
                        .orElseThrow(() -> new BookingException("BARBER_NOT_FOUND", "Barber not found: " + item.getBarberId()));
                candidates = List.of(barber);
                lockBarberIds.add(barber.getId());
            } else {
                candidates = getEligibleBarbers(branch.getId(), List.of(service.getId()));
                for (Barber candidate : candidates) {
                    lockBarberIds.add(candidate.getId());
                }
            }
            if (candidates.isEmpty()) {
                throw new BookingException("NO_BARBER", "No eligible barber available for stage " + stage.getName());
            }
            plansByService.computeIfAbsent(service.getId(), k -> new ArrayList<>())
                    .add(new StagePlan(service, stage, item.getBarberId(), candidates, item.getAppointmentDate(), startsAt, endsAt, item.getNote()));
        }

        for (Map.Entry<Long, List<StagePlan>> entry : plansByService.entrySet()) {
            Long serviceId = entry.getKey();
            List<StagePlan> plans = entry.getValue();
            plans.sort(Comparator.comparing(p -> p.stage.getSequenceOrder()));

            List<ServiceStage> allStages = serviceStageRepository.findByServiceIdOrderBySequenceOrderAsc(serviceId);
            Set<Long> includedStageIds = new LinkedHashSet<>();
            for (StagePlan p : plans) {
                includedStageIds.add(p.stage.getId());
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
        }

        scheduleService.expireBookingHolds(branch.getId());
        for (LocalDate d : requestedDates) {
            materializeBarbersForDate(branch, lockBarberIds, d, zone);
        }

        List<Barber> lockedBarbers = barberRepository.findAllByIdInOrderByIdAscForUpdate(lockBarberIds);
        Map<Long, Barber> lockedMap = new HashMap<>();
        for (Barber b : lockedBarbers) {
            lockedMap.put(b.getId(), b);
        }

        Map<Long, List<TimeInterval>> reservedInRequest = new HashMap<>();
        for (List<StagePlan> plans : plansByService.values()) {
            for (StagePlan plan : plans) {
                Barber chosen = null;
                List<Barber> orderedCandidates = new ArrayList<>();
                for (Barber c : plan.candidates) {
                    Barber locked = lockedMap.get(c.getId());
                    if (locked != null && "ACTIVE".equalsIgnoreCase(locked.getStatus())) {
                        orderedCandidates.add(locked);
                    }
                }
                orderedCandidates.sort(Comparator.comparing(Barber::getId));

                for (Barber candidate : orderedCandidates) {
                    if (isBarberFreeForInterval(branch, candidate, plan.date, plan.startsAt, plan.endsAt, null, zone)
                            && !overlapsInMemory(reservedInRequest.get(candidate.getId()), plan.startsAt, plan.endsAt)) {
                        chosen = candidate;
                        break;
                    }
                }
                if (chosen == null) {
                    List<TimeSlotDto> refreshed = computeSlotsForDuration(
                            branch,
                            List.of(plan.service.getId()),
                            plan.requestedBarberId,
                            plan.date,
                            plan.stage.getEstimatedDurationMinutes(),
                            null,
                            zone);
                    throw new BookingConflictException("Selected slot is no longer available for stage " + plan.stage.getName(), refreshed);
                }
                plan.assignedBarber = chosen;
                reservedInRequest.computeIfAbsent(chosen.getId(), k -> new ArrayList<>())
                        .add(new TimeInterval(plan.startsAt, plan.endsAt));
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
                detail = appointmentDetailRepository.saveAndFlush(detail);

                reserveDetailBooking(branch, plan.assignedBarber, List.of(service.getId()), detail, plan.startsAt, plan.endsAt,
                        plan.date, plan.stage.getEstimatedDurationMinutes(), appointment.getAppointmentCode(), now, zone);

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
        if (branchId != null && status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            appointments = appointmentRepository.findByBranchIdAndStatusOrderByCreatedAtDesc(branchId, status.trim().toUpperCase(Locale.ROOT));
        } else if (branchId != null) {
            appointments = appointmentRepository.findByBranchIdOrderByCreatedAtDesc(branchId);
        } else if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            appointments = appointmentRepository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase(Locale.ROOT));
        } else {
            appointments = appointmentRepository.findAllByOrderByCreatedAtDesc();
        }

        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<AppointmentViewDto> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            AppointmentViewDto view = mapToAppointmentView(appointment);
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
    public AppointmentViewDto getAppointmentViewByCode(String appointmentCode) {
        Appointment appointment = appointmentRepository.findByAppointmentCode(appointmentCode)
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Appointment not found: " + appointmentCode));
        return mapToAppointmentView(appointment);
    }

    @Override
    @Transactional
    public AppointmentViewDto rescheduleSchedule(RescheduleRequestDto request, Long actorCustomerId, boolean isAdmin) {
        if (request == null || request.getAppointmentScheduleId() == null || request.getNewDate() == null || request.getNewStartTime() == null) {
            throw new BookingException("INVALID_RESCHEDULE", "Schedule, new date, and new start time are required");
        }

        AppointmentSchedule schedule = appointmentScheduleRepository.findById(request.getAppointmentScheduleId())
                .orElseThrow(() -> new BookingException("SCHEDULE_NOT_FOUND", "Appointment schedule not found"));
        AppointmentService appointmentService = schedule.getAppointmentService();
        Appointment appointment = appointmentService.getAppointment();
        Branch branch = appointment.getBranch();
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
        OffsetDateTime newEndsAt = newStartsAt.plusMinutes(durationMinutes);
        validateScheduleTimeRange(newStartsAt, now);

        validateSiblingStageOrdering(appointmentService.getId(), schedule, newStartsAt, newEndsAt);

        Long targetBarberId = request.getNewBarberId() != null ? request.getNewBarberId() : oldBarber.getId();
        Set<Long> lockIds = new TreeSet<>();
        lockIds.add(oldBarber.getId());
        lockIds.add(targetBarberId);

        scheduleService.expireBookingHolds(branch.getId());
        materializeBarbersForDate(branch, lockIds, request.getNewDate(), zone);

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

        if (!isBarberFreeForInterval(branch, targetBarber, request.getNewDate(), newStartsAt, newEndsAt, detail.getId(), zone)) {
            List<TimeSlotDto> refreshed = computeSlotsForDuration(
                    branch,
                    List.of(appointmentService.getService().getId()),
                    targetBarber.getId(),
                    request.getNewDate(),
                    durationMinutes,
                    detail.getId(),
                    zone);
            throw new BookingConflictException("Selected new time slot conflicts with another booking or schedule", refreshed);
        }

        schedule.setStartsAt(newStartsAt);
        schedule.setEndsAt(newEndsAt);
        if (request.getReason() != null && !request.getReason().isBlank()) {
            schedule.setNote(request.getReason().trim());
        }
        schedule.setUpdatedAt(now);
        appointmentScheduleRepository.saveAndFlush(schedule);

        detail.setBarber(targetBarber);
        detail.setStartsAt(newStartsAt);
        detail.setEndsAt(newEndsAt);
        detail.setUpdatedAt(now);
        detail = appointmentDetailRepository.saveAndFlush(detail);

        if (isGridAligned(newStartsAt, zone)) {
            try {
                scheduleService.reserveBooking(detail.getId());
            } catch (ScheduleException ex) {
                List<TimeSlotDto> refreshed = computeSlotsForDuration(
                        branch,
                        List.of(appointmentService.getService().getId()),
                        targetBarber.getId(),
                        request.getNewDate(),
                        durationMinutes,
                        detail.getId(),
                        zone);
                throw new BookingConflictException(ex.getMessage(), refreshed);
            }
        } else {
            Optional<BarberSchedule> existingBookingBlock = barberScheduleRepository.findByAppointmentDetailId(detail.getId());
            if (existingBookingBlock.isPresent()) {
                BarberSchedule block = existingBookingBlock.get();
                block.setBarber(targetBarber);
                block.setStartsAt(newStartsAt);
                block.setEndsAt(newEndsAt);
                block.setStatus("ACTIVE");
                block.setUpdatedAt(now);
                barberScheduleRepository.save(block);
            } else {
                BarberSchedule newBlock = buildBarberBookingSchedule(targetBarber, detail, newStartsAt, newEndsAt, appointment.getAppointmentCode(), now);
                barberScheduleRepository.save(newBlock);
            }
        }

        appointment.setUpdatedAt(now);
        appointmentRepository.save(appointment);

        cancelPendingNotifications(schedule.getId(), now);
        enqueueNotification(schedule, appointment, "CHANGED", now);

        return mapToAppointmentView(appointment);
    }

    @Override
    @Transactional
    public AppointmentViewDto cancelAppointment(CancelRequestDto request, Long actorCustomerId, boolean isAdmin) {
        if (request == null || request.getAppointmentId() == null) {
            throw new BookingException("INVALID_CANCEL", "Appointment ID is required");
        }

        Appointment appointment = appointmentRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new BookingException("APPOINTMENT_NOT_FOUND", "Appointment not found: " + request.getAppointmentId()));

        if (!isAdmin && (actorCustomerId == null || !Objects.equals(appointment.getCustomer().getId(), actorCustomerId))) {
            throw new BookingException("FORBIDDEN", "You do not have permission to cancel this appointment");
        }
        if ("CANCELLED".equalsIgnoreCase(appointment.getStatus())) {
            throw new BookingException("ALREADY_CANCELLED", "Appointment is already cancelled");
        }

        ZoneId zone = resolveZone(appointment.getBranch());
        OffsetDateTime now = nowForZone(zone);
        List<AppointmentService> appServices = appointmentServiceRepository.findByAppointmentIdOrderByLineNoAsc(appointment.getId());
        List<AppointmentSchedule> allSchedules = appointmentScheduleRepository.findByAppointmentServiceAppointmentIdOrderByStartsAtAsc(appointment.getId());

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

        boolean hasCompletedSchedule = false;
        AppointmentSchedule notificationTarget = null;
        for (AppointmentService appService : appServices) {
            List<AppointmentSchedule> schedules = appointmentScheduleRepository.findByAppointmentServiceIdOrderByStartsAtAsc(appService.getId());
            boolean serviceHasCompleted = false;
            for (AppointmentSchedule schedule : schedules) {
                if ("COMPLETED".equalsIgnoreCase(schedule.getStatus())) {
                    serviceHasCompleted = true;
                    hasCompletedSchedule = true;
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
                    }
                }
                cancelPendingNotifications(schedule.getId(), now);
            }
            if (!serviceHasCompleted && !"CANCELLED".equalsIgnoreCase(appService.getStatus())) {
                appService.setStatus("CANCELLED");
                appService.setUpdatedAt(now);
                appointmentServiceRepository.save(appService);
            }
        }

        appointment.setStatus(hasCompletedSchedule ? "COMPLETED" : "CANCELLED");
        appointment.setCancelledAt(now);
        appointment.setCancellationReason(request.getReason() != null && !request.getReason().isBlank()
                ? request.getReason().trim()
                : "Cancelled by customer");
        appointment.setUpdatedAt(now);
        appointmentRepository.save(appointment);

        if (notificationTarget != null) {
            enqueueNotification(notificationTarget, appointment, "CANCELLED", now);
        }

        return mapToAppointmentView(appointment);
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

    @Override
    @Transactional(readOnly = true)
    public String generateScheduleIcs(Long scheduleId, Long actorCustomerId, boolean isAdmin) {
        AppointmentSchedule schedule = appointmentScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new BookingException("SCHEDULE_NOT_FOUND", "Appointment schedule not found: " + scheduleId));
        AppointmentService appointmentService = schedule.getAppointmentService();
        Appointment appointment = appointmentService.getAppointment();

        if (!isAdmin && (actorCustomerId == null || !Objects.equals(appointment.getCustomer().getId(), actorCustomerId))) {
            throw new BookingException("FORBIDDEN", "You do not have permission to export this schedule");
        }

        List<AppointmentDetail> details = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(schedule.getId());
        String barberName = !details.isEmpty() && details.get(0).getBarber().getAccount() != null
                ? details.get(0).getBarber().getAccount().getFullName()
                : "";
        Branch branch = appointment.getBranch();
        String dtStamp = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC).format(ICS_UTC_FMT);
        String dtStart = schedule.getStartsAt().withOffsetSameInstant(ZoneOffset.UTC).format(ICS_UTC_FMT);
        String dtEnd = schedule.getEndsAt().withOffsetSameInstant(ZoneOffset.UTC).format(ICS_UTC_FMT);
        String summary = escapeIcs(appointmentService.getServiceNameSnapshot() + " - " + schedule.getServiceStage().getName());
        String location = escapeIcs(branch.getName() + ", " + branch.getAddress());
        String description = escapeIcs("Code: " + appointment.getAppointmentCode()
                + " | Barber: " + barberName
                + " | Contact: " + appointment.getContactName() + " (" + appointment.getContactPhone() + ")");
        String icsStatus = "CANCELLED".equalsIgnoreCase(schedule.getStatus()) ? "CANCELLED" : "CONFIRMED";

        return "BEGIN:VCALENDAR\r\n"
                + "VERSION:2.0\r\n"
                + "PRODID:-//BarberHub//AppointmentBooking//EN\r\n"
                + "CALSCALE:GREGORIAN\r\n"
                + "METHOD:PUBLISH\r\n"
                + "BEGIN:VEVENT\r\n"
                + "UID:schedule-" + schedule.getId() + "@barbershop\r\n"
                + "DTSTAMP:" + dtStamp + "\r\n"
                + "DTSTART:" + dtStart + "\r\n"
                + "DTEND:" + dtEnd + "\r\n"
                + "SUMMARY:" + summary + "\r\n"
                + "LOCATION:" + location + "\r\n"
                + "DESCRIPTION:" + description + "\r\n"
                + "STATUS:" + icsStatus + "\r\n"
                + "END:VEVENT\r\n"
                + "END:VCALENDAR\r\n";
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
            return "PENDING".equals(st) || "CONFIRMED".equals(st) || "CHECKED_IN".equals(st) || "IN_PROGRESS".equals(st);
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

    private String escapeIcs(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n");
    }

    protected List<TimeSlotDto> computeSlotsForDuration(Branch branch,
                                                        List<Long> serviceIds,
                                                        Long barberId,
                                                        LocalDate date,
                                                        int durationMinutes,
                                                        Long excludeDetailId,
                                                        ZoneId zone) {
        OffsetDateTime dayStart = date.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime dayEnd = date.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        List<BranchSchedule> branchSchedules = branchScheduleRepository.findActiveSchedulesInRange(branch.getId(), dayStart, dayEnd);

        List<TimeInterval> openWindows = resolveBranchOpenWindows(branchSchedules, date, zone);
        if (openWindows.isEmpty()) {
            return Collections.emptyList();
        }
        List<TimeInterval> closedWindows = extractBranchClosedWindows(branchSchedules);

        List<Barber> candidates;
        if (barberId != null) {
            Optional<Barber> barberOpt = barberRepository.findById(barberId);
            if (barberOpt.isEmpty() || !"ACTIVE".equalsIgnoreCase(barberOpt.get().getStatus())) {
                return Collections.emptyList();
            }
            candidates = List.of(barberOpt.get());
        } else {
            candidates = getEligibleBarbers(branch.getId(), serviceIds);
            if (candidates.isEmpty()) {
                return Collections.emptyList();
            }
        }

        if (excludeDetailId == null) {
            Set<OffsetDateTime> availableStarts = new HashSet<>();
            for (Barber candidate : candidates) {
                try {
                    ScheduleAvailabilityDto availability = scheduleService.getAvailableSlots(
                            branch.getId(), candidate.getId(), date, durationMinutes);
                    for (ScheduleAvailabilityDto.Slot slot : availability.slots()) {
                        availableStarts.add(slot.start());
                    }
                } catch (ScheduleException ignored) {
                    // Inactive barber, cross-branch barber, or out-of-window date produces no slots for that candidate.
                }
            }
            if (availableStarts.isEmpty()) {
                return Collections.emptyList();
            }
            OffsetDateTime now = nowForZone(zone);
            List<TimeSlotDto> slots = new ArrayList<>();
            for (TimeInterval openWindow : openWindows) {
                OffsetDateTime cursor = openWindow.start;
                while (!cursor.plusMinutes(durationMinutes).isAfter(openWindow.end)) {
                    OffsetDateTime slotStart = cursor;
                    OffsetDateTime slotEnd = cursor.plusMinutes(durationMinutes);
                    boolean available = availableStarts.stream().anyMatch(s -> s.isEqual(slotStart));
                    String reason = available ? null
                            : (slotStart.isBefore(now) ? "PAST"
                            : (overlapsInMemory(closedWindows, slotStart, slotEnd) ? "BRANCH_CLOSED" : "BOOKED"));
                    slots.add(TimeSlotDto.builder()
                            .startTime(slotStart.atZoneSameInstant(zone).toLocalTime())
                            .endTime(slotEnd.atZoneSameInstant(zone).toLocalTime())
                            .startsAt(slotStart)
                            .endsAt(slotEnd)
                            .available(available)
                            .reason(reason)
                            .build());
                    cursor = cursor.plusMinutes(SLOT_STEP_MINUTES);
                }
            }
            return slots;
        }

        Map<Long, List<TimeInterval>> workingByBarber = new HashMap<>();
        Map<Long, List<TimeInterval>> blockingByBarber = new HashMap<>();
        for (Barber candidate : candidates) {
            List<BarberSchedule> working = barberScheduleRepository.findActiveWorkingSchedules(candidate.getId(), dayStart, dayEnd);
            if (working.isEmpty()) {
                workingByBarber.put(candidate.getId(), Collections.emptyList());
            } else {
                List<TimeInterval> intervals = new ArrayList<>();
                for (BarberSchedule ws : working) {
                    intervals.add(new TimeInterval(ws.getStartsAt(), ws.getEndsAt()));
                }
                workingByBarber.put(candidate.getId(), intervals);
            }
            List<BarberSchedule> blocking = barberScheduleRepository.findOverlappingBlockingSchedulesExcludingDetail(
                    candidate.getId(), BLOCKING_TYPES, dayStart, dayEnd, excludeDetailId);
            List<TimeInterval> blockedIntervals = new ArrayList<>();
            for (BarberSchedule bs : blocking) {
                blockedIntervals.add(new TimeInterval(bs.getStartsAt(), bs.getEndsAt()));
            }
            blockingByBarber.put(candidate.getId(), blockedIntervals);
        }

        OffsetDateTime now = nowForZone(zone);
        OffsetDateTime maxStartsAt = now.plusDays(BOOKING_DAYS);
        List<TimeSlotDto> slots = new ArrayList<>();
        for (TimeInterval openWindow : openWindows) {
            OffsetDateTime cursor = openWindow.start;
            while (!cursor.plusMinutes(durationMinutes).isAfter(openWindow.end)) {
                OffsetDateTime slotStart = cursor;
                OffsetDateTime slotEnd = cursor.plusMinutes(durationMinutes);
                boolean available = false;
                String reason = "BOOKED";

                if (slotStart.isBefore(now) || slotStart.isAfter(maxStartsAt)) {
                    reason = "PAST";
                } else if (overlapsInMemory(closedWindows, slotStart, slotEnd)) {
                    reason = "BRANCH_CLOSED";
                } else {
                    for (Barber candidate : candidates) {
                        boolean withinWorking = isContainedInAny(workingByBarber.get(candidate.getId()), slotStart, slotEnd);
                        boolean blocked = overlapsInMemory(blockingByBarber.get(candidate.getId()), slotStart, slotEnd);
                        if (withinWorking && !blocked) {
                            available = true;
                            reason = null;
                            break;
                        }
                    }
                }

                slots.add(TimeSlotDto.builder()
                        .startTime(slotStart.atZoneSameInstant(zone).toLocalTime())
                        .endTime(slotEnd.atZoneSameInstant(zone).toLocalTime())
                        .startsAt(slotStart)
                        .endsAt(slotEnd)
                        .available(available)
                        .reason(reason)
                        .build());

                cursor = cursor.plusMinutes(SLOT_STEP_MINUTES);
            }
        }
        return slots;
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
        if (requestedBarberId != null) {
            lockIds.add(requestedBarberId);
        } else {
            for (Barber b : getEligibleBarbers(branch.getId(), serviceIds)) {
                lockIds.add(b.getId());
            }
        }
        if (lockIds.isEmpty()) {
            throw new BookingException("NO_BARBER", "No active barber available at this branch");
        }
        Collections.sort(lockIds);
        scheduleService.expireBookingHolds(branch.getId());
        materializeBarbersForDate(branch, lockIds, date, zone);
        List<Barber> lockedBarbers = barberRepository.findAllByIdInOrderByIdAscForUpdate(lockIds);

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
        OffsetDateTime dayStart = date.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime dayEnd = date.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        List<BranchSchedule> branchSchedules = branchScheduleRepository.findActiveSchedulesInRange(branch.getId(), dayStart, dayEnd);
        List<TimeInterval> openWindows = resolveBranchOpenWindows(branchSchedules, date, zone);
        List<TimeInterval> closedWindows = extractBranchClosedWindows(branchSchedules);

        if (!isContainedInAny(openWindows, startsAt, endsAt) || overlapsInMemory(closedWindows, startsAt, endsAt)) {
            return false;
        }

        List<BarberSchedule> working = barberScheduleRepository.findActiveWorkingSchedules(barber.getId(), dayStart, dayEnd);
        if (working.isEmpty()) {
            return false;
        }
        List<TimeInterval> workingIntervals = new ArrayList<>();
        for (BarberSchedule ws : working) {
            workingIntervals.add(new TimeInterval(ws.getStartsAt(), ws.getEndsAt()));
        }
        if (!isContainedInAny(workingIntervals, startsAt, endsAt)) {
            return false;
        }

        List<BarberSchedule> overlaps = excludeDetailId == null
                ? barberScheduleRepository.findOverlappingBlockingSchedules(barber.getId(), BLOCKING_TYPES, startsAt, endsAt)
                : barberScheduleRepository.findOverlappingBlockingSchedulesExcludingDetail(barber.getId(), BLOCKING_TYPES, startsAt, endsAt, excludeDetailId);
        return overlaps.isEmpty();
    }

    protected List<TimeInterval> resolveBranchOpenWindows(List<BranchSchedule> schedules, LocalDate date, ZoneId zone) {
        List<TimeInterval> open = new ArrayList<>();
        for (BranchSchedule s : schedules) {
            if ("OPEN".equalsIgnoreCase(s.getType())) {
                open.add(new TimeInterval(s.getStartsAt(), s.getEndsAt()));
            }
        }
        return open;
    }

    protected List<TimeInterval> extractBranchClosedWindows(List<BranchSchedule> schedules) {
        List<TimeInterval> closed = new ArrayList<>();
        for (BranchSchedule s : schedules) {
            if ("CLOSED".equalsIgnoreCase(s.getType())) {
                closed.add(new TimeInterval(s.getStartsAt(), s.getEndsAt()));
            }
        }
        return closed;
    }

    protected boolean isContainedInAny(List<TimeInterval> windows, OffsetDateTime start, OffsetDateTime end) {
        if (windows == null || windows.isEmpty()) {
            return false;
        }
        for (TimeInterval w : windows) {
            if (!start.isBefore(w.start) && !end.isAfter(w.end)) {
                return true;
            }
        }
        return false;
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
        if (request.getContactPhone() == null || request.getContactPhone().isBlank()) {
            throw new BookingException("CONTACT_PHONE_REQUIRED", "Contact phone is required");
        }
    }

    protected Branch resolveBranch(Long branchId) {
        if (branchId != null) {
            return branchRepository.findById(branchId)
                    .orElseThrow(() -> new BookingException("BRANCH_NOT_FOUND", "Branch not found: " + branchId));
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
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new BookingException("CUSTOMER_NOT_FOUND", "Customer not found: " + customerId));
    }

    protected ZoneId resolveZone(Branch branch) {
        if (branch == null || branch.getTimezone() == null || branch.getTimezone().isBlank()) {
            return ZoneId.of("Asia/Ho_Chi_Minh");
        }
        return ZoneId.of(branch.getTimezone());
    }

    protected List<Service> loadValidatedServices(List<Long> serviceIds, Long branchId) {
        List<Service> services = new ArrayList<>();
        for (Long serviceId : serviceIds) {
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

    protected void validateScheduleTimeRange(OffsetDateTime startsAt, OffsetDateTime now) {
        if (startsAt.isBefore(now)) {
            throw new BookingException("PAST_TIME", "Cannot book a time slot in the past");
        }
        if (startsAt.isAfter(now.plusDays(BOOKING_DAYS))) {
            throw new BookingException("BOOKING_WINDOW_EXCEEDED",
                    "Appointments can only be booked up to " + BOOKING_DAYS + " days in advance");
        }
    }

    protected boolean isGridAligned(OffsetDateTime startsAt, ZoneId zone) {
        var local = startsAt.atZoneSameInstant(zone);
        return local.getMinute() % SLOT_STEP_MINUTES == 0 && local.getSecond() == 0 && local.getNano() == 0;
    }

    protected void materializeBarbersForDate(Branch branch, Collection<Long> barberIds, LocalDate date, ZoneId zone) {
        if (date == null || barberIds == null || barberIds.isEmpty()) {
            return;
        }
        OffsetDateTime now = nowForZone(zone);
        LocalDate today = now.toLocalDate();
        LocalDate maxDate = now.plusDays(BOOKING_DAYS).toLocalDate();
        if (date.isBefore(today) || date.isAfter(maxDate)) {
            return;
        }
        for (Long barberId : barberIds) {
            if (barberId == null) {
                continue;
            }
            try {
                scheduleService.getAvailableSlots(branch.getId(), barberId, date, SLOT_STEP_MINUTES);
            } catch (ScheduleException ignored) {
                // Skip barbers not eligible for schedule materialization on this branch/date.
            }
        }
    }

    protected void reserveDetailBooking(Branch branch,
                                        Barber assignedBarber,
                                        List<Long> serviceIds,
                                        AppointmentDetail detail,
                                        OffsetDateTime stageStart,
                                        OffsetDateTime stageEnd,
                                        LocalDate stageDate,
                                        int stageDurationMinutes,
                                        String appointmentCode,
                                        OffsetDateTime now,
                                        ZoneId zone) {
        if (isGridAligned(stageStart, zone)) {
            try {
                scheduleService.reserveBooking(detail.getId());
            } catch (ScheduleException ex) {
                List<TimeSlotDto> refreshed = computeSlotsForDuration(
                        branch, serviceIds, assignedBarber.getId(), stageDate, stageDurationMinutes, null, zone);
                throw new BookingConflictException(ex.getMessage(), refreshed);
            }
            return;
        }
        BarberSchedule bookingBlock = buildBarberBookingSchedule(assignedBarber, detail, stageStart, stageEnd, appointmentCode, now);
        barberScheduleRepository.save(bookingBlock);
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

    protected BarberSchedule buildBarberBookingSchedule(Barber barber,
                                                        AppointmentDetail detail,
                                                        OffsetDateTime startsAt,
                                                        OffsetDateTime endsAt,
                                                        String appointmentCode,
                                                        OffsetDateTime now) {
        BarberSchedule schedule = new BarberSchedule();
        schedule.setBarber(barber);
        schedule.setAppointmentDetail(detail);
        schedule.setStartsAt(startsAt);
        schedule.setEndsAt(endsAt);
        schedule.setType("BOOKING");
        schedule.setStatus("ACTIVE");
        schedule.setNote("Appointment " + appointmentCode);
        schedule.setCreatedAt(now);
        schedule.setUpdatedAt(now);
        return schedule;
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
            for (AppointmentSchedule schedule : schedules) {
                List<AppointmentDetail> details = appointmentDetailRepository.findByAppointmentScheduleIdOrderByStartsAtAsc(schedule.getId());
                Barber barber = !details.isEmpty() ? details.get(0).getBarber() : appService.getPricingBarber();
                String barberName = barber != null && barber.getAccount() != null ? barber.getAccount().getFullName() : "";
                if (primaryBarberName == null && barber != null) {
                    primaryBarberName = barberName;
                    primaryBarberId = barber.getId();
                }
                int minutes = (int) Duration.between(schedule.getStartsAt(), schedule.getEndsAt()).toMinutes();
                totalDuration += Math.max(minutes, 0);
                if (firstStartsAt == null || schedule.getStartsAt().isBefore(firstStartsAt)) {
                    firstStartsAt = schedule.getStartsAt();
                }
                if (lastEndsAt == null || schedule.getEndsAt().isAfter(lastEndsAt)) {
                    lastEndsAt = schedule.getEndsAt();
                }
                scheduleViews.add(AppointmentScheduleViewDto.builder()
                        .scheduleId(schedule.getId())
                        .appointmentDetailId(!details.isEmpty() ? details.get(0).getId() : null)
                        .detailStatus(!details.isEmpty() ? details.get(0).getStatus() : null)
                        .appointmentServiceId(appService.getId())
                        .serviceId(appService.getService().getId())
                        .serviceName(appService.getServiceNameSnapshot())
                        .serviceStageId(schedule.getServiceStage().getId())
                        .stageName(schedule.getServiceStage().getName())
                        .sequenceOrder(schedule.getServiceStage().getSequenceOrder())
                        .barberId(barber != null ? barber.getId() : null)
                        .barberName(barberName)
                        .startsAt(schedule.getStartsAt())
                        .endsAt(schedule.getEndsAt())
                        .status(schedule.getStatus())
                        .agreedPrice(appService.getAgreedPrice())
                        .durationMinutes(minutes)
                        .build());
            }
        }

        ZoneId zone = resolveZone(appointment.getBranch());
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
                .canCancelOrReschedule(statusModifiable && withinNotice)
                .serviceNames(serviceNames)
                .primaryBarberName(primaryBarberName != null ? primaryBarberName : "")
                .primaryBarberId(primaryBarberId)
                .firstStartsAt(firstStartsAt)
                .lastEndsAt(lastEndsAt)
                .schedules(scheduleViews)
                .createdAt(appointment.getCreatedAt())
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

    private static class StagePlan {
        final Service service;
        final ServiceStage stage;
        final Long requestedBarberId;
        final List<Barber> candidates;
        final LocalDate date;
        final OffsetDateTime startsAt;
        final OffsetDateTime endsAt;
        final String note;
        Barber assignedBarber;

        StagePlan(Service service,
                  ServiceStage stage,
                  Long requestedBarberId,
                  List<Barber> candidates,
                  LocalDate date,
                  OffsetDateTime startsAt,
                  OffsetDateTime endsAt,
                  String note) {
            this.service = service;
            this.stage = stage;
            this.requestedBarberId = requestedBarberId;
            this.candidates = candidates;
            this.date = date;
            this.startsAt = startsAt;
            this.endsAt = endsAt;
            this.note = note;
        }
    }
}
