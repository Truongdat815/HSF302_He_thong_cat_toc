package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class CustomerCatalogController {
    private final CatalogService catalog;

    @GetMapping({"/customer", "/customer/"})
    public String customerRoot() {
        return "redirect:/customer/home";
    }

    @GetMapping("/customer/home")
    public String home(Model model) {
        var home = catalog.home();
        model.addAttribute("branches", catalog.branches());
        model.addAttribute("featuredServices", home.featuredServices());
        model.addAttribute("featuredBarbers", home.featuredBarbers());
        model.addAttribute("bookingServices", home.services());
        model.addAttribute("bookingBarbers", home.barbers());
        model.addAttribute("reviewCount", home.reviewCount());
        model.addAttribute("averageRating", home.averageRating());
        return "customer/home";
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
