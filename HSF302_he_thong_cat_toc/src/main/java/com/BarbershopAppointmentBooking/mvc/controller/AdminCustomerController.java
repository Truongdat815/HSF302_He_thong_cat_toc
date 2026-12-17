package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.AdminCustomerCreateRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.AdminCustomerUpdateRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.CustomerTierRequest;
import com.BarbershopAppointmentBooking.mvc.exception.CustomerHasOpenAppointmentsException;
import com.BarbershopAppointmentBooking.mvc.exception.CustomerManagementException;
import com.BarbershopAppointmentBooking.mvc.service.AccountSessionService;
import com.BarbershopAppointmentBooking.mvc.service.AdminCustomerService;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import com.BarbershopAppointmentBooking.mvc.utils.CurrentActorResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** F31: Admin xem danh sách khách, thêm khách tại quầy, gán hạng, khóa/mở khóa tài khoản và quản lý hạng. Chỉ ADMIN (SecurityConfig). */
@Controller
@RequestMapping("/admin/customers")
@RequiredArgsConstructor
public class AdminCustomerController {

    private final AdminCustomerService adminCustomerService;
    private final AccountSessionService accountSessionService;
    private final CustomerService customerService;
    private final CurrentActorResolver currentActorResolver;

    @ModelAttribute("adminDisplayName")
    public String adminDisplayName(HttpServletRequest request, HttpSession session) {
        return currentActorResolver.resolveAdminDisplayName(request, session);
    }

    @GetMapping({"", ".html"})
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long tierId,
                       @RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        model.addAttribute("customers", adminCustomerService.searchCustomers(q, tierId, status, page));
        model.addAttribute("tiers", adminCustomerService.getTiers());
        model.addAttribute("barbers", customerService.getFavoriteBarberOptions());
        if (!model.containsAttribute("tierForm")) {
            model.addAttribute("tierForm", new CustomerTierRequest());
        }
        if (!model.containsAttribute("customerForm")) {
            model.addAttribute("customerForm", new AdminCustomerCreateRequest());
        }
        return "admin/customers";
    }

    @PostMapping({"", "/"})
    public String createCustomer(@Valid @ModelAttribute("customerForm") AdminCustomerCreateRequest form,
                                 BindingResult result, RedirectAttributes redirect) {
        String error = result.hasErrors() ? result.getFieldErrors().getFirst().getDefaultMessage() : null;
        if (error == null) {
            try {
                adminCustomerService.createCustomer(form);
                redirect.addFlashAttribute("successMessage", "Đã thêm khách " + form.getFullName().trim()
                        + ". Khách đăng nhập bằng số điện thoại và mật khẩu vừa tạo.");
                return "redirect:/admin/customers";
            } catch (CustomerManagementException ex) {
                error = ex.getMessage();
            }
        }
        // Mở lại hộp thoại với dữ liệu đã nhập; không gửi lại mật khẩu ra trang.
        form.setPassword(null);
        redirect.addFlashAttribute("errorMessage", error);
        redirect.addFlashAttribute("customerForm", form);
        redirect.addFlashAttribute("openCreateCustomer", true);
        return "redirect:/admin/customers";
    }

    @PostMapping("/{id}/edit")
    public String updateCustomer(@PathVariable Long id,
                                 @Valid @ModelAttribute("customerEditForm") AdminCustomerUpdateRequest form,
                                 BindingResult result,
                                 @RequestParam(required = false) String returnUrl,
                                 RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", result.getFieldErrors().getFirst().getDefaultMessage());
            return back(returnUrl);
        }
        run(redirect, "Đã cập nhật thông tin khách hàng.", () -> adminCustomerService.updateCustomer(id, form));
        return back(returnUrl);
    }

    @PostMapping("/{id}/tier")
    public String assignTier(@PathVariable Long id, @RequestParam(required = false) Long tierId,
                             @RequestParam(required = false) String returnUrl, RedirectAttributes redirect) {
        run(redirect, "Đã cập nhật hạng của khách.", () -> adminCustomerService.assignTier(id, tierId));
        return back(returnUrl);
    }

    @PostMapping("/{id}/status")
    public String setStatus(@PathVariable Long id, @RequestParam boolean active,
                            @RequestParam(defaultValue = "false") boolean cancelOpenAppointments,
                            @RequestParam(required = false) String returnUrl, RedirectAttributes redirect) {
        try {
            int cancelled = adminCustomerService.setCustomerActive(id, active, cancelOpenAppointments);
            if (active) {
                redirect.addFlashAttribute("successMessage", "Đã mở khóa tài khoản khách.");
            } else {
                // Khách đang đăng nhập ở đâu cũng bị đăng xuất ở thao tác kế tiếp, không đặt/hủy/đổi lịch tiếp được.
                accountSessionService.expireSessions(id);
                redirect.addFlashAttribute("successMessage", cancelled > 0
                        ? "Đã khóa tài khoản và hủy " + cancelled + " lịch hẹn chưa xử lý. Khách bị đăng xuất khỏi mọi thiết bị."
                        : "Đã khóa tài khoản khách. Khách bị đăng xuất khỏi mọi thiết bị và không đăng nhập được nữa.");
            }
        } catch (CustomerHasOpenAppointmentsException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
            redirect.addFlashAttribute("lockConflict", new LockConflict(id, ex.getAppointmentCodes(), returnUrl));
        } catch (CustomerManagementException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return back(returnUrl);
    }

    /** Khách còn lịch hẹn chưa xử lý: trang mở hộp thoại để Admin xác nhận khóa và hủy các lịch này. */
    public record LockConflict(Long customerId, java.util.List<String> appointmentCodes, String returnUrl) {
    }

    @PostMapping("/tiers")
    public String createTier(@Valid @ModelAttribute("tierForm") CustomerTierRequest form, BindingResult result,
                             RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", result.getFieldErrors().getFirst().getDefaultMessage());
            redirect.addFlashAttribute("tierForm", form);
            return "redirect:/admin/customers#tiers";
        }
        run(redirect, "Đã thêm hạng mới.", () -> adminCustomerService.createTier(form));
        return "redirect:/admin/customers#tiers";
    }

    @PostMapping("/tiers/{id}/edit")
    public String updateTier(@PathVariable Long id, @Valid @ModelAttribute("tierEditForm") CustomerTierRequest form,
                             BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", result.getFieldErrors().getFirst().getDefaultMessage());
            return "redirect:/admin/customers#tiers";
        }
        run(redirect, "Đã lưu hạng.", () -> adminCustomerService.updateTier(id, form));
        return "redirect:/admin/customers#tiers";
    }

    @PostMapping("/tiers/{id}/status")
    public String setTierStatus(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        run(redirect, active ? "Đã dùng lại hạng." : "Đã ngừng dùng hạng. Khách đang giữ hạng này vẫn giữ.",
                () -> adminCustomerService.setTierActive(id, active));
        return "redirect:/admin/customers#tiers";
    }

    private void run(RedirectAttributes redirect, String success, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("successMessage", success);
        } catch (CustomerManagementException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
    }

    /** Quay lại đúng trang/bộ lọc đang xem; chỉ nhận đường dẫn nội bộ của trang này để tránh chuyển hướng ra ngoài. */
    private String back(String returnUrl) {
        if (returnUrl != null && returnUrl.startsWith("/admin/customers") && !returnUrl.contains("//")
                && !returnUrl.contains("\\") && !returnUrl.contains("\r") && !returnUrl.contains("\n")) {
            return "redirect:" + returnUrl;
        }
        return "redirect:/admin/customers";
    }
}
