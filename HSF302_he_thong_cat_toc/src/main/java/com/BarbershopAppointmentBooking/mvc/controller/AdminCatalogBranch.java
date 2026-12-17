package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.Option;
import com.BarbershopAppointmentBooking.mvc.service.ServiceManagementService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
class AdminCatalogBranch {
    private static final String SESSION_KEY = "adminCatalogBranchId";
    private final ServiceManagementService services;

    void select(Long branchId, Long ownerId, HttpServletRequest request, Model model) {
        var session = request.getSession();
        var branches = services.branches();
        model.addAttribute("branches", branches);
        Long previous = (Long) session.getAttribute(SESSION_KEY);
        boolean reading = "GET".equals(request.getMethod());
        if (!reading && previous != null && branchId != null && !previous.equals(branchId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Chi nhánh đã thay đổi. Hãy tải lại trang trước khi lưu.");
        }
        // A direct link without an existing selection opens the item's own branch.
        Long requested = branchId != null ? branchId : (previous != null ? previous : ownerId);
        if (ownerId != null && !ownerId.equals(requested)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Dữ liệu không thuộc chi nhánh đang chọn.");
        }
        var selected = branches.stream().filter(b -> b.id().equals(requested)).findFirst().orElse(null);
        if (selected == null && (branchId != null || ownerId != null || !reading)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chi nhánh không hợp lệ.");
        }
        if (selected == null && !branches.isEmpty()) selected = branches.getFirst();
        if (selected != null) {
            session.setAttribute(SESSION_KEY, selected.id());
            model.addAttribute("selectedBranch", selected);
        }
    }

    static Long id(Model model) {
        var branch = (Option) model.getAttribute("selectedBranch");
        return branch == null ? null : branch.id();
    }
}
