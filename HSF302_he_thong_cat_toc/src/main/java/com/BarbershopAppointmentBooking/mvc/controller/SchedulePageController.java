package com.BarbershopAppointmentBooking.mvc.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SchedulePageController {
    @GetMapping({"/admin/schedules","/admin/schedules.html"})
    public String admin(Model model,HttpServletRequest request) { return page("ADMIN",model,request); }
    @GetMapping({"/barber/schedule","/barber/schedule.html","/barber/calendar","/barber/calendar.html"})
    public String barber(Model model,HttpServletRequest request) { return page("BARBER",model,request); }
    @GetMapping({"/customer/booking-step3-time","/customer/booking-step3-time.html"})
    public String customer(Model model,HttpServletRequest request) { return page("CUSTOMER",model,request); }
    private String page(String mode,Model model,HttpServletRequest request) {
        model.addAttribute("mode",mode); model.addAttribute("accountId",request.getAttribute("authenticatedAccountId"));
        return "schedule/workspace";
    }
}
