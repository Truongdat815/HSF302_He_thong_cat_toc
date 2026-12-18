package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.RescheduleRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.AdminCustomerCreateRequest;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.exception.CustomerManagementException;
import com.BarbershopAppointmentBooking.mvc.service.AdminCustomerService;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import com.BarbershopAppointmentBooking.mvc.service.PaymentService;
import com.BarbershopAppointmentBooking.mvc.utils.BookingMessages;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/appointments")
@RequiredArgsConstructor
public class AdminAppointmentController {

    private static final String DEFAULT_WALKIN_PASSWORD = "Test@123";

    private final BookingService bookingService;
    private final ScheduleService schedules;
    private final CustomerService customerService;
    private final AdminCustomerService adminCustomerService;
    private final PaymentService paymentService;
    private final Clock clock;

    @GetMapping("/{id}")
    public String adminAppointmentDetail(@PathVariable Long id, Model model) {
        AppointmentViewDto appointment;
        try {
            appointment = bookingService.getAppointmentViewById(id);
        } catch (BookingException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy lịch hẹn.");
        }
        model.addAttribute("appointment", appointment);
        model.addAttribute("payment", paymentService.getAppointmentSummary(id));
        model.addAttribute("changes", bookingService.getLatestAppointmentChanges(List.of(id)));
        return "admin/appointment-detail";
    }

    @GetMapping
    public String listAdminAppointments(@RequestParam(required = false) Long branchId,
                                        @RequestParam(required = false) Long barberId,
                                        @RequestParam(required = false) String status,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) String view,
                                        Model model) {
        var branches = bookingService.getActiveBranches();
        var timezone = branches.stream().filter(branch -> branch.getId().equals(branchId)).findFirst()
                .map(branch -> branch.getTimezone()).orElse("Asia/Ho_Chi_Minh");
        var today = LocalDate.now(clock.withZone(ZoneId.of(timezone)));
        boolean unfiltered = view == null && date == null && branchId == null && barberId == null && status == null && keyword == null;
        var filterDate = unfiltered ? today : date;
        var section = view == null ? "all" : view;
        List<AppointmentViewDto> appointments = bookingService.getAdminAppointments(branchId, barberId, status, filterDate, keyword);
        var changes = bookingService.getLatestAppointmentChanges(
                appointments.stream().map(AppointmentViewDto::getAppointmentId).toList()).stream()
                .collect(Collectors.groupingBy(change -> change.appointmentId()));
        var shown = appointments.stream().filter(appointment -> switch (section) {
            case "waiting" -> changes.getOrDefault(appointment.getAppointmentId(), List.of()).stream()
                    .anyMatch(change -> "PENDING".equals(change.status()));
            case "attention" -> !"CANCELLED".equals(appointment.getStatus()) && !"COMPLETED".equals(appointment.getStatus())
                    && changes.getOrDefault(appointment.getAppointmentId(), List.of()).stream()
                    .anyMatch(change -> "DECLINED".equals(change.status()));
            default -> true;
        });
        if (filterDate != null) {
            shown = shown.sorted(Comparator.comparing(appointment -> appointment.getSchedules().stream()
                    .filter(stage -> stage.getStartsAt() != null && stage.getStartsAt().toLocalDate().equals(filterDate))
                    .map(stage -> stage.getStartsAt()).min(Comparator.naturalOrder()).orElse(appointment.getFirstStartsAt()),
                    Comparator.nullsLast(Comparator.naturalOrder())));
        }
        model.addAttribute("appointments", shown.toList());
        model.addAttribute("appointmentChanges", changes);
        model.addAttribute("branches", branches);
        model.addAttribute("barbers", bookingService.getEligibleBarbers(branchId, null));
        model.addAttribute("services", bookingService.getActiveServices(branchId));
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("selectedBarberId", barberId);
        model.addAttribute("selectedStatus", status != null ? status : "ALL");
        model.addAttribute("selectedDate", filterDate);
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("view", section);
        model.addAttribute("today", today);
        model.addAttribute("maxDate", today.plusDays(14));
        var catalog = schedules.getCatalog();
        model.addAttribute("stageOptions", catalog.stages());
        model.addAttribute("barberOptions", catalog.barbers());
        return "admin/appointments";
    }

    @PostMapping("/{id}/cancel")
    public String adminCancelAppointment(@PathVariable Long id,
                                         @RequestParam String reason,
                                         RedirectAttributes redirectAttributes) {
        try {
            bookingService.cancelAppointment(CancelRequestDto.builder()
                    .appointmentId(id)
                    .reason(reason)
                    .adminOverride(true)
                    .build(), null, true);
            redirectAttributes.addFlashAttribute("successMessage", "Quản trị viên đã hủy lịch hẹn.");
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return "redirect:/admin/appointments";
    }

    @PostMapping("/reschedule")
    public String adminRescheduleAppointment(@RequestParam Long appointmentScheduleId,
                                             @RequestParam(required = false) Long newBarberId,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newDate,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime newStartTime,
                                             @RequestParam(required = false) String reason,
                                             @RequestParam(defaultValue = "false") boolean dutySubstitution,
                                             @RequestParam(required = false) Long returnBranchId,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate,
                                             RedirectAttributes redirectAttributes) {
        try {
            bookingService.proposeReschedule(RescheduleRequestDto.builder()
                    .appointmentScheduleId(appointmentScheduleId)
                    .newBarberId(newBarberId)
                    .newDate(newDate)
                    .newStartTime(newStartTime)
                    .reason(reason)
                    .dutySubstitution(dutySubstitution)
                    .build());
            redirectAttributes.addFlashAttribute("successMessage", "Đã gửi đề xuất. Lịch hẹn sẽ đổi sau khi khách xác nhận.");
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        if (returnBranchId != null) redirectAttributes.addAttribute("branchId", returnBranchId);
        if (returnDate != null) redirectAttributes.addAttribute("date", returnDate);
        return "redirect:/admin/appointments";
    }

    @PostMapping("/create")
    public String adminCreateBooking(@ModelAttribute BookingRequestDto request,
                                     RedirectAttributes redirectAttributes) {
        request.setPolicyAccepted(true);
        String phone = PhoneNumbers.normalize(request.getContactPhone());
        if (!PhoneNumbers.isValid(phone)) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Số điện thoại khách hàng không hợp lệ (cần gồm 10 chữ số, bắt đầu bằng 0).");
            return "redirect:/admin/appointments";
        }
        String contactName = request.getContactName() == null ? "" : request.getContactName().trim();
        if (contactName.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng nhập tên khách hàng.");
            return "redirect:/admin/appointments";
        }
        request.setContactPhone(phone);
        request.setContactName(contactName);

        boolean autoCreatedAccount = false;
        Long customerId = customerService.findCustomerIdByPhone(phone).orElse(null);
        if (customerId == null) {
            try {
                AdminCustomerCreateRequest newCustomer = new AdminCustomerCreateRequest();
                newCustomer.setFullName(contactName);
                newCustomer.setPhoneNumber(phone);
                newCustomer.setPassword(DEFAULT_WALKIN_PASSWORD);
                customerId = adminCustomerService.createCustomer(newCustomer);
                autoCreatedAccount = true;
            } catch (CustomerManagementException ex) {
                redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
                return "redirect:/admin/appointments";
            }
        }
        request.setCustomerId(customerId);
        try {
            AppointmentViewDto created = bookingService.createBooking(request);
            if (autoCreatedAccount) {
                redirectAttributes.addFlashAttribute("successMessage",
                        "Đã tạo lịch hẹn " + created.getAppointmentCode()
                                + " và tự động tạo tài khoản khách cho SĐT " + phone
                                + " (mật khẩu mặc định: " + DEFAULT_WALKIN_PASSWORD + ").");
            } else {
                redirectAttributes.addFlashAttribute("successMessage", "Đã tạo lịch hẹn " + created.getAppointmentCode() + " hộ khách hàng.");
            }
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return "redirect:/admin/appointments";
    }

    @GetMapping("/duty")
    public String duty(@RequestParam Long branchId, @RequestParam java.time.LocalDate date, Model model) {
        model.addAttribute("duty", schedules.getDailyRosters(branchId, date, date).stream().findFirst().orElse(null));
        return "fragments/booking-times :: duty";
    }
}
