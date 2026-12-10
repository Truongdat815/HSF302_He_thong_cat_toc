package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerProfileViews;
import com.BarbershopAppointmentBooking.mvc.security.AccountPrincipal;
import com.BarbershopAppointmentBooking.mvc.security.AuthSessionKeys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Đưa {@code currentUser} vào model của mọi trang để header hiện tên và nút đăng xuất.
 * Chưa đăng nhập thì giá trị là null. Không truy vấn DB: tên lấy từ session (cập nhật khi sửa hồ sơ).
 */
@ControllerAdvice(annotations = Controller.class)
public class CurrentUserAdvice {

    @ModelAttribute("currentUser")
    public CustomerProfileViews.CurrentUser currentUser(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AccountPrincipal principal)) {
            return null;
        }
        String fullName = principal.getFullName();
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(AuthSessionKeys.CURRENT_USER_NAME) instanceof String name) {
            fullName = name;
        }
        return new CustomerProfileViews.CurrentUser(principal.getAccountId(), fullName, principal.getRole());
    }
}
