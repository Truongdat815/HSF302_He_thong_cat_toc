package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.Map;

@Controller
public class BarberPortalPageController {
    private final BarberPortalService portal;
    public BarberPortalPageController(BarberPortalService portal) { this.portal=portal; }

    @ModelAttribute
    public void shared(@RequestAttribute("authenticatedAccountId") Long barberId,Model model) {
        var profile=portal.getProfile(barberId);
        model.addAttribute("profile",profile);
        model.addAttribute("timeZone",ZoneId.of(profile.timezone()));
        model.addAttribute("statuses",Map.of("PENDING","Chờ hoàn tất đặt lịch","CONFIRMED","Đã đặt lịch",
                "CHECKED_IN","Đã đến tiệm","IN_PROGRESS","Đang phục vụ","COMPLETED","Hoàn thành","CANCELLED","Đã hủy","REJECTED","Đã từ chối"));
        model.addAttribute("paymentStatuses",Map.of("WAITING","Chờ thanh toán cọc","PAID","Đã thu đủ cọc",
                "EXPIRED","Giữ chỗ đã hết hạn","NONE","Không có giữ chỗ thanh toán"));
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
        model.addAttribute("task",portal.getTask(barberId,id));
        return "barber/appointment-detail";
    }
    @GetMapping("/barber/appointment-detail")
    public String taskAlias(@RequestAttribute("authenticatedAccountId") Long barberId,@RequestParam Long id,Model model) {
        return task(barberId,id,model);
    }
}
