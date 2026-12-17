package com.BarbershopAppointmentBooking.mvc.security;

import com.BarbershopAppointmentBooking.mvc.controller.BookingController;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingDraftDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;

import java.io.IOException;
import java.net.URI;

/**
 * Sau khi đăng nhập: ghi các khóa session dùng chung rồi điều hướng.
 * Ưu tiên trang người dùng đang định mở nếu đúng quyền role; khách đang đặt dở thì quay lại bước xác nhận; còn lại về trang theo role.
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
        String target = null;
        if (saved != null) {
            requestCache.removeRequest(request, response);
            String savedUrl = saved.getRedirectUrl();
            if (isAllowedForRole(savedUrl, request.getContextPath(), role)) {
                target = savedUrl;
            }
        }
        if (target == null) {
            if (Roles.CUSTOMER.equals(role) && session.getAttribute(BookingController.SESSION_BOOKING_DRAFT) != null) {
                var draft = session.getAttribute(BookingController.SESSION_BOOKING_DRAFT);
                boolean openReview = draft instanceof BookingDraftDto bookingDraft
                        && bookingDraft.isReviewPending();
                target = request.getContextPath() + (openReview ? "/booking" : "/booking/step4");
            } else {
                target = request.getContextPath() + Roles.homePath(role);
            }
        }
        response.sendRedirect(target);
    }

    private boolean isAllowedForRole(String savedUrl, String contextPath, String role) {
        if (savedUrl == null || savedUrl.isBlank()) {
            return false;
        }
        String path;
        try {
            path = URI.create(savedUrl).getPath();
        } catch (IllegalArgumentException ex) {
            return false;
        }
        if (path == null) {
            return false;
        }
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if (path.startsWith("/admin") || path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs")) {
            return Roles.ADMIN.equals(role);
        }
        if (path.startsWith("/barber")) {
            return Roles.BARBER.equals(role);
        }
        if (path.startsWith("/booking/success/") || path.startsWith("/booking/ics/")) {
            return Roles.CUSTOMER.equals(role) || Roles.ADMIN.equals(role);
        }
        if (path.startsWith("/my-appointments") || path.startsWith("/customer/dashboard")
                || path.startsWith("/customer/profile") || path.equals("/booking")
                || path.startsWith("/booking/") || path.startsWith("/customer/booking-step3-time")
                || path.startsWith("/reviews")) {
            return Roles.CUSTOMER.equals(role);
        }
        return true;
    }
}
