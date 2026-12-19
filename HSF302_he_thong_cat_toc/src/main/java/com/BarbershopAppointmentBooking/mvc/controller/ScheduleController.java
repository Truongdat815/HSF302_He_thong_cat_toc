package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class ScheduleController {
    private final ScheduleService scheduleService;

    private String back(HttpServletRequest request, RedirectAttributes redirect) {
        for (String key : new String[]{"branchId","barberId","from","to","tab"}) {
            String value = request.getParameter("filter_" + key);
            if (value != null && !value.isBlank() && !redirect.containsAttribute(key)) {
                redirect.addAttribute(key, value);
            }
        }
        return request.getServletPath().startsWith("/barber/") ? "redirect:/barber/schedule" : "redirect:/admin/schedules";
    }

    @ExceptionHandler(ScheduleException.class)
    public String rejected(ScheduleException ex, HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addFlashAttribute("scheduleError", ex.getMessage());
        if (!ex.getAffectedDetailIds().isEmpty() && request.getServletPath().startsWith("/admin/")) {
            redirect.addFlashAttribute("conflicts", scheduleService.getConflicts(ex.getAffectedDetailIds()));
        }
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/branches/{id}/status")
    public String branchStatus(@PathVariable Long id, @Valid @ModelAttribute ScheduleRequests.BranchStatus input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.changeBranchStatus(id,input);
        redirect.addFlashAttribute("scheduleNotice", "Đã cập nhật trạng thái chi nhánh.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/weekly-hours")
    public String weeklyHours(@Valid @ModelAttribute ScheduleRequests.WeeklyHours input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.saveWeeklyHours(input);
        redirect.addFlashAttribute("scheduleNotice", "Đã lưu giờ mở cửa định kỳ.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/branches")
    public String branch(@Valid @ModelAttribute ScheduleRequests.BranchInput input,
            HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addAttribute("branchId", scheduleService.saveBranch(null,input).getId());
        redirect.addFlashAttribute("scheduleNotice", "Đã tạo chi nhánh.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/branches/{id}")
    public String branch(@PathVariable Long id, @Valid @ModelAttribute ScheduleRequests.BranchInput input,
            HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addAttribute("branchId", scheduleService.saveBranch(id,input).getId());
        redirect.addFlashAttribute("scheduleNotice", "Đã cập nhật chi nhánh.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/hours")
    public String hours(@Valid @ModelAttribute ScheduleRequests.Hours input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.saveHours(null,input);
        redirect.addFlashAttribute("scheduleNotice", "Đã thêm khoảng giờ.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/hours/{id}")
    public String hours(@PathVariable Long id, @Valid @ModelAttribute ScheduleRequests.Hours input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.saveHours(id,input);
        redirect.addFlashAttribute("scheduleNotice", "Đã sửa khoảng giờ.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/hours/{id}/cancel")
    public String cancelHours(@PathVariable Long id,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.cancelHours(id);
        redirect.addFlashAttribute("scheduleNotice", "Đã hủy khoảng giờ.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/rosters")
    public String roster(@Valid @ModelAttribute ScheduleRequests.Roster input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.replaceRoster(input);
        redirect.addFlashAttribute("scheduleNotice", "Đã áp dụng mẫu ca.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/daily-rosters")
    public String assignDailyRosters(@Valid @ModelAttribute ScheduleRequests.DailyRoster input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.assignDailyRosters(input);
        redirect.addFlashAttribute("scheduleNotice", "Đã phân công thợ trực.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/daily-rosters/replace")
    public String replaceDuty(@Valid @ModelAttribute ScheduleRequests.DutyReplacement input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.replaceDailyRosterBarber(input);
        redirect.addFlashAttribute("scheduleNotice", "Đã thay thợ trực.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/personal")
    public String personal(@Valid @ModelAttribute ScheduleRequests.Personal input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.addPersonal(input);
        redirect.addFlashAttribute("scheduleNotice", "Đã thêm lịch bận.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/personal/{id}/cancel")
    public String personal(@PathVariable Long id,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.cancelPersonal(id);
        redirect.addFlashAttribute("scheduleNotice", "Đã hủy lịch bận.");
        return back(request, redirect);
    }

    @PostMapping("/barber/schedule/leaves")
    public String requestLeave(@RequestAttribute("authenticatedAccountId") Long accountId, @Valid @ModelAttribute ScheduleRequests.Leave input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.requestLeave(accountId,input);
        redirect.addFlashAttribute("scheduleNotice", "Đã gửi đơn nghỉ. Lịch chỉ bị khóa khi được duyệt.");
        return back(request, redirect);
    }

    @PostMapping("/barber/schedule/leaves/{id}/cancel")
    public String cancelLeave(@PathVariable Long id, @RequestAttribute("authenticatedAccountId") Long accountId,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.cancelPendingLeave(id,accountId);
        redirect.addFlashAttribute("scheduleNotice", "Đã hủy đơn nghỉ.");
        return back(request, redirect);
    }

    @PostMapping("/admin/schedules/leaves/{id}/decision")
    public String decide(@PathVariable Long id, @RequestAttribute("authenticatedAccountId") Long accountId, @Valid @ModelAttribute ScheduleRequests.Decision input,
            HttpServletRequest request, RedirectAttributes redirect) {
        scheduleService.decideLeave(id,accountId,input);
        redirect.addFlashAttribute("scheduleNotice", "Đã cập nhật đơn nghỉ.");
        return back(request, redirect);
    }
}
