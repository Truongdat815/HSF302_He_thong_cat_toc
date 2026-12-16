package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.response.NotificationViews;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.NotificationService;
import com.BarbershopAppointmentBooking.mvc.utils.CurrentActorResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/notifications")
public class AdminNotificationController {
    private static final String REDIRECT = "redirect:/admin/notifications";

    private final NotificationService notificationService;
    private final CurrentActorResolver currentActorResolver;

    @GetMapping({"", ".html"})
    public String list(@RequestParam(required = false) String status,
                       @RequestParam(required = false) String channel,
                       @RequestParam(required = false) String type,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       HttpServletRequest request,
                       HttpSession session,
                       Model model) {
        model.addAttribute("adminDisplayName", currentActorResolver.resolveAdminDisplayName(request, session));
        model.addAttribute("pageData", notificationService.getAdminPage(status, channel, type, keyword, page));
        model.addAttribute("statusFilter", normalizeFilter(status));
        model.addAttribute("channelFilter", normalizeFilter(channel));
        model.addAttribute("typeFilter", normalizeFilter(type));
        model.addAttribute("keyword", keyword == null ? "" : keyword.strip());
        return "admin/notifications";
    }

    @PostMapping("/dispatch")
    public String dispatchNow(HttpServletRequest request, RedirectAttributes redirectAttributes) {
        NotificationViews.DispatchSummary summary = notificationService.processDueNotifications();
        redirectAttributes.addFlashAttribute("notice",
                "Đã xử lý " + summary.processedCount() + " thông báo đến hạn: gửi " + summary.sentCount()
                        + ", tự động hủy " + summary.cancelledCount()
                        + ", chờ thử lại " + summary.requeuedCount()
                        + ", thất bại " + summary.failedCount() + ".");
        return redirectToList(request, redirectAttributes);
    }

    @PostMapping("/{id}/retry")
    public String retry(@PathVariable Long id, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            notificationService.retry(id);
            redirectAttributes.addFlashAttribute("notice", "Đã đưa thông báo #" + id + " vào hàng đợi gửi lại.");
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("failure", ex.getMessage());
        }
        return redirectToList(request, redirectAttributes);
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            notificationService.cancel(id);
            redirectAttributes.addFlashAttribute("notice", "Đã hủy thông báo #" + id + ".");
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("failure", ex.getMessage());
        }
        return redirectToList(request, redirectAttributes);
    }

    private String redirectToList(HttpServletRequest request, RedirectAttributes redirect) {
        for (String name : List.of("page", "status", "channel", "type", "keyword")) {
            String value = request.getParameter(name);
            if (value != null && !value.isBlank()) {
                redirect.addAttribute(name, value);
            }
        }
        return REDIRECT;
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return "ALL";
        }
        return value.strip().toUpperCase(Locale.ROOT);
    }
}
