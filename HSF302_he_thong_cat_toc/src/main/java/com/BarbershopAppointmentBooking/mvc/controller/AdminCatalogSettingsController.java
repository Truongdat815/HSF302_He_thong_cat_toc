package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberLevelForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceLevelPriceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.SpecialtyForm;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import com.BarbershopAppointmentBooking.mvc.service.CatalogSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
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
                       @RequestParam(required = false) Long priceId, Model model) {
        model.addAttribute("levelForm", settings.getLevelForm(levelId));
        model.addAttribute("specialtyForm", settings.getSpecialtyForm(specialtyId));
        model.addAttribute("priceForm", priceId == null ? new ServiceLevelPriceForm() : settings.getPriceForm(priceId));
        model.addAttribute("priceEditingId", priceId);
        model.addAttribute("settings", settings.settings());
        model.addAttribute("levelBonusLimit", settings.levelBonusLimit().max(BigDecimal.ZERO));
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
                redirect.addFlashAttribute("notice", id == null ? "Đã thêm cấp bậc." : "Đã cập nhật cấp bậc.");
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
        model.addAttribute("levelBonusLimit", settings.levelBonusLimit().max(BigDecimal.ZERO));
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
                redirect.addFlashAttribute("notice", id == null ? "Đã thêm chuyên môn." : "Đã cập nhật chuyên môn.");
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
        model.addAttribute("levelBonusLimit", settings.levelBonusLimit().max(BigDecimal.ZERO));
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("services", settings.serviceOptions());
        model.addAttribute("specialtyEditingId", id);
        return "admin/catalog-settings";
    }

    @PostMapping({"/prices", "/prices/{id}/edit"})
    public String savePrice(@PathVariable(required = false) Long id,
                            @Valid @ModelAttribute("priceForm") ServiceLevelPriceForm form, BindingResult errors,
                            Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                if (id == null) {
                    settings.savePrice(form);
                } else {
                    settings.updatePrice(id, form);
                }
                redirect.addFlashAttribute("notice", id == null ? "Đã lưu giá theo cấp bậc." : "Đã cập nhật giá theo cấp bậc.");
                return "redirect:/admin/catalog-settings";
            } catch (CatalogValidationException ex) {
                errors.reject("catalog.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("catalog.save", "Không thể lưu. Hãy kiểm tra dữ liệu đã tồn tại.");
            }
        }
        model.addAttribute("levelForm", new BarberLevelForm());
        model.addAttribute("specialtyForm", new SpecialtyForm());
        model.addAttribute("priceEditingId", id);
        model.addAttribute("settings", settings.settings());
        model.addAttribute("levelBonusLimit", settings.levelBonusLimit().max(BigDecimal.ZERO));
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
            redirect.addFlashAttribute("notice", "Đã ngừng áp dụng mức giá.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return "redirect:/admin/catalog-settings";
    }

    @PostMapping("/prices/{id}/activate")
    public String activatePrice(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            settings.activatePrice(id);
            redirect.addFlashAttribute("notice", "Đã kích hoạt lại mức giá.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return "redirect:/admin/catalog-settings";
    }
}
