package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.response.ReportViews;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.ReportService;
import com.BarbershopAppointmentBooking.mvc.utils.CurrentActorResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class AdminDashboardController {

    private final ReportService reportService;
    private final CurrentActorResolver currentActorResolver;

    @GetMapping({"/admin", "/admin/"})
    public String adminRoot() {
        return "redirect:/admin/dashboard";
    }

    @GetMapping({"/admin/dashboard", "/admin/dashboard.html"})
    public String dashboard(@RequestParam(required = false) Long branchId,
                            HttpServletRequest request,
                            HttpSession session,
                            Model model) {
        model.addAttribute("adminDisplayName", currentActorResolver.resolveAdminDisplayName(request, session));

        ReportViews.DashboardView dashboard;
        try {
            dashboard = reportService.getDashboard(branchId);
        } catch (Tv5ValidationException ex) {
            model.addAttribute("failure", ex.getMessage());
            dashboard = reportService.getDashboard(null);
        }

        model.addAttribute("dashboard", dashboard);
        return "admin/dashboard";
    }
}
