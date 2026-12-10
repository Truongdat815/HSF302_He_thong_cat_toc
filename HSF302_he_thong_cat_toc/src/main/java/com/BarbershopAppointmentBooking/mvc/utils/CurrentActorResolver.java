package com.BarbershopAppointmentBooking.mvc.utils;

import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.AdminRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CurrentActorResolver {
    private static final String ACTIVE = "ACTIVE";

    private final AdminRepository adminRepository;
    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public Long resolveAdminId(HttpServletRequest request, HttpSession session) {
        Long explicitId = extractExplicitAdminId(request, session);
        if (explicitId != null) {
            return adminRepository.findByIdAndAccountStatus(explicitId, ACTIVE)
                    .map(Admin::getId)
                    .orElseThrow(() -> new Tv5ValidationException("Tài khoản quản trị không hợp lệ hoặc đã ngừng hoạt động."));
        }
        return adminRepository.findFirstByAccountStatusOrderByIdAsc(ACTIVE)
                .map(Admin::getId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy tài khoản quản trị đang hoạt động."));
    }

    @Transactional(readOnly = true)
    public String resolveAdminDisplayName(HttpServletRequest request, HttpSession session) {
        Long explicitId = extractExplicitAdminId(request, session);
        Admin admin = explicitId != null
                ? adminRepository.findByIdAndAccountStatus(explicitId, ACTIVE).orElse(null)
                : adminRepository.findFirstByAccountStatusOrderByIdAsc(ACTIVE).orElse(null);
        if (admin != null && admin.getAccount() != null && admin.getAccount().getFullName() != null) {
            return admin.getAccount().getFullName();
        }
        return "Quản trị viên";
    }

    @Transactional(readOnly = true)
    public Long resolveCustomerId(HttpServletRequest request, HttpSession session) {
        if (request != null && request.getAttribute("authenticatedAccountId") instanceof Long accountId) {
            if (customerRepository.existsById(accountId)) {
                return accountId;
            }
        }
        if (session != null) {
            if (session.getAttribute("loggedInCustomerId") instanceof Long customerId) {
                return customerId;
            }
            if (session.getAttribute("currentUserId") instanceof Long userId) {
                Object role = session.getAttribute("currentUserRole");
                if (role == null || "CUSTOMER".equalsIgnoreCase(String.valueOf(role))) {
                    return userId;
                }
            }
        }
        return null;
    }

    private Long extractExplicitAdminId(HttpServletRequest request, HttpSession session) {
        if (request != null && request.getAttribute("authenticatedAccountId") instanceof Long accountId) {
            return accountId;
        }
        if (session != null) {
            if (session.getAttribute("loggedInAdminId") instanceof Long adminId) {
                return adminId;
            }
            Object role = session.getAttribute("currentUserRole");
            if ("ADMIN".equalsIgnoreCase(String.valueOf(role))
                    && session.getAttribute("currentUserId") instanceof Long userId) {
                return userId;
            }
        }
        return null;
    }
}
