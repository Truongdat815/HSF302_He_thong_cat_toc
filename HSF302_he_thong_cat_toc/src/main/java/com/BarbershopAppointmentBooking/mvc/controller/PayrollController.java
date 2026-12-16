package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateBatchForm;
import com.BarbershopAppointmentBooking.mvc.service.CommissionPolicyService;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService;
import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;

@Controller
@RequiredArgsConstructor
public class PayrollController {
    private final PayrollService payroll;
    private final CommissionPolicyService policy;
    private final BarberPortalService barberPortal;
    private final Clock clock;
    private final AdminCatalogBranch catalog;

    private void selectForWrite(Long branchId, HttpServletRequest request, Model model, RedirectAttributes redirect) {
        catalog.select(branchId, null, request, model);
        redirect.addAttribute("branchId", branchId);
    }

    @GetMapping("/admin/payroll")
    public String admin(@RequestParam(required = false) Long branchId, HttpServletRequest request,
                        @RequestParam(required = false) YearMonth month, @RequestParam(required = false) Long barberId,
                        @RequestParam(required = false) LocalDateTime from,
                        @RequestParam(required = false) LocalDateTime to, Model model) {
        var selected = selectedMonth(month);
        model.addAttribute("month", selected);
        catalog.select(branchId, null, request, model);
        Long selectedId = AdminCatalogBranch.id(model);
        if (selectedId == null) return "admin/payroll";
        model.addAttribute("barberId", barberId);
        PayrollService.Period period = null;
        try {
            if (from != null || to != null) period = new PayrollService.Period(from, to);
        } catch (CatalogValidationException ex) {
            model.addAttribute("failure", ex.getMessage());
            model.addAttribute("invalidPeriod", true);
        }
        var page = payroll.statement(selectedId, selected, barberId, period);
        if (barberId != null && page.barbers().stream().noneMatch(b -> b.id().equals(barberId))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Thợ không thuộc chi nhánh đang chọn.");
        }
        model.addAttribute("period", period);
        model.addAttribute("settings", policy.settings(selectedId));
        model.addAttribute("page", page);
        model.addAttribute("totalEarned", page.totals().stream()
                .map(PayrollService.BarberPay::earnedInMonth).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("totalPaid", page.totals().stream()
                .map(PayrollService.BarberPay::paidInMonth).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("totalPayable", page.totals().stream()
                .map(PayrollService.BarberPay::payable).reduce(BigDecimal.ZERO, BigDecimal::add));
        return "admin/payroll";
    }

    @PostMapping("/admin/payroll/rates")
    public String saveRate(@RequestParam Long branchId, HttpServletRequest request, Model model,
                           @RequestParam Long barberId, @RequestParam Long stageId, @RequestParam YearMonth month,
                           @RequestParam LocalDate effectiveFrom,
                           @Valid @ModelAttribute BarberPayRateForm form, BindingResult errors, RedirectAttributes redirect) {
        selectForWrite(branchId, request, model, redirect);
        if (errors.hasErrors()) {
            redirect.addFlashAttribute("failure", errors.getAllErrors().getFirst().getDefaultMessage());
        } else {
            try {
                payroll.saveRate(branchId, barberId, stageId, effectiveFrom, form);
                redirect.addFlashAttribute("notice", "Đã lưu tỷ lệ hoa hồng.");
            } catch (CatalogValidationException | ScheduleException ex) {
                redirect.addFlashAttribute("failure", ex.getMessage());
            }
        }
        redirect.addAttribute("month", month);
        redirect.addAttribute("barberId", barberId);
        return "redirect:/admin/payroll";
    }

    @PostMapping("/admin/payroll/rates/batch")
    public String batch(@RequestParam Long branchId, HttpServletRequest request, Model model,
                        @ModelAttribute BarberPayRateBatchForm form, BindingResult errors,
                        @RequestParam YearMonth month, RedirectAttributes redirect) {
        selectForWrite(branchId, request, model, redirect);
        return configure(month, redirect, "#commission-settings", () -> {
            if (errors.hasErrors()) throw new CatalogValidationException("Kiểm tra lại danh sách thợ, ngày và tỷ lệ.");
            policy.saveBatch(branchId, form);
        }, "Đã lưu tất cả tỷ lệ.");
    }

    @PostMapping("/admin/payroll/rates/{id}/disable")
    public String disable(@RequestParam Long branchId, HttpServletRequest request, Model model,
                          @PathVariable Long id, @RequestParam LocalDate end,
                          @RequestParam YearMonth month, RedirectAttributes redirect) {
        selectForWrite(branchId, request, model, redirect);
        return configure(month, redirect, "#commission-settings", () -> policy.disable(branchId, id, end), "Đã cập nhật ngày ngừng áp dụng.");
    }

    @PostMapping("/admin/payroll/tiers")
    public String tier(HttpServletRequest request, Model model, @RequestParam Long branchId, @RequestParam(required = false) Integer original,
                       @RequestParam(required = false) Integer minimum, @RequestParam(required = false) BigDecimal percent,
                       @RequestParam(defaultValue = "false") boolean remove, @RequestParam YearMonth month,
                       RedirectAttributes redirect) {
        selectForWrite(branchId, request, model, redirect);
        return configure(month, redirect, "#tiers-title", () -> policy.changeTier(branchId, original, minimum, percent, remove),
                remove ? "Đã xóa bậc thưởng." : "Đã lưu bậc thưởng.");
    }

    private String configure(YearMonth month, RedirectAttributes redirect, String anchor, Runnable action, String message) {
        try {
            action.run();
            redirect.addFlashAttribute("notice", message);
        } catch (CatalogValidationException | ScheduleException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        redirect.addAttribute("month", month);
        return "redirect:/admin/payroll" + anchor;
    }

    @PostMapping("/admin/payroll/payouts")
    public String recordPayout(@RequestParam Long branchId, HttpServletRequest request, Model model,
                               @RequestAttribute("authenticatedAccountId") Long adminId,
                               @RequestParam Long barberId, @RequestParam YearMonth month, @RequestParam String reference,
                               @RequestParam BigDecimal expectedAmount,
                               @RequestParam(required = false) LocalDateTime from,
                               @RequestParam(required = false) LocalDateTime to, RedirectAttributes redirect) {
        selectForWrite(branchId, request, model, redirect);
        try {
            var period = from == null && to == null ? null : new PayrollService.Period(from, to);
            payroll.recordPayout(branchId, barberId, adminId, reference, expectedAmount, period);
            redirect.addFlashAttribute("notice", "Đã ghi nhận chi hoa hồng.");
        } catch (CatalogValidationException | ScheduleException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        redirect.addAttribute("month", month);
        redirect.addAttribute("barberId", barberId);
        if (from != null) redirect.addAttribute("from", from.toString());
        if (to != null) redirect.addAttribute("to", to.toString());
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
