package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.RescheduleRequestDto;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import com.BarbershopAppointmentBooking.mvc.utils.BookingMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/appointments")
@RequiredArgsConstructor
public class AdminAppointmentController {

    private final BookingService bookingService;
    private final CustomerService customerService;

    @GetMapping
    public String listAdminAppointments(@RequestParam(required = false) Long branchId,
                                        @RequestParam(required = false) Long barberId,
                                        @RequestParam(required = false) String status,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                        @RequestParam(required = false) String keyword,
                                        Model model) {
        List<AppointmentViewDto> appointments = bookingService.getAdminAppointments(branchId, barberId, status, date, keyword);
        List<AppointmentViewDto> all = bookingService.getAdminAppointments(branchId, null, null, null, null);

        long confirmedCount = all.stream().filter(a -> "CONFIRMED".equalsIgnoreCase(a.getStatus()) || "PENDING".equalsIgnoreCase(a.getStatus())).count();
        long completedCount = all.stream().filter(a -> "COMPLETED".equalsIgnoreCase(a.getStatus())).count();
        long cancelledCount = all.stream().filter(a -> "CANCELLED".equalsIgnoreCase(a.getStatus())).count();

        model.addAttribute("appointments", appointments);
        model.addAttribute("appointmentChanges", bookingService.getLatestAppointmentChanges(
                appointments.stream().map(AppointmentViewDto::getAppointmentId).toList()).stream()
                .collect(Collectors.groupingBy(change -> change.appointmentId())));
        model.addAttribute("branches", bookingService.getActiveBranches());
        model.addAttribute("barbers", bookingService.getEligibleBarbers(branchId, null));
        model.addAttribute("services", bookingService.getActiveServices(branchId));
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("selectedBarberId", barberId);
        model.addAttribute("selectedStatus", status != null ? status : "ALL");
        model.addAttribute("selectedDate", date);
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("totalCount", all.size());
        model.addAttribute("confirmedCount", confirmedCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("cancelledCount", cancelledCount);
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
        return "redirect:/admin/appointments";
    }

    @PostMapping("/create")
    public String adminCreateBooking(@ModelAttribute BookingRequestDto request,
                                     RedirectAttributes redirectAttributes) {
        request.setPolicyAccepted(true);
        // TV1: chỉ đặt hộ khách đã có tài khoản, tìm theo SĐT; không nhận customerId từ form.
        Long customerId = customerService.findCustomerIdByPhone(request.getContactPhone()).orElse(null);
        if (customerId == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Không tìm thấy khách hàng có số điện thoại này. Khách cần đăng ký tài khoản trước.");
            return "redirect:/admin/appointments";
        }
        request.setCustomerId(customerId);
        try {
            AppointmentViewDto created = bookingService.createBooking(request);
            redirectAttributes.addFlashAttribute("successMessage", "Đã tạo lịch hẹn " + created.getAppointmentCode());
        } catch (BookingException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return "redirect:/admin/appointments";
    }
}
