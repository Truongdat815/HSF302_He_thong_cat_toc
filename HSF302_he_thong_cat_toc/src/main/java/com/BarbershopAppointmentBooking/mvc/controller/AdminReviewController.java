package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.BarberPortfolioDto;
import com.BarbershopAppointmentBooking.mvc.dto.ReviewDto;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.ReviewService;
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

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminReviewController {
    private final ReviewService reviewService;
    private final CurrentActorResolver currentActorResolver;

    @GetMapping({"/reviews", "/reviews.html"})
    public String moderationPage(@RequestParam(defaultValue = "reviews") String tab,
                                 @RequestParam(required = false) String statusFilter,
                                 @RequestParam(required = false) Long barberId,
                                 @RequestParam(required = false) Integer ratingFilter,
                                 @RequestParam(required = false) String keyword,
                                 HttpServletRequest request,
                                 HttpSession session,
                                 Model model) {
        model.addAttribute("adminDisplayName", currentActorResolver.resolveAdminDisplayName(request, session));
        model.addAttribute("pageData", reviewService.getModerationPage(tab, statusFilter, barberId, ratingFilter, keyword));
        return "admin/reviews";
    }

    @PostMapping("/reviews/{id}/status")
    public String updateReviewStatus(@PathVariable Long id,
                                     @RequestParam String status,
                                     @RequestParam(required = false) String statusFilter,
                                     @RequestParam(required = false) Long barberId,
                                     @RequestParam(required = false) Integer ratingFilter,
                                     @RequestParam(required = false) String keyword,
                                     RedirectAttributes redirectAttributes) {
        try {
            ReviewDto updated = reviewService.updateReviewStatus(id, status);
            redirectAttributes.addFlashAttribute("notice",
                    "PUBLISHED".equals(updated.getStatus())
                            ? "Đã công khai đánh giá."
                            : "Đã ẩn đánh giá khỏi trang công khai.");
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("failure", ex.getMessage());
        }
        preserveRedirectParams(redirectAttributes, "reviews", statusFilter, barberId, ratingFilter, keyword);
        return "redirect:/admin/reviews";
    }

    @PostMapping("/portfolios/{id}/status")
    public String updatePortfolioStatus(@PathVariable Long id,
                                        @RequestParam String status,
                                        @RequestParam(required = false) String statusFilter,
                                        @RequestParam(required = false) Long barberId,
                                        @RequestParam(required = false) String keyword,
                                        RedirectAttributes redirectAttributes) {
        try {
            BarberPortfolioDto updated = reviewService.updatePortfolioStatus(id, status);
            String message = switch (updated.getStatus()) {
                case "PUBLISHED" -> "Đã duyệt hiển thị tác phẩm lên hồ sơ công khai.";
                case "ARCHIVED" -> "Đã lưu trữ tác phẩm.";
                default -> "Đã chuyển tác phẩm về trạng thái chờ duyệt.";
            };
            redirectAttributes.addFlashAttribute("notice", message);
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("failure", ex.getMessage());
        }
        preserveRedirectParams(redirectAttributes, "portfolios", statusFilter, barberId, null, keyword);
        return "redirect:/admin/reviews";
    }

    private static void preserveRedirectParams(RedirectAttributes redirectAttributes,
                                               String tab,
                                               String statusFilter,
                                               Long barberId,
                                               Integer ratingFilter,
                                               String keyword) {
        redirectAttributes.addAttribute("tab", tab);
        if (statusFilter != null && !statusFilter.isBlank()) {
            redirectAttributes.addAttribute("statusFilter", statusFilter.strip());
        }
        if (barberId != null) {
            redirectAttributes.addAttribute("barberId", barberId);
        }
        if (ratingFilter != null) {
            redirectAttributes.addAttribute("ratingFilter", ratingFilter);
        }
        if (keyword != null && !keyword.isBlank()) {
            redirectAttributes.addAttribute("keyword", keyword.strip());
        }
    }
}
