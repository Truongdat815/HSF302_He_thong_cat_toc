package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.ChangePasswordRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.ProfileRequest;
import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerProfileViews;
import com.BarbershopAppointmentBooking.mvc.exception.AuthException;
import com.BarbershopAppointmentBooking.mvc.security.AuthSessionKeys;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** F04: khách xem và sửa hồ sơ của chính mình. ID lấy từ người đăng nhập, không nhận từ form. */
@Controller
@RequiredArgsConstructor
public class CustomerProfileController {

    private final CustomerService customerService;

    @GetMapping({"/customer/profile", "/customer/profile.html"})
    public String showProfile(@RequestAttribute(AuthSessionKeys.AUTHENTICATED_ACCOUNT_ID) Long customerId, Model model) {
        CustomerProfileViews.Profile profile = customerService.getProfile(customerId);
        if (!model.containsAttribute("profileForm")) {
            model.addAttribute("profileForm", customerService.toProfileForm(profile));
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new ChangePasswordRequest());
        }
        fillPage(model, profile);
        return "customer/profile";
    }

    @PostMapping("/customer/profile")
    public String updateProfile(@RequestAttribute(AuthSessionKeys.AUTHENTICATED_ACCOUNT_ID) Long customerId,
                                @Valid @ModelAttribute("profileForm") ProfileRequest form,
                                BindingResult result,
                                HttpSession session,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                CustomerProfileViews.Profile saved = customerService.updateProfile(customerId, form);
                session.setAttribute(AuthSessionKeys.CURRENT_USER_NAME, saved.fullName());
                redirectAttributes.addFlashAttribute("profileSaved", true);
                return "redirect:/customer/profile";
            } catch (AuthException ex) {
                result.rejectValue(ex.getField(), "profile." + ex.getField(), ex.getMessage());
            }
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new ChangePasswordRequest());
        }
        fillPage(model, customerService.getProfile(customerId));
        return "customer/profile";
    }

    @PostMapping("/customer/profile/password")
    public String changePassword(@RequestAttribute(AuthSessionKeys.AUTHENTICATED_ACCOUNT_ID) Long customerId,
                                 @Valid @ModelAttribute("passwordForm") ChangePasswordRequest form,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                customerService.changePassword(customerId, form);
                redirectAttributes.addFlashAttribute("passwordChanged", true);
                return "redirect:/customer/profile#change-password";
            } catch (AuthException ex) {
                result.rejectValue(ex.getField(), "password." + ex.getField(), ex.getMessage());
            }
        }
        CustomerProfileViews.Profile profile = customerService.getProfile(customerId);
        model.addAttribute("profileForm", customerService.toProfileForm(profile));
        fillPage(model, profile);
        return "customer/profile";
    }

    private void fillPage(Model model, CustomerProfileViews.Profile profile) {
        model.addAttribute("profile", profile);
        model.addAttribute("barbers", customerService.getFavoriteBarberOptions());
    }
}
