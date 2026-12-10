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

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Controller
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;
    private final CurrentActorResolver currentActorResolver;

    @GetMapping({"/admin/reports", "/admin/reports.html"})
    public String reports(@RequestParam(required = false) String from,
                          @RequestParam(required = false) String to,
                          @RequestParam(required = false) String preset,
                          @RequestParam(required = false) Long branchId,
                          HttpServletRequest request,
                          HttpSession session,
                          Model model) {
        model.addAttribute("adminDisplayName", currentActorResolver.resolveAdminDisplayName(request, session));

        ReportViews.ReportView report;
        try {
            LocalDate fromDate = parseIsoDate(from);
            LocalDate toDate = parseIsoDate(to);
            report = reportService.getReport(fromDate, toDate, preset, branchId);
        } catch (Tv5ValidationException ex) {
            model.addAttribute("failure", ex.getMessage());
            report = loadFallbackReport(branchId);
        }

        model.addAttribute("report", report);
        return "admin/reports";
    }

    private ReportViews.ReportView loadFallbackReport(Long branchId) {
        try {
            return reportService.getReport(null, null, "month", branchId);
        } catch (Tv5ValidationException ex) {
            return reportService.getReport(null, null, "month", null);
        }
    }

    private LocalDate parseIsoDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new Tv5ValidationException("Định dạng ngày không hợp lệ. Vui lòng chọn theo chuẩn YYYY-MM-DD.");
        }
    }
}
