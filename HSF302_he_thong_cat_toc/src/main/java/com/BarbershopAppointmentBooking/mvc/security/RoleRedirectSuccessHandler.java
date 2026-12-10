package com.BarbershopAppointmentBooking.mvc.security;

import com.BarbershopAppointmentBooking.mvc.controller.BookingController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;

import java.io.IOException;

/**
 * Sau khi đăng nhập: ghi các khóa session dùng chung rồi điều hướng.
 * Ưu tiên trang người dùng đang định mở; khách đang đặt dở thì quay lại bước xác nhận; còn lại về trang theo role.
 */
public class RoleRedirectSuccessHandler implements AuthenticationSuccessHandler {

    private final RequestCache requestCache = new HttpSessionRequestCache();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        HttpSession session = request.getSession();
        String role = null;
        if (authentication.getPrincipal() instanceof AccountPrincipal principal) {
            role = principal.getRole();
            session.setAttribute(AuthSessionKeys.CURRENT_ACCOUNT_ID, principal.getAccountId());
            session.setAttribute(AuthSessionKeys.CURRENT_USER_ROLE, role);
            session.setAttribute(AuthSessionKeys.CURRENT_USER_NAME, principal.getFullName());
            if (Roles.CUSTOMER.equals(role)) {
                session.setAttribute(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, principal.getAccountId());
            } else {
                session.removeAttribute(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID);
            }
        }

        SavedRequest saved = requestCache.getRequest(request, response);
        String target;
        if (saved != null) {
            requestCache.removeRequest(request, response);
            target = saved.getRedirectUrl();
        } else if (Roles.CUSTOMER.equals(role) && session.getAttribute(BookingController.SESSION_BOOKING_DRAFT) != null) {
            target = request.getContextPath() + "/booking/step4";
        } else {
            target = request.getContextPath() + Roles.homePath(role);
        }
        response.sendRedirect(target);
    }
}
