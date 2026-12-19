package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPortalRequests;
import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/barber")
public class BarberPortalController {
    private final BarberPortalService portal;

    public BarberPortalController(BarberPortalService portal) {
        this.portal = portal;
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestAttribute("authenticatedAccountId") Long barberId,
            @Valid @ModelAttribute BarberPortalRequests.Profile input, RedirectAttributes redirect) {
        portal.updateProfile(barberId, input);
        redirect.addFlashAttribute("successMessage", "Đã lưu hồ sơ.");
        return "redirect:/barber/profile";
    }

    @PostMapping("/avatar")
    public String avatar(@RequestAttribute("authenticatedAccountId") Long barberId,
            @RequestParam MultipartFile image, RedirectAttributes redirect) {
        portal.uploadAvatar(barberId, new BarberPortalRequests.ImageUpload(image));
        redirect.addFlashAttribute("successMessage", "Đã cập nhật ảnh đại diện.");
        return "redirect:/barber/profile";
    }

    @PostMapping("/portfolio")
    public String addPortfolio(@RequestAttribute("authenticatedAccountId") Long barberId,
            @Valid @ModelAttribute BarberPortalRequests.PortfolioMetadata input, @RequestParam MultipartFile image, RedirectAttributes redirect) {
        portal.addPortfolio(barberId, new BarberPortalRequests.PortfolioUpload(input, image));
        redirect.addFlashAttribute("successMessage", "Đã thêm ảnh, chờ quản lý duyệt.");
        return "redirect:/barber/profile";
    }

    @PostMapping("/portfolio/edit")
    public String editPortfolio(@RequestAttribute("authenticatedAccountId") Long barberId,
            @RequestParam Long id, @Valid @ModelAttribute BarberPortalRequests.PortfolioMetadata input, RedirectAttributes redirect) {
        portal.updatePortfolio(barberId, id, input);
        redirect.addFlashAttribute("successMessage", "Đã lưu thông tin ảnh.");
        return "redirect:/barber/profile";
    }

    @PostMapping("/portfolio/order")
    public String order(@RequestAttribute("authenticatedAccountId") Long barberId,
            @Valid @ModelAttribute BarberPortalRequests.PortfolioOrder input, RedirectAttributes redirect) {
        portal.reorderPortfolio(barberId, input);
        redirect.addFlashAttribute("successMessage", "Đã sắp xếp ảnh.");
        return "redirect:/barber/profile";
    }

    @PostMapping("/portfolio/remove")
    public String remove(@RequestAttribute("authenticatedAccountId") Long barberId,
            @RequestParam Long id, RedirectAttributes redirect) {
        portal.removePortfolio(barberId, id);
        redirect.addFlashAttribute("successMessage", "Đã gỡ ảnh.");
        return "redirect:/barber/profile";
    }

    @PostMapping("/appointments/{id}/start")
    public String start(@RequestAttribute("authenticatedAccountId") Long barberId,
            @PathVariable Long id, RedirectAttributes redirect) {
        portal.startTask(barberId, id);
        redirect.addFlashAttribute("successMessage", "Đã bắt đầu phục vụ.");
        return "redirect:/barber/appointments/{id}";
    }

    @PostMapping("/appointments/{id}/complete")
    public String complete(@RequestAttribute("authenticatedAccountId") Long barberId,
            @PathVariable Long id, @Valid @ModelAttribute BarberPortalRequests.Completion input, RedirectAttributes redirect) {
        portal.completeTask(barberId, id, input);
        redirect.addFlashAttribute("successMessage", "Đã hoàn thành công việc.");
        return "redirect:/barber/appointments/{id}";
    }
}
