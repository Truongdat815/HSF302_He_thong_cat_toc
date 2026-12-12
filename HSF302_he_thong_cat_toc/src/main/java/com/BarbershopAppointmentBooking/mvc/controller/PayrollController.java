package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService;
import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

@Controller
@RequiredArgsConstructor
public class PayrollController {
    private final PayrollService payroll;
    private final BarberPortalService barberPortal;
    private final Clock clock;

    @GetMapping("/admin/payroll")
    public String admin(@RequestParam(required = false) YearMonth month, @RequestParam(required = false) Long barberId, Model model) {
        var selected = selectedMonth(month);
        model.addAttribute("month", selected);
        model.addAttribute("barberId", barberId);
        model.addAttribute("page", payroll.month(selected, barberId));
        return "admin/payroll";
    }

    @PostMapping("/admin/payroll/rates")
    public String saveRate(@RequestParam Long barberId, @RequestParam Long stageId, @RequestParam YearMonth month,
                           @RequestParam LocalDate effectiveFrom,
                           @Valid @ModelAttribute BarberPayRateForm form, BindingResult errors, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            redirect.addFlashAttribute("failure", errors.getAllErrors().getFirst().getDefaultMessage());
        } else {
            try {
                payroll.saveRate(barberId, stageId, effectiveFrom, form);
                redirect.addFlashAttribute("notice", "Đã lưu tỷ lệ hoa hồng.");
            } catch (CatalogValidationException | ScheduleException ex) {
                redirect.addFlashAttribute("failure", ex.getMessage());
            }
        }
        redirect.addAttribute("month", month);
        redirect.addAttribute("barberId", barberId);
        return "redirect:/admin/payroll";
    }

    @PostMapping("/admin/payroll/payouts")
    public String recordPayout(@RequestAttribute("authenticatedAccountId") Long adminId,
                               @RequestParam Long barberId, @RequestParam YearMonth month, @RequestParam String reference,
                               @RequestParam BigDecimal expectedAmount, RedirectAttributes redirect) {
        try {
            payroll.recordPayout(barberId, adminId, reference, expectedAmount);
            redirect.addFlashAttribute("notice", "Đã ghi nhận phát hoa hồng.");
        } catch (CatalogValidationException | ScheduleException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        redirect.addAttribute("month", month);
        redirect.addAttribute("barberId", barberId);
        return "redirect:/admin/payroll";
    }

    @GetMapping("/barber/commissions")
    public String barber(@RequestAttribute("authenticatedAccountId") Long barberId,
                         @RequestParam(required = false) YearMonth month, Model model) {
        var selected = selectedMonth(month);
        model.addAttribute("month", selected);
        model.addAttribute("page", payroll.month(selected, barberId));
        model.addAttribute("profile", barberPortal.getProfile(barberId));
        return "barber/commissions";
    }

    private YearMonth selectedMonth(YearMonth month) {
        return month == null ? YearMonth.now(clock.withZone(ZoneId.of("Asia/Ho_Chi_Minh"))) : month;
    }
}
