package com.BarbershopAppointmentBooking.mvc.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Đặt request attribute {@code authenticatedAccountId} từ người đã đăng nhập cho controller của TV3.
 * Không tạo bean (@Component) để filter không bị đăng ký hai lần; SecurityConfig tự thêm vào chuỗi.
 */
public class AuthenticatedAccountFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        request.removeAttribute(AuthSessionKeys.AUTHENTICATED_ACCOUNT_ID);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal principal) {
            request.setAttribute(AuthSessionKeys.AUTHENTICATED_ACCOUNT_ID, principal.getAccountId());
        }
        chain.doFilter(request, response);
    }
}
