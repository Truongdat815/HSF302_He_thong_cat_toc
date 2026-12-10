package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.BarberPortfolioDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPortalRequests;
import com.BarbershopAppointmentBooking.mvc.dto.response.BarberPortalViews;
import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/barber")
public class BarberPortalController {
    private final BarberPortalService portal;
    public BarberPortalController(BarberPortalService portal) { this.portal=portal; }

    @GetMapping("/profile")
    public BarberPortalViews.Profile profile(@RequestAttribute("authenticatedAccountId") Long barberId) {
        return portal.getProfile(barberId);
    }
    @PutMapping("/profile")
    public BarberPortalViews.Profile updateProfile(@RequestAttribute("authenticatedAccountId") Long barberId,
            @Valid @RequestBody BarberPortalRequests.Profile input) {
        return portal.updateProfile(barberId,input);
    }
    @PostMapping(value="/avatar",consumes="multipart/form-data")
    public BarberPortalViews.Profile avatar(@RequestAttribute("authenticatedAccountId") Long barberId,
            @RequestPart("image") MultipartFile image) {
        return portal.uploadAvatar(barberId,new BarberPortalRequests.ImageUpload(image));
    }
    @GetMapping("/portfolio")
    public List<BarberPortfolioDto> portfolio(@RequestAttribute("authenticatedAccountId") Long barberId) {
        return portal.getPortfolio(barberId);
    }
    @PostMapping(value="/portfolio",consumes="multipart/form-data")
    public BarberPortfolioDto addPortfolio(@RequestAttribute("authenticatedAccountId") Long barberId,
            @Valid @RequestPart("metadata") BarberPortalRequests.PortfolioMetadata metadata,
            @RequestPart("image") MultipartFile image) {
        return portal.addPortfolio(barberId,new BarberPortalRequests.PortfolioUpload(metadata,image));
    }
    @PutMapping("/portfolio/{id}")
    public BarberPortfolioDto editPortfolio(@RequestAttribute("authenticatedAccountId") Long barberId,
            @PathVariable Long id,@Valid @RequestBody BarberPortalRequests.PortfolioMetadata input) {
        return portal.updatePortfolio(barberId,id,input);
    }
    @PutMapping("/portfolio/order")
    public List<BarberPortfolioDto> order(@RequestAttribute("authenticatedAccountId") Long barberId,
            @Valid @RequestBody BarberPortalRequests.PortfolioOrder input) {
        return portal.reorderPortfolio(barberId,input);
    }
    @DeleteMapping("/portfolio/{id}")
    public void remove(@RequestAttribute("authenticatedAccountId") Long barberId,@PathVariable Long id) {
        portal.removePortfolio(barberId,id);
    }
    @GetMapping("/dashboard")
    public BarberPortalViews.Dashboard dashboard(@RequestAttribute("authenticatedAccountId") Long barberId,
            @RequestParam(required=false) LocalDate date) {
        return portal.getDashboard(barberId,date);
    }
    @GetMapping("/appointments/{id}")
    public BarberPortalViews.Task task(@RequestAttribute("authenticatedAccountId") Long barberId,@PathVariable Long id) {
        return portal.getTask(barberId,id);
    }

    @PostMapping("/appointments/{id}/start")
    public BarberPortalViews.Task start(@RequestAttribute("authenticatedAccountId") Long barberId,@PathVariable Long id) {
        return portal.startTask(barberId,id);
    }

    @PostMapping("/appointments/{id}/complete")
    public BarberPortalViews.Task complete(@RequestAttribute("authenticatedAccountId") Long barberId,@PathVariable Long id,
            @Valid @RequestBody BarberPortalRequests.Completion input) {
        return portal.completeTask(barberId,id,input);
    }
}
