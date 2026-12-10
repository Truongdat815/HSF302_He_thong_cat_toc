package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.ResetPasswordRequest;
import com.BarbershopAppointmentBooking.mvc.exception.AuthException;
import com.BarbershopAppointmentBooking.mvc.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** F03: quên mật khẩu. Trang công khai (SecurityConfig). */
@Controller
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    @GetMapping("/forgot-password")
    public String showForgot(Model model) {
        model.addAttribute("expiryMinutes", passwordResetService.getExpiryMinutes());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String requestReset(@RequestParam(required = false) String phoneNumber) {
        passwordResetService.requestReset(phoneNumber);
        // Luôn cùng một kết quả để không lộ SĐT nào đã đăng ký.
        return "redirect:/forgot-password?sent";
    }

    @GetMapping("/reset-password")
    public String showReset(@RequestParam(required = false) String token, Model model) {
        ResetPasswordRequest form = new ResetPasswordRequest();
        form.setToken(token);
        model.addAttribute("resetForm", form);
        model.addAttribute("tokenValid", passwordResetService.isTokenUsable(token));
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@Valid @ModelAttribute("resetForm") ResetPasswordRequest form,
                                BindingResult result, Model model) {
        if (!result.hasFieldErrors("password") && form.getConfirmPassword() != null
                && !form.getConfirmPassword().equals(form.getPassword())) {
            result.rejectValue("confirmPassword", "reset.mismatch", "Mật khẩu nhập lại không khớp.");
        }
        if (!result.hasErrors()) {
            try {
                passwordResetService.resetPassword(form.getToken(), form.getPassword());
                return "redirect:/login?reset";
            } catch (AuthException ex) {
                model.addAttribute("tokenValid", false);
                return "auth/reset-password";
            }
        }
        form.setPassword(null);
        form.setConfirmPassword(null);
        model.addAttribute("tokenValid", passwordResetService.isTokenUsable(form.getToken()));
        return "auth/reset-password";
    }
}
