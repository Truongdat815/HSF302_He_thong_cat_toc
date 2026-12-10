package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class CustomerCatalogController {
    private final CatalogService catalog;
    private final Clock clock;

    @ModelAttribute("branches")
    public List<Option> branches() {
        return catalog.branches();
    }

    @GetMapping({"/customer/home", "/customer/home.html"})
    public String home(Model model) {
        var content = catalog.home();
        model.addAttribute("featuredServices", content.services().stream().limit(3).toList());
        model.addAttribute("featuredBarbers", content.barbers().stream().limit(4).toList());
        model.addAttribute("bookingServices", content.services());
        model.addAttribute("bookingBarbers", content.barbers());
        var reviewed = content.barbers().stream().map(item -> item.stats())
                .filter(stats -> stats.avgRating() != null && stats.reviewCount() > 0).toList();
        long reviewCount = reviewed.stream().mapToLong(stats -> stats.reviewCount()).sum();
        model.addAttribute("reviewCount", reviewCount);
        if (reviewCount > 0) {
            double stars = reviewed.stream().mapToDouble(stats -> stats.avgRating() * stats.reviewCount()).sum();
            model.addAttribute("averageRating", stars / reviewCount);
        }
        return "customer/home";
    }

    @GetMapping({"/customer/services", "/customer/services.html"})
    public String services(@RequestParam(required = false) Long branchId,
                           @RequestParam(required = false) Long categoryId,
                           @RequestParam(required = false) Long levelId,
                           @RequestParam(defaultValue = "") String q,
                           @RequestParam(defaultValue = "") String sort,
                           @RequestParam(defaultValue = "1") int page, Model model) {
        filters(model, branchId, categoryId, levelId, q, sort);
        model.addAttribute("page", catalog.findServices(branchId, categoryId, levelId, q, sort, page));
        return "customer/services";
    }

    @GetMapping({"/customer/barbers", "/customer/barbers.html"})
    public String barbers(@RequestParam(required = false) Long branchId,
                          @RequestParam(required = false) Long categoryId,
                          @RequestParam(required = false) Long levelId,
                          @RequestParam(defaultValue = "") String q,
                          @RequestParam(defaultValue = "") String sort,
                          @RequestParam(defaultValue = "1") int page, Model model) {
        filters(model, branchId, categoryId, levelId, q, sort);
        model.addAttribute("page", catalog.findBarbers(branchId, categoryId, levelId, q, sort, page));
        LocalDate today = LocalDate.now(clock.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
        model.addAttribute("bookingDates", today.datesUntil(today.plusDays(5)).toList());
        return "customer/barbers";
    }

    private void filters(Model model, Long branchId, Long categoryId, Long levelId, String query, String sort) {
        model.addAttribute("categories", catalog.categories());
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("branchId", branchId);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("levelId", levelId);
        model.addAttribute("q", query);
        model.addAttribute("sort", sort);
    }
}
