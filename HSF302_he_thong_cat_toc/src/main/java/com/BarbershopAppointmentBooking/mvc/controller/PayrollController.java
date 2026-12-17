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
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.PayrollPeriodService;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Controller
@RequiredArgsConstructor
public class PayrollController {
    private final PayrollService payroll;
    private final CommissionPolicyService policy;
    private final BarberPortalService barberPortal;
    private final PayrollPeriodService cycles;
    private final BookingService bookings;
    private final AdminCatalogBranch catalog;
    private final Clock clock;

    // Issue once per form so retries submit the same reference.
    private String payoutReference() {
        var date = LocalDate.now(clock.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
        var suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        return "CHI-" + date.format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + suffix;
    }

    private void selectForWrite(Long branchId, HttpServletRequest request, Model model, RedirectAttributes redirect) {
        catalog.select(branchId, null, request, model);
        redirect.addAttribute("branchId", branchId);
    }

    @GetMapping("/admin/payroll")
    public String admin(@RequestParam(required = false) Long branchId, HttpServletRequest request,
                        @RequestParam(required = false) YearMonth month, @RequestParam(required = false) Long barberId,
                        @RequestParam(required = false) LocalDateTime from,
                        @RequestParam(required = false) LocalDateTime to,
                        @RequestParam(name = "page", defaultValue = "0") int pageIndex, Model model) {

        catalog.select(branchId, null, request, model);
        Long selectedId = AdminCatalogBranch.id(model);
        if (selectedId == null) return "admin/payroll";
        model.addAttribute("payoutReference", payoutReference());
        model.addAttribute("barberId", barberId);
        PayrollService.Period period = null;
        try {
            if (from != null || to != null) period = new PayrollService.Period(from, to);
        } catch (CatalogValidationException ex) {
            model.addAttribute("failure", ex.getMessage());
            model.addAttribute("invalidPeriod", true);
        }
        var page = payroll.statement(selectedId, month, barberId, period);
        model.addAttribute("month",page.cycle().month());
        if (barberId != null && page.barbers().stream().noneMatch(b -> b.id().equals(barberId))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Thợ không thuộc chi nhánh đang chọn.");
        }
        model.addAttribute("period", period);
        model.addAttribute("settings", policy.settings(selectedId));
        model.addAttribute("page", page);
        model.addAttribute("balances", paginate(page.totals(), pageIndex, 5));
        model.addAttribute("totalEarned", page.totals().stream()
                .map(PayrollService.BarberPay::earnedInMonth).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("totalPaid", page.totals().stream()
                .map(PayrollService.BarberPay::paidInMonth).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("totalPayable", page.totals().stream()
                .map(PayrollService.BarberPay::debt).reduce(BigDecimal.ZERO, BigDecimal::add));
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

    @PostMapping("/admin/payroll/closing-day")
    public String closingDay(@RequestParam Long branchId, @RequestParam int day, @RequestParam YearMonth month,
                             HttpServletRequest request, Model model, RedirectAttributes redirect) {
        selectForWrite(branchId,request,model,redirect);
        return configure(month,redirect,"#closing-day",() -> cycles.configure(branchId,day),
                "Đã lưu ngày chốt áp dụng từ kỳ tiếp theo.");
    }

    @PostMapping("/admin/payroll/payouts")
    public String recordPayout(@RequestParam Long branchId, HttpServletRequest request, Model model,
                               @RequestAttribute("authenticatedAccountId") Long adminId,
                               @RequestParam Long barberId, @RequestParam YearMonth month, @RequestParam String reference,
                               @RequestParam BigDecimal amount, @RequestParam String method,
                               @RequestParam(defaultValue="false") boolean detail, RedirectAttributes redirect) {
        selectForWrite(branchId,request,model,redirect);
        try {
            payroll.pay(branchId,barberId,adminId,reference,amount,method,month);
            redirect.addFlashAttribute("notice","Đã ghi nhận chi hoa hồng.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure",ex.getMessage());
        }
        redirect.addAttribute("month",month);
        if (detail) return "redirect:/admin/payroll/barbers/" + barberId;
        redirect.addAttribute("barberId",barberId);
        return "redirect:/admin/payroll";
    }

    @PostMapping("/admin/payroll/barbers/{id}/reverse/{payoutId}")
    public String reverse(@PathVariable Long id, @PathVariable Long payoutId, @RequestParam Long branchId,
                          @RequestAttribute("authenticatedAccountId") Long adminId, @RequestParam YearMonth month,
                          @RequestParam String reason, HttpServletRequest request, Model model, RedirectAttributes redirect) {
        selectForWrite(branchId,request,model,redirect);
        try {
            payroll.reverse(branchId,id,payoutId,adminId,reason);
            redirect.addFlashAttribute("notice","Đã ghi bút toán bù vào kỳ hiện tại.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure",ex.getMessage());
        }
        redirect.addAttribute("month",month);
        return "redirect:/admin/payroll/barbers/" + id;
    }

    @GetMapping("/admin/payroll/barbers/{id}")
    public String employee(@PathVariable Long id, @RequestParam(required=false) Long branchId,
                           @RequestParam(required=false) YearMonth month, @ModelAttribute Filters filters,
                           HttpServletRequest request, Model model) {
        catalog.select(branchId,null,request,model);
        return detail(AdminCatalogBranch.id(model),id,month,filters,true,model);
    }

    @GetMapping("/admin/payroll/barbers/{id}/orders/{appointmentId}")
    public String order(@PathVariable Long id, @PathVariable Long appointmentId, @RequestParam Long branchId,
                        @RequestParam YearMonth month, HttpServletRequest request, Model model) {
        catalog.select(branchId,null,request,model);
        var order = bookings.getAppointmentViewById(appointmentId);
        if (!branchId.equals(order.getBranchId()) || order.getSchedules().stream().noneMatch(s -> id.equals(s.getBarberId())))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        model.addAttribute("order",order);
        model.addAttribute("barberId",id);
        model.addAttribute("month",month);
        return "admin/payroll-order";
    }

    @GetMapping("/barber/commissions")
    public String barber(@RequestAttribute("authenticatedAccountId") Long barberId,
                         @RequestParam(required=false) Long branchId, @RequestParam(required=false) YearMonth month,
                         @ModelAttribute Filters filters, Model model) {
        var options = payroll.branchesFor(barberId);
        if (branchId!=null && options.stream().noneMatch(b -> b.id().equals(branchId)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        model.addAttribute("myBranches",options);
        model.addAttribute("profile",barberPortal.getProfile(barberId));
        return detail(branchId==null ? options.getFirst().id() : branchId,barberId,month,filters,false,model);
    }

    public record Filters(String q, String status, Integer page) {}

    private static <T> PageImpl<T> paginate(List<T> rows, Integer requested, int size) {
        int index = Math.max(0, Math.min(requested == null ? 0 : requested, (rows.size() - 1) / size));
        int start = index * size;
        return new PageImpl<>(rows.subList(start, Math.min(start + size, rows.size())),
                PageRequest.of(index, size), rows.size());
    }

    private String detail(Long branchId, Long id, YearMonth month, Filters filters, boolean admin, Model model) {
        if (branchId==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var data = payroll.statement(branchId,month,id,null);
        if (data.totals().isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var q = filters.q()==null ? "" : filters.q().strip();
        var status = filters.status()==null ? "" : filters.status();
        var rows = data.credits().stream()
                .filter(c -> c.code().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))
                .filter(c -> status.isEmpty() || status.equals(c.status())).toList();
        model.addAttribute("entries", paginate(rows, filters.page(), 20));
        model.addAttribute("isAdmin",admin);
        if (admin) model.addAttribute("payoutReference", payoutReference());
        model.addAttribute("month",data.cycle().month());
        model.addAttribute("page",data);
        model.addAttribute("row",data.totals().getFirst());
        model.addAttribute("detailPath",admin ? "/admin/payroll/barbers/"+id : "/barber/commissions");
        return admin ? "admin/payroll-detail" : "barber/commissions";
    }
}
