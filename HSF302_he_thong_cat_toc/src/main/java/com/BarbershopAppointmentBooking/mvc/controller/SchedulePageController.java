package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SchedulePageController {
    private final BarberPortalService portal;
    public SchedulePageController(BarberPortalService portal) { this.portal=portal; }
    @GetMapping("/admin/schedules")
    public String admin(Model model,HttpServletRequest request) { return page("ADMIN",model,request); }
    @GetMapping({"/barber/schedule", "/barber/calendar"})
    public String barber(Model model,HttpServletRequest request) { return page("BARBER",model,request); }
    @GetMapping("/customer/booking-step3-time")
    public String customer() { return "redirect:/booking/step3"; }
    private String page(String mode,Model model,HttpServletRequest request) {
        model.addAttribute("mode",mode); model.addAttribute("accountId",request.getAttribute("authenticatedAccountId"));
        if ("ADMIN".equals(mode)) {
            model.addAttribute("schedulePage",true);
            return "admin/schedules";
        }
        model.addAttribute("profile",portal.getProfile((Long)request.getAttribute("authenticatedAccountId")));
        return "schedule/workspace";
    }
}
