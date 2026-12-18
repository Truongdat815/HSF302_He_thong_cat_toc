package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerProfileViews;
import com.BarbershopAppointmentBooking.mvc.security.AccountPrincipal;
import com.BarbershopAppointmentBooking.mvc.security.AuthSessionKeys;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class CustomerCatalogController {
    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final CatalogService catalog;
    private final CustomerService customerService;
    private final BookingService bookingService;
    private final Clock clock;

    @GetMapping({"/customer", "/customer/"})
    public String customerRoot(Authentication authentication) {
        if (isAuthenticatedCustomer(authentication)) {
            return "redirect:/customer/dashboard";
        }
        return "redirect:/customer/home";
    }

    @GetMapping({"/customer/dashboard", "/customer/dashboard.html"})
    public String dashboard(Authentication authentication, HttpSession session, Model model) {
        Long customerId = resolveCustomerId(authentication, session);
        if (customerId == null) {
            return "redirect:/login";
        }
        populateDashboardModel(customerId, model);
        return "customer/dashboard";
    }

    @GetMapping("/customer/home")
    public String home(@RequestParam(required = false) String lookupPhone,
                       Authentication authentication, HttpSession session, Model model) {
        if (isAuthenticatedCustomer(authentication) && (lookupPhone == null || lookupPhone.isBlank())) {
            Long customerId = resolveCustomerId(authentication, session);
            if (customerId != null) {
                populateDashboardModel(customerId, model);
                return "customer/dashboard";
            }
        }
        var home = catalog.home();
        model.addAttribute("branches", catalog.branches());
        model.addAttribute("featuredServices", home.featuredServices());
        model.addAttribute("featuredBarbers", home.featuredBarbers());
        model.addAttribute("bookingServices", home.services());
        model.addAttribute("bookingBarbers", home.barbers());
        model.addAttribute("reviewCount", home.reviewCount());
        model.addAttribute("averageRating", home.averageRating());
        populatePhoneLookup(lookupPhone, model);
        return "customer/home";
    }

    private void populatePhoneLookup(String rawPhone, Model model) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return;
        }
        String normalized = PhoneNumbers.normalize(rawPhone);
        model.addAttribute("lookupPhone", normalized.isBlank() ? rawPhone.trim() : normalized);
        model.addAttribute("lookupSearched", true);
        if (!PhoneNumbers.isValid(normalized)) {
            model.addAttribute("lookupError", "Vui lòng nhập số điện thoại hợp lệ (10 chữ số, bắt đầu bằng 0).");
            model.addAttribute("lookupAppointments", List.of());
            return;
        }
        bookingService.findExpiredAppointmentIds().forEach(bookingService::cancelIfExpired);
        Long customerId = customerService.findCustomerIdByPhone(normalized).orElse(null);
        if (customerId == null) {
            model.addAttribute("lookupAppointments", List.of());
            return;
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<AppointmentViewDto> items = bookingService.getCustomerAppointments(customerId, "UPCOMING", null).stream()
                .filter(a -> a.getFirstStartsAt() != null && !a.getFirstStartsAt().isBefore(now.minusHours(2)))
                .toList();
        model.addAttribute("lookupAppointments", items);
    }

    private boolean isAuthenticatedCustomer(Authentication authentication) {
        return authentication != null
                && authentication.getPrincipal() instanceof AccountPrincipal principal
                && Roles.CUSTOMER.equals(principal.getRole());
    }

    private Long resolveCustomerId(Authentication authentication, HttpSession session) {
        if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal principal) {
            return principal.getAccountId();
        }
        if (session != null && session.getAttribute(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID) instanceof Long id) {
            return id;
        }
        return null;
    }

    private void populateDashboardModel(Long customerId, Model model) {
        CustomerProfileViews.Profile profile = customerService.getProfile(customerId);
        var appointments = bookingService.getCustomerAppointments(customerId, "ALL", null);
        var upcomingAppointments = appointments.stream().filter(AppointmentViewDto::isUpcoming).toList();
        model.addAttribute("overdueCount", appointments.stream().filter(AppointmentViewDto::isOverdue).count());
        var latestCompleted = appointments.stream().filter(a -> "COMPLETED".equals(a.getStatus())).findFirst().orElse(null);
        var home = catalog.home();

        model.addAttribute("profile", profile);
        model.addAttribute("upcomingAppointments", upcomingAppointments.stream().limit(3).toList());
        model.addAttribute("upcomingTotalCount", upcomingAppointments.size());
        model.addAttribute("latestCompleted", latestCompleted);
        model.addAttribute("branches", catalog.branches());
        model.addAttribute("featuredServices", home.featuredServices().stream().limit(4).toList());
        model.addAttribute("featuredBarbers", home.featuredBarbers().stream().limit(3).toList());
        model.addAttribute("today", LocalDate.now(DEFAULT_ZONE));
    }

    @GetMapping("/customer/services")
    public String services(@RequestParam(required = false) Long branchId,
                           @RequestParam(required = false) Long categoryId,
                           @RequestParam(required = false) Long levelId,
                           @RequestParam(defaultValue = "") String q,
                           @RequestParam(defaultValue = "") String sort,
                           @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("branches", catalog.branches());
        model.addAttribute("categories", catalog.categories());
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("branchId", branchId);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("levelId", levelId);
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        model.addAttribute("page", catalog.findServices(branchId, categoryId, levelId, q, sort, page));
        return "customer/services";
    }

    @GetMapping("/customer/barbers")
    public String barbers(@RequestParam(required = false) Long branchId,
                          @RequestParam(required = false) Long categoryId,
                          @RequestParam(required = false) Long levelId,
                          @RequestParam(defaultValue = "") String q,
                          @RequestParam(defaultValue = "") String sort,
                          @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("branches", catalog.branches());
        model.addAttribute("categories", catalog.categories());
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("branchId", branchId);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("levelId", levelId);
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        model.addAttribute("page", catalog.findBarbers(branchId, categoryId, levelId, q, sort, page));
        model.addAttribute("bookingDates", catalog.bookingDates());
        return "customer/barbers";
    }
}
