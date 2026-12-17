package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.utils.BookingMessages;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.*;
import java.util.Map;

@Controller
public class BarberPortalPageController {
    private final BarberPortalService portal;
    private final Clock clock;
    private final BookingService bookings;

    public BarberPortalPageController(BarberPortalService portal, Clock clock, BookingService bookings) {
        this.portal = portal;
        this.clock = clock;
        this.bookings = bookings;
    }

    @ModelAttribute
    public void shared(@RequestAttribute("authenticatedAccountId") Long barberId,Model model) {
        var profile=portal.getProfile(barberId);
        model.addAttribute("profile",profile);
        model.addAttribute("timeZone",ZoneId.of(profile.timezone()));
        model.addAttribute("statuses",Map.of("PENDING","Chờ hoàn tất đặt lịch","CONFIRMED","Đã đặt lịch",
                "CHECKED_IN","Đã đến tiệm","IN_PROGRESS","Đang phục vụ","COMPLETED","Hoàn thành",
                "CANCELLED","Đã hủy","NO_SHOW","Khách không đến","REJECTED","Đã từ chối"));
        model.addAttribute("paymentStatuses",Map.of("WAITING","Chờ thanh toán cọc","PAID","Đã thu đủ cọc",
                "EXPIRED","Giữ chỗ đã hết hạn","WAIVED","Không còn yêu cầu cọc","NONE","Không có giữ chỗ thanh toán"));
    }
    @GetMapping({"/barber", "/barber/"})
    public String barberRoot() {
        return "redirect:/barber/dashboard";
    }
    @GetMapping("/barber/dashboard")
    public String dashboard(@RequestAttribute("authenticatedAccountId") Long barberId,
            @RequestParam(required=false) LocalDate date,Model model) {
        model.addAttribute("dashboard",portal.getDashboard(barberId,date));
        return "barber/dashboard";
    }
    @GetMapping("/barber/profile")
    public String profile(@RequestAttribute("authenticatedAccountId") Long barberId,Model model) {
        model.addAttribute("portfolio",portal.getPortfolio(barberId));
        return "barber/profile";
    }
    @GetMapping("/barber/appointments/{id}")
    public String task(@RequestAttribute("authenticatedAccountId") Long barberId,@PathVariable Long id,Model model) {
        var task = portal.getTask(barberId, id);
        model.addAttribute("task", task);
        model.addAttribute("startWaitMillis", Math.max(0, task.start().toInstant().toEpochMilli() - clock.millis()));
        model.addAttribute("canCancelPendingChange", bookings.canBarberCancelPendingChange(id, barberId));
        if (task.appointmentEnd() != null) {
            model.addAttribute("endWaitMillis", Math.max(0, task.appointmentEnd().toInstant().toEpochMilli() - clock.millis()));
        }
        return "barber/appointment-detail";
    }

    @PostMapping("/barber/appointments/{id}/no-show")
    public String cancelOverdue(@RequestAttribute("authenticatedAccountId") Long barberId,
                                @PathVariable Long id, @RequestParam String reason,
                                @RequestParam(defaultValue = "false") boolean confirmed,
                                RedirectAttributes redirect) {
        try {
            if (!confirmed) {
                throw new BookingException("CONFIRM_REQUIRED", "Vui lòng xác nhận hủy lịch hẹn.");
            }
            bookings.cancelOverdueAsBarber(id, barberId, reason);
            redirect.addFlashAttribute("successMessage", "Đã hủy lịch hẹn quá giờ.");
        } catch (BookingException ex) {
            redirect.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return "redirect:/barber/appointments/" + id;
    }

    @PostMapping("/barber/appointments/{id}/cancel-pending-change")
    public String cancelPendingChange(@RequestAttribute("authenticatedAccountId") Long barberId,
                                      @PathVariable Long id, @RequestParam String reason, RedirectAttributes redirect) {
        try {
            bookings.cancelPendingChangeAsBarber(id, barberId, reason);
            redirect.addFlashAttribute("successMessage", "Đã hủy lịch hẹn và đóng đề xuất đổi lịch.");
        } catch (BookingException ex) {
            redirect.addFlashAttribute("errorMessage", BookingMessages.localize(ex));
        }
        return "redirect:/barber/appointments/" + id;
    }
    @GetMapping("/barber/appointment-detail")
    public String taskAlias(@RequestAttribute("authenticatedAccountId") Long barberId,@RequestParam Long id,Model model) {
        return task(barberId,id,model);
    }
}
