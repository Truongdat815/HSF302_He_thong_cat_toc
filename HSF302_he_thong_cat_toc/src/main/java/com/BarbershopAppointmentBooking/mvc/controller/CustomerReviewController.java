package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.ReviewForm;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.ReviewService;
import com.BarbershopAppointmentBooking.mvc.utils.CurrentActorResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URI;

@Controller
@RequiredArgsConstructor
public class CustomerReviewController {
    private static final String DEFAULT_REDIRECT = "/my-appointments?tab=COMPLETED";

    private final ReviewService reviewService;
    private final CurrentActorResolver currentActorResolver;

    @GetMapping("/reviews/new")
    public String reviewFormFallback(@RequestParam(required = false) Long appointmentDetailId,
                                     RedirectAttributes redirectAttributes) {
        redirectAttributes.addAttribute("tab", "COMPLETED");
        if (appointmentDetailId != null) {
            redirectAttributes.addAttribute("reviewDetailId", appointmentDetailId);
        }
        return "redirect:/my-appointments";
    }

    @PostMapping("/reviews")
    public String submitReview(@Valid @ModelAttribute("reviewForm") ReviewForm form,
                               BindingResult bindingResult,
                               HttpServletRequest request,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        String target = resolveSafeRedirectUrl(form != null ? form.getReturnUrl() : null);
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return "redirect:" + target;
        }

        Long customerId = currentActorResolver.resolveCustomerId(request, session);
        try {
            reviewService.createReview(customerId, form);
            redirectAttributes.addFlashAttribute("successMessage", "Cảm ơn bạn đã gửi đánh giá!");
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + target;
    }

    private static String resolveSafeRedirectUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_REDIRECT;
        }
        String trimmed = raw.strip();
        if (!trimmed.startsWith("/") || trimmed.startsWith("//")
                || trimmed.contains("\\") || trimmed.contains("\r") || trimmed.contains("\n")) {
            return DEFAULT_REDIRECT;
        }
        try {
            URI uri = URI.create(trimmed);
            if (uri.getScheme() == null && uri.getHost() == null && uri.getUserInfo() == null) {
                return trimmed;
            }
        } catch (IllegalArgumentException ignored) {
        }
        return DEFAULT_REDIRECT;
    }
}
