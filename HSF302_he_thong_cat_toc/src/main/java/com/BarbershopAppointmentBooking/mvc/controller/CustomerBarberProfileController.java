package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.BarberProfileService;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class CustomerBarberProfileController {
    private final BarberProfileService barberProfileService;
    private final CatalogService catalogService;

    @ModelAttribute("branches")
    public List<CatalogViews.Option> branches() {
        return catalogService.branches();
    }

    @GetMapping("/customer/barbers/{id}")
    public String profileByPath(@PathVariable Long id, Model model) {
        return renderProfile(id, model);
    }

    @GetMapping({"/customer/barber-profile", "/customer/barber-profile.html"})
    public String profileByQuery(@RequestParam(required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/customer/barbers";
        }
        return renderProfile(id, model);
    }

    @GetMapping("/customer/barbers/{id}/fragments/available-slots")
    public String availableSlots(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long serviceId,
            Model model
    ) {
        try {
            model.addAttribute("availability", barberProfileService.lookupAvailableSlots(id, date, serviceId));
            model.addAttribute("serviceId", serviceId);
            return "customer/fragments/booking-fragments :: barberProfileSlots";
        } catch (Tv5ValidationException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }

    private String renderProfile(Long barberId, Model model) {
        try {
            model.addAttribute("profile", barberProfileService.getPublicProfile(barberId));
            return "customer/barber-profile";
        } catch (Tv5ValidationException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }
}
