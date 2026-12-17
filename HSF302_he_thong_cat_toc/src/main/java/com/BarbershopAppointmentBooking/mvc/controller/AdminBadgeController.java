package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.BadgeRuleDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BadgeRuleForm;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.BadgeRuleService;
import com.BarbershopAppointmentBooking.mvc.service.MonthlyReviewBonusService;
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

import java.math.BigDecimal;
import java.time.YearMonth;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminBadgeController {
    private static final String REDIRECT = "redirect:/admin/badges";

    private final BadgeRuleService badgeRuleService;
    private final MonthlyReviewBonusService monthlyReviewBonusService;
    private final CurrentActorResolver currentActorResolver;

    @GetMapping({"/badges", "/badges.html"})
    public String list(@RequestParam(required = false) Long editId,
                       @RequestParam(defaultValue = "rules") String tab,
                       @RequestParam(required = false) Long branchId,
                       @RequestParam(required = false) YearMonth month,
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
        return renderPage(model, request, session, editId, tab, branchId, month);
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
        return renderPage(model, request, session, null, "rules", null, null);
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
        return renderPage(model, request, session, id, "rules", null, null);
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

    @PostMapping("/badges/review-tiers")
    public String updateReviewTier(@RequestParam Long branchId,
                                   @RequestParam(required = false) Integer original,
                                   @RequestParam(required = false) BigDecimal originalMinRating,
                                   @RequestParam(required = false) Integer minimum,
                                   @RequestParam(required = false) BigDecimal minRating,
                                   @RequestParam(required = false) BigDecimal percent,
                                   @RequestParam(defaultValue = "false") boolean remove,
                                   @RequestParam(required = false) YearMonth month,
                                   RedirectAttributes redirectAttributes) {
        try {
            monthlyReviewBonusService.changeTier(
                    branchId, original, originalMinRating, minimum, minRating, percent, remove);
            redirectAttributes.addFlashAttribute("notice",
                    remove ? "Đã xóa bậc thưởng đánh giá tháng." : "Đã lưu bậc thưởng đánh giá tháng.");
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("failure", ex.getMessage());
        }
        redirectAttributes.addAttribute("tab", "review-bonus");
        redirectAttributes.addAttribute("branchId", branchId);
        if (month != null) {
            redirectAttributes.addAttribute("month", month);
        }
        return REDIRECT;
    }

    private String renderPage(Model model,
                              HttpServletRequest request,
                              HttpSession session,
                              Long editingRuleId,
                              String tab,
                              Long branchId,
                              YearMonth month) {
        String activeTab = normalizeTab(tab);
        MonthlyReviewBonusService.AdminPreviewPage reviewBonusPage;
        try {
            reviewBonusPage = monthlyReviewBonusService.preview(branchId, month);
        } catch (Tv5ValidationException ex) {
            if (!model.containsAttribute("failure")) {
                model.addAttribute("failure", ex.getMessage());
            }
            reviewBonusPage = monthlyReviewBonusService.preview(null, month);
        }
        model.addAttribute("adminDisplayName", currentActorResolver.resolveAdminDisplayName(request, session));
        model.addAttribute("pageData", badgeRuleService.getAdminPage());
        model.addAttribute("editingRuleId", editingRuleId);
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("reviewBonusPage", reviewBonusPage);
        model.addAttribute("selectedBranchId", reviewBonusPage.branchId());
        model.addAttribute("selectedMonth", reviewBonusPage.month() != null ? reviewBonusPage.month() : month);
        return "admin/badges";
    }

    private static String normalizeTab(String tab) {
        if ("previews".equals(tab) || "review-bonus".equals(tab)) {
            return tab;
        }
        return "rules";
    }
}
