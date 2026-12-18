package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.ReviewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentScheduleViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingDraftDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.RescheduleRequestDto;
import com.BarbershopAppointmentBooking.mvc.exception.BookingConflictException;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.security.AccountPrincipal;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.PaymentService;
import com.BarbershopAppointmentBooking.mvc.service.ReviewService;
import com.BarbershopAppointmentBooking.mvc.utils.BookingMessages;
import jakarta.servlet.http.HttpSession;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/my-appointments")
@RequiredArgsConstructor
public class CustomerAppointmentController {

    private final BookingService bookingService;
    private final ScheduleService schedules;
    private final ReviewService reviewService;
    private final PaymentService paymentService;

    @GetMapping("/{id}")
    public String appointmentDetail(@PathVariable Long id, HttpSession session, Model model) {
        AppointmentViewDto appointment;
        try {
            appointment = bookingService.getCustomerAppointment(id, resolveSessionCustomerId(session));
        } catch (BookingException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy lịch hẹn.");
        }
        model.addAttribute("appointment", appointment);
        model.addAttribute("payment", paymentService.getAppointmentSummary(id));
        model.addAttribute("changes", bookingService.getLatestAppointmentChanges(List.of(id)));
        boolean canAllowBarberChange = appointment.isCanCancelOrReschedule()
                && appointment.getSchedules().stream().anyMatch(s -> Boolean.TRUE.equals(s.getBarberRequested()));
        model.addAttribute("canAllowBarberChange", canAllowBarberChange);
        return "customer/appointment-detail";
    }

    @PostMapping("/{id}/allow-barber-change")
    public String allowBarberChange(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            bookingService.allowBarberReassignment(id, resolveSessionCustomerId(session));
            redirect.addFlashAttribute("successMessage",
                    "Đã xác nhận cho phép tiệm đề xuất đổi sang thợ khác khi cần. Mọi thay đổi vẫn chờ bạn duyệt cuối cùng.");
        } catch (BookingException ex) {
            redirect.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return "redirect:/my-appointments/" + id;
    }

    @PostMapping("/{id}/changes/{proposalId}/response")
    public String respondToChange(@PathVariable Long id, @PathVariable Long proposalId, @RequestParam boolean accept,
                                  HttpSession session, RedirectAttributes redirect) {
        try {
            bookingService.respondToReschedule(id, proposalId, resolveSessionCustomerId(session), accept);
            redirect.addFlashAttribute("successMessage", accept ? "Đã xác nhận lịch mới." : "Đã từ chối đề xuất. Lịch hiện tại vẫn được giữ.");
        } catch (BookingConflictException ex) {
            redirect.addFlashAttribute("errorMessage", "Khung giờ đề xuất vừa hết chỗ. Vui lòng liên hệ chi nhánh để chọn lịch khác.");
        } catch (BookingException ex) {
            redirect.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return "redirect:/my-appointments/" + id;
    }

    @GetMapping
    public String listMyAppointments(@RequestParam(defaultValue = "UPCOMING") String tab,
                                     @RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) Long reviewDetailId,
                                     HttpSession session,
                                     Model model) {
        Long customerId = resolveSessionCustomerId(session);
        List<AppointmentViewDto> appointments = bookingService.getCustomerAppointments(customerId, tab, keyword);
        List<AppointmentViewDto> all = bookingService.getCustomerAppointments(customerId, "ALL", null);

        List<Long> detailIds = appointments.stream()
                .flatMap(a -> a.getSchedules().stream())
                .map(AppointmentScheduleViewDto::getAppointmentDetailId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, ReviewDto> reviewsByDetailId = reviewService.findByAppointmentDetailIds(detailIds);
        Map<Long, List<AppointmentScheduleViewDto>> reviewTargetsByApptId = new java.util.LinkedHashMap<>();
        Map<Long, List<AppointmentScheduleViewDto>> rescheduleTargetsByApptId = new java.util.LinkedHashMap<>();
        for (AppointmentViewDto appt : appointments) {
            reviewTargetsByApptId.put(appt.getAppointmentId(), collapseComboReviewTargets(appt.getSchedules(), reviewsByDetailId));
            rescheduleTargetsByApptId.put(appt.getAppointmentId(), collapseRescheduleTargets(appt.getSchedules()));
        }

        long upcomingCount = all.stream().filter(AppointmentViewDto::isUpcoming).count();
        model.addAttribute("overdueCount", all.stream().filter(AppointmentViewDto::isOverdue).count());
        long completedCount = all.stream().filter(a -> "COMPLETED".equalsIgnoreCase(a.getStatus())).count();
        long cancelledCount = all.stream().filter(a -> "CANCELLED".equalsIgnoreCase(a.getStatus()) || "NO_SHOW".equalsIgnoreCase(a.getStatus())).count();

        model.addAttribute("appointments", appointments);
        model.addAttribute("pendingChanges", bookingService.getLatestAppointmentChanges(
                appointments.stream().map(AppointmentViewDto::getAppointmentId).toList()).stream()
                .filter(change -> "PENDING".equals(change.status())).map(change -> change.appointmentId())
                .collect(Collectors.toSet()));
        model.addAttribute("reviewsByDetailId", reviewsByDetailId);
        model.addAttribute("reviewTargetsByApptId", reviewTargetsByApptId);
        model.addAttribute("rescheduleTargetsByApptId", rescheduleTargetsByApptId);
        model.addAttribute("reviewDetailId", reviewDetailId);
        model.addAttribute("activeTab", tab.toUpperCase());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("allCount", all.size());
        model.addAttribute("upcomingCount", upcomingCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("cancelledCount", cancelledCount);
        model.addAttribute("barbers", bookingService.getEligibleBarbers(null, null));
        var catalog = schedules.getCatalog();
        model.addAttribute("stageOptions", catalog.stages());
        model.addAttribute("barberOptions", catalog.barbers());
        return "customer/my-appointments";
    }

    @PostMapping("/{id}/cancel")
    public String cancelMyAppointment(@PathVariable Long id,
                                      @RequestParam(required = false) String reason,
                                      @RequestParam(defaultValue = "false") boolean fromDetail,
                                      HttpSession session,
                                      RedirectAttributes redirectAttributes) {
        Long customerId = resolveSessionCustomerId(session);
        try {
            bookingService.cancelAppointment(CancelRequestDto.builder()
                    .appointmentId(id)
                    .reason(reason)
                    .adminOverride(false)
                    .build(), customerId, false);
            redirectAttributes.addFlashAttribute("successMessage", "Đã hủy lịch hẹn thành công.");
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return fromDetail ? "redirect:/my-appointments/" + id : "redirect:/my-appointments";
    }

    @PostMapping("/{id}/reschedule-all")
    public String rescheduleWholeAppointment(@PathVariable Long id,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newDate,
                                             @RequestParam(name = "scheduleIds") Long[] scheduleIds,
                                             @RequestParam(name = "newBarberIds", required = false) String[] newBarberIds,
                                             @RequestParam(name = "newStartTimes") String[] newStartTimes,
                                             @RequestParam(required = false) String reason,
                                             HttpSession session,
                                             RedirectAttributes redirectAttributes) {
        Long customerId = resolveSessionCustomerId(session);
        try {
            if (scheduleIds == null || newStartTimes == null || scheduleIds.length == 0 || scheduleIds.length != newStartTimes.length) {
                throw new BookingException("INVALID_RESCHEDULE", "Vui lòng chọn đầy đủ khung giờ cho tất cả dịch vụ.");
            }
            List<BookingService.RescheduleItemRequest> items = new java.util.ArrayList<>();
            for (int i = 0; i < scheduleIds.length; i++) {
                Long barberId = null;
                if (newBarberIds != null && i < newBarberIds.length && newBarberIds[i] != null && !newBarberIds[i].isBlank()) {
                    barberId = Long.parseLong(newBarberIds[i].trim());
                }
                LocalTime startTime = LocalTime.parse(newStartTimes[i].trim());
                items.add(new BookingService.RescheduleItemRequest(scheduleIds[i], barberId, startTime));
            }
            bookingService.rescheduleAppointment(id, newDate, items, reason, customerId, false);
            redirectAttributes.addFlashAttribute("successMessage", "Đã đổi lịch hẹn thành công.");
        } catch (BookingConflictException | com.BarbershopAppointmentBooking.mvc.exception.ScheduleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        } catch (IllegalArgumentException | java.time.format.DateTimeParseException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Dữ liệu đổi lịch không hợp lệ. Vui lòng chọn lại.");
        }
        return "redirect:/my-appointments";
    }

    @PostMapping("/reschedule")
    public String rescheduleMyAppointment(@RequestParam Long appointmentScheduleId,
                                          @RequestParam(required = false) Long newBarberId,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newDate,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime newStartTime,
                                          @RequestParam(required = false) String reason,
                                          HttpSession session,
                                          RedirectAttributes redirectAttributes) {
        Long customerId = resolveSessionCustomerId(session);
        try {
            bookingService.rescheduleSchedule(RescheduleRequestDto.builder()
                    .appointmentScheduleId(appointmentScheduleId)
                    .newBarberId(newBarberId)
                    .newDate(newDate)
                    .newStartTime(newStartTime)
                    .reason(reason)
                    .build(), customerId, false);
            redirectAttributes.addFlashAttribute("successMessage", "Đã dời lịch hẹn thành công.");
        } catch (BookingConflictException ex) {
            redirectAttributes.addFlashAttribute("conflictMessage", ex.getMessage());
            redirectAttributes.addFlashAttribute("refreshedSlots", ex.getRefreshedSlots());
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return "redirect:/my-appointments";
    }

    @GetMapping("/{id}/rebook")
    public String rebookAppointment(@PathVariable Long id,
                                    HttpSession session,
                                    RedirectAttributes redirectAttributes) {
        Long customerId = resolveSessionCustomerId(session);
        try {
            BookingDraftDto draft = bookingService.prepareRebookDraft(id, customerId);
            session.setAttribute(BookingController.SESSION_BOOKING_DRAFT, draft);
            return "redirect:/booking";
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
            return "redirect:/my-appointments";
        }
    }

    private List<AppointmentScheduleViewDto> collapseRescheduleTargets(List<AppointmentScheduleViewDto> schedules) {
        if (schedules == null || schedules.isEmpty()) {
            return List.of();
        }
        List<AppointmentScheduleViewDto> result = new java.util.ArrayList<>();
        for (AppointmentScheduleViewDto sch : schedules) {
            if (sch == null || sch.getScheduleId() == null) {
                continue;
            }
            if ("COMPLETED".equalsIgnoreCase(sch.getStatus()) || "CANCELLED".equalsIgnoreCase(sch.getStatus())) {
                continue;
            }
            result.add(sch);
        }
        return result;
    }

    private List<AppointmentScheduleViewDto> collapseComboReviewTargets(
            List<AppointmentScheduleViewDto> schedules,
            Map<Long, ReviewDto> reviewsByDetailId) {
        if (schedules == null || schedules.isEmpty()) {
            return List.of();
        }
        List<AppointmentScheduleViewDto> result = new java.util.ArrayList<>();
        Map<Long, Integer> comboIndexByAppointmentServiceId = new java.util.HashMap<>();
        for (AppointmentScheduleViewDto sch : schedules) {
            if (sch == null || sch.getAppointmentDetailId() == null) {
                continue;
            }
            if (Boolean.TRUE.equals(sch.getCombo()) && sch.getAppointmentServiceId() != null) {
                Long apsId = sch.getAppointmentServiceId();
                Integer existingIdx = comboIndexByAppointmentServiceId.get(apsId);
                if (existingIdx == null) {
                    comboIndexByAppointmentServiceId.put(apsId, result.size());
                    result.add(sch);
                } else {
                    AppointmentScheduleViewDto current = result.get(existingIdx);
                    boolean currentReviewed = reviewsByDetailId != null && reviewsByDetailId.containsKey(current.getAppointmentDetailId());
                    boolean candidateReviewed = reviewsByDetailId != null && reviewsByDetailId.containsKey(sch.getAppointmentDetailId());
                    if (!currentReviewed && candidateReviewed) {
                        result.set(existingIdx, sch);
                    }
                }
            } else {
                result.add(sch);
            }
        }
        return result;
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
}
