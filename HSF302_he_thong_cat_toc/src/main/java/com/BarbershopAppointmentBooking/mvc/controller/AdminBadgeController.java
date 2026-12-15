package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.BadgeRuleDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BadgeRuleForm;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.BadgeRuleService;
import com.BarbershopAppointmentBooking.mvc.utils.CurrentActorResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminBadgeController {
    private static final String REDIRECT = "redirect:/admin/badges";

    private final BadgeRuleService badgeRuleService;
    private final CurrentActorResolver currentActorResolver;

    @GetMapping({"/badges", "/badges.html"})
    public String list(@RequestParam(required = false) Long editId,
                       HttpServletRequest request,
                       HttpSession session,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        if (editId != null) {
            try {
                BadgeRuleDto existing = badgeRuleService.getRule(editId);
                BadgeRuleForm form = new BadgeRuleForm();
                form.setName(existing.getName());
                form.setIconUrl(existing.getIconUrl());
                form.setMinimumReviewCount(existing.getMinimumReviewCount());
                form.setMinimumAverageRating(existing.getMinimumAverageRating());
                form.setRankOrder(existing.getRankOrder());
                form.setCommissionBonusPercent(existing.getCommissionBonusPercent());
                form.setStatus(existing.getStatus());
                model.addAttribute("badgeRuleForm", form);
            } catch (Tv5ValidationException ex) {
                redirectAttributes.addFlashAttribute("failure", ex.getMessage());
                return REDIRECT;
            }
        } else if (!model.containsAttribute("badgeRuleForm")) {
            model.addAttribute("badgeRuleForm", new BadgeRuleForm());
        }
        return renderPage(model, request, session, editId);
    }

    @PostMapping("/badges")
    public String create(@Valid @ModelAttribute("badgeRuleForm") BadgeRuleForm form,
                         BindingResult bindingResult,
                         HttpServletRequest request,
                         HttpSession session,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                badgeRuleService.createRule(form);
                redirectAttributes.addFlashAttribute("notice", "Đã tạo quy tắc danh hiệu mới.");
                return REDIRECT;
            } catch (Tv5ValidationException ex) {
                bindingResult.reject("badgeRule.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                bindingResult.reject("badgeRule.save", "Tên hoặc thứ hạng danh hiệu đã tồn tại.");
            }
        }
        return renderPage(model, request, session, null);
    }

    @PostMapping("/badges/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("badgeRuleForm") BadgeRuleForm form,
                         BindingResult bindingResult,
                         HttpServletRequest request,
                         HttpSession session,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                badgeRuleService.updateRule(id, form);
                redirectAttributes.addFlashAttribute("notice", "Đã cập nhật quy tắc danh hiệu.");
                return REDIRECT;
            } catch (Tv5ValidationException ex) {
                bindingResult.reject("badgeRule.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                bindingResult.reject("badgeRule.save", "Tên hoặc thứ hạng danh hiệu đã tồn tại.");
            }
        }
        return renderPage(model, request, session, id);
    }

    @PostMapping("/badges/{id}/status")
    public String setStatus(@PathVariable Long id,
                            @RequestParam boolean active,
                            RedirectAttributes redirectAttributes) {
        try {
            badgeRuleService.setActive(id, active);
            redirectAttributes.addFlashAttribute("notice",
                    active ? "Đã kích hoạt quy tắc danh hiệu." : "Đã tạm tắt quy tắc danh hiệu.");
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("failure", ex.getMessage());
        }
        return REDIRECT;
    }

    private String renderPage(Model model, HttpServletRequest request, HttpSession session, Long editingRuleId) {
        model.addAttribute("adminDisplayName", currentActorResolver.resolveAdminDisplayName(request, session));
        model.addAttribute("pageData", badgeRuleService.getAdminPage());
        model.addAttribute("editingRuleId", editingRuleId);
        return "admin/badges";
    }
}
