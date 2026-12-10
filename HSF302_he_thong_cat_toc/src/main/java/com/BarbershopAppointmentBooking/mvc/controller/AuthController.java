package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.RegisterRequest;
import com.BarbershopAppointmentBooking.mvc.exception.AuthException;
import com.BarbershopAppointmentBooking.mvc.security.AccountPrincipal;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import com.BarbershopAppointmentBooking.mvc.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * F01 đăng ký và trang đăng nhập F02. POST /login và POST /logout do Spring Security xử lý,
 * không khai báo ở đây.
 */
@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/")
    public String home(Authentication authentication) {
        String role = currentRole(authentication);
        return "redirect:" + Roles.homePath(role);
    }

    /** Link cũ trong giao diện (TV2 dùng /auth/login, /auth/register) chuyển sang route chính. */
    @GetMapping("/auth/login")
    public String legacyLogin() {
        return "redirect:/login";
    }

    @GetMapping("/auth/register")
    public String legacyRegister() {
        return "redirect:/register";
    }

    @GetMapping("/login")
    public String showLogin(Authentication authentication, Model model) {
        String role = currentRole(authentication);
        if (role != null) {
            return "redirect:" + Roles.homePath(role);
        }
        model.addAttribute("mode", "login");
        model.addAttribute("registerForm", new RegisterRequest());
        return "auth/login";
    }

    @GetMapping("/register")
    public String showRegister(Authentication authentication, Model model) {
        String role = currentRole(authentication);
        if (role != null) {
            return "redirect:" + Roles.homePath(role);
        }
        model.addAttribute("mode", "register");
        model.addAttribute("registerForm", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerForm") RegisterRequest form,
                           BindingResult result,
                           Model model) {
        if (!result.hasErrors()) {
            try {
                authService.registerCustomer(form);
                return "redirect:/login?registered";
            } catch (AuthException ex) {
                result.rejectValue(ex.getField(), "auth." + ex.getField(), ex.getMessage());
            }
        }
        form.setPassword(null);
        model.addAttribute("mode", "register");
        return "auth/register";
    }

    private String currentRole(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal principal) {
            return principal.getRole();
        }
        return null;
    }
}
