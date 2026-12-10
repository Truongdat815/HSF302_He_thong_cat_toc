package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberLevelForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceLevelPriceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.SpecialtyForm;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import com.BarbershopAppointmentBooking.mvc.service.CatalogSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/catalog-settings")
public class AdminCatalogSettingsController {
    private final CatalogSettingsService settings;
    private final CatalogService catalog;

    @GetMapping
    public String list(@RequestParam(required = false) Long levelId, @RequestParam(required = false) Long specialtyId,
                       Model model) {
        model.addAttribute("levelForm", settings.getLevelForm(levelId));
        model.addAttribute("specialtyForm", settings.getSpecialtyForm(specialtyId));
        model.addAttribute("priceForm", new ServiceLevelPriceForm());
        model.addAttribute("settings", settings.settings());
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("services", settings.serviceOptions());
        model.addAttribute("levelEditingId", levelId);
        model.addAttribute("specialtyEditingId", specialtyId);
        return "admin/catalog-settings";
    }

    @PostMapping("/levels")
    public String saveLevel(@RequestParam(required = false) Long id,
                            @Valid @ModelAttribute("levelForm") BarberLevelForm form, BindingResult errors,
                            Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                settings.saveLevel(id, form);
                redirect.addFlashAttribute("notice", "Đã lưu cấp bậc.");
                return "redirect:/admin/catalog-settings";
            } catch (CatalogValidationException ex) {
                errors.reject("catalog.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("catalog.save", "Không thể lưu. Hãy kiểm tra dữ liệu đã tồn tại.");
            }
        }
        model.addAttribute("specialtyForm", new SpecialtyForm());
        model.addAttribute("priceForm", new ServiceLevelPriceForm());
        model.addAttribute("settings", settings.settings());
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("services", settings.serviceOptions());
        model.addAttribute("levelEditingId", id);
        return "admin/catalog-settings";
    }

    @PostMapping("/specialties")
    public String saveSpecialty(@RequestParam(required = false) Long id,
                                @Valid @ModelAttribute("specialtyForm") SpecialtyForm form, BindingResult errors,
                                Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                settings.saveSpecialty(id, form);
                redirect.addFlashAttribute("notice", "Đã lưu chuyên môn.");
                return "redirect:/admin/catalog-settings";
            } catch (CatalogValidationException ex) {
                errors.reject("catalog.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("catalog.save", "Không thể lưu. Hãy kiểm tra dữ liệu đã tồn tại.");
            }
        }
        model.addAttribute("levelForm", new BarberLevelForm());
        model.addAttribute("priceForm", new ServiceLevelPriceForm());
        model.addAttribute("settings", settings.settings());
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("services", settings.serviceOptions());
        model.addAttribute("specialtyEditingId", id);
        return "admin/catalog-settings";
    }

    @PostMapping("/prices")
    public String savePrice(@Valid @ModelAttribute("priceForm") ServiceLevelPriceForm form, BindingResult errors,
                            Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                settings.savePrice(form);
                redirect.addFlashAttribute("notice", "Đã lưu giá theo cấp bậc.");
                return "redirect:/admin/catalog-settings";
            } catch (CatalogValidationException ex) {
                errors.reject("catalog.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("catalog.save", "Không thể lưu. Hãy kiểm tra dữ liệu đã tồn tại.");
            }
        }
        model.addAttribute("levelForm", new BarberLevelForm());
        model.addAttribute("specialtyForm", new SpecialtyForm());
        model.addAttribute("settings", settings.settings());
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("services", settings.serviceOptions());
        return "admin/catalog-settings";
    }

    @PostMapping("/levels/{id}/status")
    public String levelStatus(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        try {
            settings.setLevelActive(id, active);
            redirect.addFlashAttribute("notice", "Đã cập nhật trạng thái.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return "redirect:/admin/catalog-settings";
    }

    @PostMapping("/specialties/{id}/status")
    public String specialtyStatus(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        try {
            settings.setSpecialtyActive(id, active);
            redirect.addFlashAttribute("notice", "Đã cập nhật trạng thái.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return "redirect:/admin/catalog-settings";
    }

    @PostMapping("/prices/{id}/deactivate")
    public String deactivatePrice(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            settings.deactivatePrice(id);
            redirect.addFlashAttribute("notice", "Đã cập nhật trạng thái.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return "redirect:/admin/catalog-settings";
    }
}
