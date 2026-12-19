package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingDraftDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.TimeSlotDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerProfileViews;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.BookingConflictException;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.security.AccountPrincipal;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import com.BarbershopAppointmentBooking.mvc.utils.BookingMessages;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Controller
@RequiredArgsConstructor
public class BookingController {

    public static final String SESSION_BOOKING_DRAFT = "BOOKING_DRAFT";

    private final BookingService bookingService;
    private final CustomerService customerService;
    private final ScheduleService scheduleService;
    private final Clock clock;

    @GetMapping("/booking")
    public String showStep1(@RequestParam(required = false) Long branchId,
                            @RequestParam(required = false) Long serviceId,
                            @RequestParam(required = false) Long barberId,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
                            HttpSession session,
                            Model model) {
        BookingDraftDto draft = getOrInitDraft(session);
        List<Branch> branches = bookingService.getActiveBranches();
        Long selectedBranchId = branchId;
        if (selectedBranchId == null && barberId != null) {
            selectedBranchId = bookingService.getEligibleBarbers(null, null).stream()
                    .filter(b -> Objects.equals(b.getId(), barberId) && b.getBranch() != null)
                    .map(b -> b.getBranch().getId())
                    .findFirst()
                    .orElse(null);
        }
        if (selectedBranchId == null) {
            selectedBranchId = draft.getBranchId();
        }
        if (selectedBranchId == null && !branches.isEmpty()) {
            selectedBranchId = branches.get(0).getId();
        }
        boolean freshVisit = branchId == null && serviceId == null && barberId == null && date == null && time == null
                && !draft.isReviewPending()
                && !model.containsAttribute("conflictMessage")
                && !model.containsAttribute("errorMessage");
        if (freshVisit) {
            draft.setBarberId(null);
            draft.setStartTime(null);
        }
        boolean branchChanged = selectedBranchId != null && !Objects.equals(selectedBranchId, draft.getBranchId());
        draft.setBranchId(selectedBranchId);
        if (branchChanged) {
            draft.setServiceIds(new ArrayList<>());
            draft.setBarberId(null);
            draft.setStartTime(null);
            draft.setStageBookings(List.of());
            draft.setReviewPending(false);
        }

        if (serviceId != null) {
            draft.setServiceIds(new ArrayList<>(List.of(serviceId)));
            draft.setStageBookings(List.of());
            draft.setReviewPending(false);
        }
        if (barberId != null) {
            draft.setBarberId(barberId);
        }
        LocalDate branchToday = bookingToday(selectedBranchId);
        LocalDate selectedDate = date != null ? date : (draft.getAppointmentDate() != null ? draft.getAppointmentDate() : branchToday);
        if (!selectedDate.equals(draft.getAppointmentDate())) draft.setStartTime(null);
        draft.setAppointmentDate(selectedDate);
        if (time != null) {
            draft.setStartTime(time);
        }
        prefillCustomerDefaults(draft, session);
        session.setAttribute(SESSION_BOOKING_DRAFT, draft);

        List<Service> services = selectedBranchId == null
                ? List.of()
                : bookingService.getActiveServices(selectedBranchId);
        List<Barber> barbers = selectedBranchId == null
                ? List.of()
                : bookingService.getEligibleBarbers(selectedBranchId, draft.getServiceIds());
        List<TimeSlotDto> slots = selectedBranchId == null
                ? List.of()
                : bookingService.getAvailableSlots(selectedBranchId, draft.getServiceIds(), draft.getBarberId(), selectedDate);
        List<Barber> allBranchBarbers = selectedBranchId == null
                ? List.of()
                : bookingService.getEligibleBarbers(selectedBranchId, null);

        Map<Long, List<StageOptionView>> stagesByService = new LinkedHashMap<>();
        var barbersByStage = services.isEmpty() ? Map.<Long, List<Long>>of() : scheduleService.getCatalog().stages().stream()
                .collect(java.util.stream.Collectors.toMap(stage -> stage.id(), stage -> stage.barberIds()));
        for (Service svc : services) {
            List<StageOptionView> stageViews = new ArrayList<>();
            for (ServiceStage stage : bookingService.getServiceStages(svc.getId())) {
                stageViews.add(new StageOptionView(
                        stage.getId(),
                        svc.getId(),
                        stage.getName(),
                        stage.getSequenceOrder() != null ? stage.getSequenceOrder() : 1,
                        stage.getEstimatedDurationMinutes() != null ? stage.getEstimatedDurationMinutes() : 30,
                        stage.getMinimumGapMinutes() != null ? stage.getMinimumGapMinutes() : 0,
                        Boolean.TRUE.equals(stage.getIsRequired()), barbersByStage.getOrDefault(stage.getId(), List.of())));
            }
            stagesByService.put(svc.getId(), stageViews);
        }
        List<BarberOptionView> barberOptions = new ArrayList<>();
        Map<Long, Map<Long, BigDecimal>> barberServicePrices = new LinkedHashMap<>();
        for (Barber b : allBranchBarbers) {
            String fullName = b.getAccount() != null ? b.getAccount().getFullName() : "Barber #" + b.getId();
            String level = b.getBarberLevel() != null ? b.getBarberLevel().getName() : "Barber";
            barberOptions.add(new BarberOptionView(b.getId(), fullName, level));
            Map<Long, BigDecimal> pricesForBarber = new LinkedHashMap<>();
            for (Service svc : services) {
                pricesForBarber.put(svc.getId(), bookingService.resolveServicePrice(svc.getId(), b.getId()));
            }
            barberServicePrices.put(b.getId(), pricesForBarber);
        }

        model.addAttribute("branches", branches);
        model.addAttribute("services", services);
        model.addAttribute("barbers", barbers);
        model.addAttribute("slots", slots);
        model.addAttribute("draft", prefillCustomerDefaults(draft, session));
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("minDate", branchToday);
        model.addAttribute("maxDate", branchToday.plusDays(14));
        model.addAttribute("stagesByService", stagesByService);
        model.addAttribute("barberOptions", barberOptions);
        model.addAttribute("barberServicePrices", barberServicePrices);
        model.addAttribute("totalDuration", bookingService.calculateTotalDurationMinutes(draft.getServiceIds()));
        model.addAttribute("estimatedTotal", computeEstimatedTotal(draft.getServiceIds(), draft.getBarberId()));
        model.addAttribute("bookingStartStep", model.containsAttribute("conflictMessage") || model.containsAttribute("errorMessage")
                ? 2 : draft.isReviewPending() ? 3 : 1);
        return "customer/booking";
    }

    @PostMapping("/booking/step1")
    public String submitStep1(@RequestParam(required = false) Long branchId,
                              @RequestParam(required = false) List<Long> serviceIds,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        if (branchId == null && bookingService.getActiveBranches().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Hiện chưa có chi nhánh nào đang hoạt động.");
            return "redirect:/booking";
        }
        if (serviceIds == null || serviceIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn ít nhất một dịch vụ để tiếp tục.");
            return "redirect:/booking";
        }
        BookingDraftDto draft = getOrInitDraft(session);
        draft.setBranchId(branchId);
        draft.setServiceIds(new ArrayList<>(serviceIds));
        draft.setStartTime(null);
        session.setAttribute(SESSION_BOOKING_DRAFT, draft);
        return "redirect:/booking/step2";
    }

    @GetMapping("/booking/step2")
    public String showStep2(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        BookingDraftDto draft = getOrInitDraft(session);
        if (draft.getServiceIds() == null || draft.getServiceIds().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn ít nhất một dịch vụ trước.");
            return "redirect:/booking";
        }
        List<Barber> barbers = bookingService.getEligibleBarbers(draft.getBranchId(), draft.getServiceIds());
        Map<Long, BigDecimal> barberTotals = new LinkedHashMap<>();
        for (Barber barber : barbers) {
            barberTotals.put(barber.getId(), computeEstimatedTotal(draft.getServiceIds(), barber.getId()));
        }

        model.addAttribute("draft", prefillCustomerDefaults(draft, session));
        model.addAttribute("barbers", barbers);
        model.addAttribute("barberTotals", barberTotals);
        model.addAttribute("selectedServices", resolveSelectedServices(draft.getBranchId(), draft.getServiceIds()));
        model.addAttribute("totalDuration", bookingService.calculateTotalDurationMinutes(draft.getServiceIds()));
        model.addAttribute("estimatedTotal", computeEstimatedTotal(draft.getServiceIds(), draft.getBarberId()));
        return "customer/booking-step2-barber";
    }

    @PostMapping("/booking/step2")
    public String submitStep2(@RequestParam(required = false) Long barberId, HttpSession session) {
        BookingDraftDto draft = getOrInitDraft(session);
        draft.setBarberId(barberId);
        draft.setStartTime(null);
        session.setAttribute(SESSION_BOOKING_DRAFT, draft);
        return "redirect:/booking/step3";
    }

    @GetMapping("/booking/step3")
    public String showStep3(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            HttpSession session,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        BookingDraftDto draft = getOrInitDraft(session);
        if (draft.getServiceIds() == null || draft.getServiceIds().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn dịch vụ trước.");
            return "redirect:/booking";
        }

        LocalDate selectedDate = date != null ? date : (draft.getAppointmentDate() != null ? draft.getAppointmentDate() : bookingToday(draft.getBranchId()));
        if (!selectedDate.equals(draft.getAppointmentDate())) draft.setStartTime(null);
        draft.setAppointmentDate(selectedDate);
        prefillCustomerDefaults(draft, session);
        session.setAttribute(SESSION_BOOKING_DRAFT, draft);

        List<LocalDate> dateOptions = new ArrayList<>();
        LocalDate today = bookingToday(draft.getBranchId());
        if (selectedDate.isBefore(today) || selectedDate.isAfter(today.plusDays(14))) {
            selectedDate=today;draft.setAppointmentDate(today);draft.setStartTime(null);
            model.addAttribute("errorMessage","Chỉ được chọn ngày trong khoảng đặt trước 14 ngày.");
        }
        for (int i = 0; i <= 14; i++) {
            dateOptions.add(today.plusDays(i));
        }

        List<TimeSlotDto> slots = bookingService.getAvailableSlots(draft.getBranchId(), draft.getServiceIds(), draft.getBarberId(), selectedDate);
        boolean hasAvailableSlot = slots.stream().anyMatch(TimeSlotDto::isAvailable);

        model.addAttribute("draft", prefillCustomerDefaults(draft, session));
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("dateOptions", dateOptions);
        model.addAttribute("slots", slots);
        model.addAttribute("hasAvailableSlot", hasAvailableSlot);
        boolean barberDayOff=false;
        if (!hasAvailableSlot && draft.getBarberId()!=null
                && resolveSelectedBarber(draft.getBranchId(),draft.getServiceIds(),draft.getBarberId())!=null) {
            var result=scheduleService.getAvailableSlots(draft.getBranchId(),draft.getBarberId(),selectedDate,
                    bookingService.calculateTotalDurationMinutes(draft.getServiceIds()));
            barberDayOff="DAY_OFF".equals(result.reason());
        }
        model.addAttribute("barberDayOff",barberDayOff);
        model.addAttribute("selectedServices", resolveSelectedServices(draft.getBranchId(), draft.getServiceIds()));
        model.addAttribute("selectedBarber", resolveSelectedBarber(draft.getBranchId(), draft.getServiceIds(), draft.getBarberId()));
        model.addAttribute("totalDuration", bookingService.calculateTotalDurationMinutes(draft.getServiceIds()));
        model.addAttribute("estimatedTotal", computeEstimatedTotal(draft.getServiceIds(), draft.getBarberId()));
        return "customer/booking-step3-time";
    }

    @PostMapping("/booking/step3")
    public String submitStep3(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appointmentDate,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                              HttpSession session, RedirectAttributes redirectAttributes) {
        BookingDraftDto draft = getOrInitDraft(session);
        LocalDate today=bookingToday(draft.getBranchId());
        if (draft.getServiceIds()==null || draft.getServiceIds().isEmpty()) return "redirect:/booking";
        if (appointmentDate.isBefore(today) || appointmentDate.isAfter(today.plusDays(14))
                || bookingService.getAvailableSlots(draft.getBranchId(),draft.getServiceIds(),draft.getBarberId(),appointmentDate)
                    .stream().noneMatch(slot->slot.isAvailable() && startTime.equals(slot.getStartTime()))) {
            draft.setStartTime(null);
            redirectAttributes.addFlashAttribute("errorMessage","Giờ đã chọn không còn khả dụng. Vui lòng chọn lại.");
            return "redirect:/booking/step3";
        }
        draft.setAppointmentDate(appointmentDate);
        draft.setStartTime(startTime);
        session.setAttribute(SESSION_BOOKING_DRAFT, draft);
        return "redirect:/booking/step4";
    }

    @GetMapping("/booking/step4")
    public String showStep4(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        BookingDraftDto draft = getOrInitDraft(session);
        if (draft.getServiceIds() == null || draft.getServiceIds().isEmpty()
                || draft.getAppointmentDate() == null || draft.getStartTime() == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn dịch vụ, ngày và khung giờ trước.");
            return "redirect:/booking/step3";
        }
        List<Branch> branches = bookingService.getActiveBranches();
        Branch selectedBranch = branches.stream()
                .filter(b -> b.getId().equals(draft.getBranchId()))
                .findFirst()
                .orElse(branches.isEmpty() ? null : branches.get(0));

        model.addAttribute("draft", prefillCustomerDefaults(draft, session));
        model.addAttribute("branch", selectedBranch);
        model.addAttribute("selectedServices", resolveSelectedServices(draft.getBranchId(), draft.getServiceIds()));
        model.addAttribute("selectedBarber", resolveSelectedBarber(draft.getBranchId(), draft.getServiceIds(), draft.getBarberId()));
        model.addAttribute("totalDuration", bookingService.calculateTotalDurationMinutes(draft.getServiceIds()));
        model.addAttribute("estimatedTotal", computeEstimatedTotal(draft.getServiceIds(), draft.getBarberId()));
        return "customer/booking-step4-confirm";
    }

    @PostMapping("/booking/confirm")
    public String confirmBooking(@ModelAttribute BookingRequestDto request,
                                 @RequestParam(defaultValue = "step4") String source,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        BookingDraftDto draft = getOrInitDraft(session);
        if (request.getBranchId() == null) {
            request.setBranchId(draft.getBranchId());
        }
        if (request.getServiceIds() == null || request.getServiceIds().isEmpty()) {
            request.setServiceIds(draft.getServiceIds());
        }
        if ("step4".equalsIgnoreCase(source)) {
            if (request.getBarberId() == null) {
                request.setBarberId(draft.getBarberId());
            }
            if (request.getAppointmentDate() == null) {
                request.setAppointmentDate(draft.getAppointmentDate());
            }
            if (request.getStartTime() == null) {
                request.setStartTime(draft.getStartTime());
            }
        }
        syncDraftFromRequest(draft, request);
        draft.setStageBookings(List.of());
        session.setAttribute(SESSION_BOOKING_DRAFT, draft);
        // TV1: chủ lịch hẹn luôn lấy từ session do backend xác thực, bỏ qua customerId client gửi lên.
        Long sessionCustomerId = resolveSessionCustomerId(session);
        if (sessionCustomerId == null) {
            return "redirect:/login?loginRequired";
        }
        request.setCustomerId(sessionCustomerId);

        try {
            AppointmentViewDto created = bookingService.createBooking(request);
            session.removeAttribute(SESSION_BOOKING_DRAFT);
            return "redirect:/booking/success/" + created.getAppointmentCode();
        } catch (BookingConflictException ex) {
            draft.setStartTime(null);
            redirectAttributes.addFlashAttribute("conflictMessage", "Giờ vừa chọn đã hết. Bạn có thể chọn giờ khác.");
            redirectAttributes.addFlashAttribute("refreshedSlots", ex.getRefreshedSlots());
            return "single".equalsIgnoreCase(source) ? "redirect:/booking" : "redirect:/booking/step3";
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
            return "single".equalsIgnoreCase(source) ? "redirect:/booking" : "redirect:/booking/step4";
        }
    }

    @PostMapping("/booking/confirm-multi-stage")
    public String confirmMultiStageBooking(@ModelAttribute BookingRequestDto request,
                                           HttpSession session,
                                           RedirectAttributes redirectAttributes) {
        BookingDraftDto draft = getOrInitDraft(session);
        syncDraftFromRequest(draft, request);
        var safeStages = request.getStageBookings() == null
                ? List.<com.BarbershopAppointmentBooking.mvc.dto.booking.StageBookingRequestDto>of()
                : request.getStageBookings().stream().filter(Objects::nonNull).toList();
        draft.setStageBookings(safeStages);
        request.setStageBookings(safeStages);
        session.setAttribute(SESSION_BOOKING_DRAFT, draft);
        // TV1: chủ lịch hẹn luôn lấy từ session do backend xác thực, bỏ qua customerId client gửi lên.
        Long sessionCustomerId = resolveSessionCustomerId(session);
        if (sessionCustomerId == null) {
            return "redirect:/login?loginRequired";
        }
        request.setCustomerId(sessionCustomerId);
        try {
            AppointmentViewDto created = bookingService.createMultiStageBooking(request);
            session.removeAttribute(SESSION_BOOKING_DRAFT);
            return "redirect:/booking/success/" + created.getAppointmentCode();
        } catch (BookingConflictException ex) {
            redirectAttributes.addFlashAttribute("bookingMode", "multi");
            redirectAttributes.addFlashAttribute("conflictMessage",
                    "Một công đoạn vừa hết giờ trống. Hãy kiểm tra giờ từng công đoạn và chọn lại.");
            redirectAttributes.addFlashAttribute("refreshedSlots", ex.getRefreshedSlots());
            return "redirect:/booking";
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("bookingMode", "multi");
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
            return "redirect:/booking";
        }
    }

    @PostMapping("/booking/save-draft")
    public String saveBookingDraft(@ModelAttribute BookingRequestDto request, HttpSession session) {
        var draft = getOrInitDraft(session);
        syncDraftFromRequest(draft, request);
        var safeStages = request.getStageBookings() == null
                ? List.<com.BarbershopAppointmentBooking.mvc.dto.booking.StageBookingRequestDto>of()
                : request.getStageBookings().stream().filter(Objects::nonNull).toList();
        draft.setStageBookings(safeStages);
        request.setStageBookings(safeStages);
        draft.setReviewPending(true);
        return "redirect:/login?loginRequired";
    }

    @GetMapping("/booking/success/{appointmentCode}")
    public String showBookingSuccess(@PathVariable String appointmentCode, HttpSession session, Model model) {
        AppointmentViewDto appointment = bookingService.getAppointmentViewByCode(appointmentCode);
        // TV1: chỉ chủ lịch hẹn hoặc Admin xem được; người khác nhận 404 để không lộ mã có tồn tại.
        Long customerId = resolveSessionCustomerId(session);
        if (!isSessionAdmin(session) && (customerId == null || !Objects.equals(customerId, appointment.getCustomerId()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("appointment", appointment);
        return "customer/booking-success";
    }

    @GetMapping("/booking/stage-times")
    public String stageTimes(@RequestParam Long branchId, @RequestParam Long barberId,
                             @RequestParam Long stageId, @RequestParam LocalDate date, Model model) {
        var availability = scheduleService.getAvailability(branchId, barberId, stageId, date);
        model.addAttribute("times", availability.slots().stream()
                .map(slot -> slot.start().toLocalTime()).toList());
        return "fragments/booking-times :: times";
    }

    @GetMapping("/booking/fragments/slots")
    public String fetchAvailableSlotsFragment(@RequestParam(required = false) Long branchId,
                                              @RequestParam(required = false) List<Long> serviceIds,
                                              @RequestParam(required = false) Long barberId,
                                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                              Model model) {
        model.addAttribute("slots", bookingService.getAvailableSlots(branchId, serviceIds, barberId, date));
        return "customer/fragments/booking-fragments :: bookingSlots";
    }

    @GetMapping("/booking/fragments/reassignment-slots")
    public String fetchReassignmentSlotsFragment(@RequestParam Long appointmentScheduleId,
                                                 @RequestParam(required = false) Long barberId,
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                 @RequestParam(defaultValue = "false") boolean dutySubstitution,
                                                 @RequestParam(defaultValue = "false") boolean perStage,
                                                 HttpSession session,
                                                 Model model) {
        Long customerId = resolveSessionCustomerId(session);
        boolean isAdmin = isSessionAdmin(session);
        try {
            List<String> slotTimes = bookingService.getReassignmentSlots(
                            appointmentScheduleId, barberId, date, dutySubstitution, perStage, customerId, isAdmin)
                    .stream()
                    .filter(s -> s.isAvailable() && s.getStartTime() != null)
                    .map(s -> s.getStartTime().toString().substring(0, 5))
                    .distinct()
                    .sorted()
                    .toList();
            model.addAttribute("slotTimes", slotTimes);
        } catch (BookingException ex) {
            if ("FORBIDDEN".equalsIgnoreCase(ex.getCode())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ex.getMessage());
            }
            model.addAttribute("slotError", ex.getMessage());
            model.addAttribute("slotTimes", List.of());
        }
        return "customer/fragments/booking-fragments :: reassignmentSlots";
    }

    @GetMapping("/booking/fragments/quote")
    public String quoteBookingFragment(@RequestParam Long branchId,
                                       @RequestParam List<Long> serviceIds,
                                       @RequestParam(required = false) Long barberId,
                                       Model model) {
        var services = bookingService.getActiveServices(branchId).stream().map(Service::getId).toList();
        var selected = serviceIds.stream().distinct().toList();
        if (!services.containsAll(selected)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        model.addAttribute("estimatedTotal", computeEstimatedTotal(selected, barberId));
        return "customer/fragments/booking-fragments :: bookingQuote";
    }

    private LocalDate bookingToday(Long branchId) {
        var timezone=scheduleService.getBranches().stream().filter(b->b.getId().equals(branchId))
                .map(b->b.getTimezone()).findFirst().orElse("Asia/Ho_Chi_Minh");
        return LocalDate.now(clock.withZone(ZoneId.of(timezone)));
    }

    private BookingDraftDto getOrInitDraft(HttpSession session) {
        Object existing = session.getAttribute(SESSION_BOOKING_DRAFT);
        if (existing instanceof BookingDraftDto draft) {
            return draft;
        }
        BookingDraftDto draft = new BookingDraftDto();
        session.setAttribute(SESSION_BOOKING_DRAFT, draft);
        return draft;
    }

    private BookingDraftDto prefillCustomerDefaults(BookingDraftDto draft, HttpSession session) {
        Long customerId = resolveSessionCustomerId(session);
        if (customerId == null) {
            return draft;
        }
        boolean needsName = draft.getContactName() == null || draft.getContactName().isBlank();
        boolean needsPhone = draft.getContactPhone() == null || draft.getContactPhone().isBlank();
        boolean needsNote = draft.getNote() == null || draft.getNote().isBlank();
        if (!needsName && !needsPhone && !needsNote) {
            return draft;
        }
        try {
            CustomerProfileViews.Profile profile = customerService.getProfile(customerId);
            if (needsName && profile.fullName() != null) {
                draft.setContactName(profile.fullName());
            }
            if (needsPhone && profile.phone() != null) {
                draft.setContactPhone(profile.phone());
            }
            if (needsNote && profile.defaultHairNote() != null && !profile.defaultHairNote().isBlank()) {
                draft.setNote(profile.defaultHairNote());
            }
        } catch (RuntimeException ignored) {
            // Mock session customer IDs in isolated integration tests may not have full profile rows.
        }
        return draft;
    }

    private void syncDraftFromRequest(BookingDraftDto draft, BookingRequestDto request) {
        draft.setDepositAmount(request.getDepositAmount());
        if (request.getBranchId() != null) {
            draft.setBranchId(request.getBranchId());
        }
        if (request.getServiceIds() != null && !request.getServiceIds().isEmpty()) {
            draft.setServiceIds(new ArrayList<>(request.getServiceIds()));
        }
        draft.setBarberId(request.getBarberId());
        if (request.getAppointmentDate() != null) {
            draft.setAppointmentDate(request.getAppointmentDate());
        }
        draft.setStartTime(request.getStartTime());
        if (request.getContactName() != null) {
            draft.setContactName(request.getContactName());
        }
        if (request.getContactPhone() != null) {
            draft.setContactPhone(request.getContactPhone());
        }
        if (request.getNote() != null) {
            draft.setNote(request.getNote());
        }
    }

    private BigDecimal computeEstimatedTotal(List<Long> serviceIds, Long barberId) {
        if (serviceIds == null || serviceIds.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Long serviceId : serviceIds) {
            total = total.add(bookingService.resolveServicePrice(serviceId, barberId));
        }
        return total;
    }

    private List<Service> resolveSelectedServices(Long branchId, List<Long> serviceIds) {
        List<Service> all = bookingService.getActiveServices(branchId);
        List<Service> selected = new ArrayList<>();
        if (serviceIds == null) {
            return selected;
        }
        for (Service service : all) {
            if (serviceIds.contains(service.getId())) {
                selected.add(service);
            }
        }
        return selected;
    }

    private Barber resolveSelectedBarber(Long branchId, List<Long> serviceIds, Long barberId) {
        if (barberId == null) {
            return null;
        }
        for (Barber barber : bookingService.getEligibleBarbers(branchId, serviceIds)) {
            if (barber.getId().equals(barberId)) {
                return barber;
            }
        }
        return null;
    }

    private Long resolveSessionCustomerId(HttpSession session) {
        Object id = session.getAttribute("loggedInCustomerId");
        if (id instanceof Long customerId) {
            return customerId;
        }
        Object userId = session.getAttribute("currentUserId");
        if (userId instanceof Long customerId) {
            return customerId;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof AccountPrincipal principal
                && Roles.CUSTOMER.equalsIgnoreCase(principal.getRole())) {
            return principal.getAccountId();
        }
        return null;
    }

    public record StageOptionView(Long id,
                                  Long serviceId,
                                  String name,
                                  int sequenceOrder,
                                  int estimatedDurationMinutes,
                                  int minimumGapMinutes,
                                  boolean required,
                                  List<Long> barberIds) {
    }

    public record BarberOptionView(Long id, String name, String level) {
    }

    private boolean isSessionAdmin(HttpSession session) {
        Object role = session.getAttribute("currentUserRole");
        if (role != null && "ADMIN".equalsIgnoreCase(role.toString())) {
            return true;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + Roles.ADMIN).equalsIgnoreCase(a.getAuthority()));
    }
}
