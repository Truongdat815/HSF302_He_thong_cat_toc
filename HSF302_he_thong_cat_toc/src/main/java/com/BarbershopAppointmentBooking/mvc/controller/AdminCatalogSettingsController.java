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
    private static final String REDIRECT = "redirect:/admin/catalog-settings";
    private final CatalogSettingsService settings;
    private final CatalogService catalog;

    @GetMapping
    public String list(@RequestParam(required = false) Long levelId, @RequestParam(required = false) Long specialtyId,
                       Model model) {
        var data = settings.settings();
        var levelForm = new BarberLevelForm();
        data.levels().stream().filter(level -> level.getId().equals(levelId)).findFirst().ifPresent(level -> {
            levelForm.setName(level.getName());
            levelForm.setDescription(level.getDescription());
            levelForm.setRankOrder(level.getRankOrder());
        });
        var specialtyForm = new SpecialtyForm();
        data.specialties().stream().filter(item -> item.getId().equals(specialtyId)).findFirst().ifPresent(item -> {
            specialtyForm.setName(item.getName());
            specialtyForm.setDescription(item.getDescription());
        });
        model.addAttribute("levelForm", levelForm);
        model.addAttribute("specialtyForm", specialtyForm);
        return render(model, levelId, specialtyId);
    }

    @PostMapping("/levels")
    public String saveLevel(@RequestParam(required = false) Long id,
                            @Valid @ModelAttribute("levelForm") BarberLevelForm form, BindingResult errors,
                            Model model, RedirectAttributes redirect) {
        if (save(errors, () -> settings.saveLevel(id, form))) {
            redirect.addFlashAttribute("notice", "Đã lưu cấp bậc.");
            return REDIRECT;
        }
        return render(model, id, null);
    }

    @PostMapping("/specialties")
    public String saveSpecialty(@RequestParam(required = false) Long id,
                                @Valid @ModelAttribute("specialtyForm") SpecialtyForm form, BindingResult errors,
                                Model model, RedirectAttributes redirect) {
        if (save(errors, () -> settings.saveSpecialty(id, form))) {
            redirect.addFlashAttribute("notice", "Đã lưu chuyên môn.");
            return REDIRECT;
        }
        return render(model, null, id);
    }

    @PostMapping("/prices")
    public String savePrice(@Valid @ModelAttribute("priceForm") ServiceLevelPriceForm form, BindingResult errors,
                            Model model, RedirectAttributes redirect) {
        if (save(errors, () -> settings.savePrice(form))) {
            redirect.addFlashAttribute("notice", "Đã lưu giá theo cấp bậc.");
            return REDIRECT;
        }
        return render(model, null, null);
    }

    @PostMapping("/levels/{id}/status")
    public String levelStatus(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        return changeStatus(() -> settings.setLevelActive(id, active), redirect);
    }

    @PostMapping("/specialties/{id}/status")
    public String specialtyStatus(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        return changeStatus(() -> settings.setSpecialtyActive(id, active), redirect);
    }

    @PostMapping("/prices/{id}/deactivate")
    public String deactivatePrice(@PathVariable Long id, RedirectAttributes redirect) {
        return changeStatus(() -> settings.deactivatePrice(id), redirect);
    }

    private boolean save(BindingResult errors, Runnable action) {
        if (errors.hasErrors()) {
            return false;
        }
        try {
            action.run();
            return true;
        } catch (CatalogValidationException ex) {
            errors.reject("catalog.save", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            errors.reject("catalog.save", "Không thể lưu. Hãy kiểm tra dữ liệu đã tồn tại.");
        }
        return false;
    }

    private String changeStatus(Runnable action, RedirectAttributes redirect) {
        try {
            action.run();
            redirect.addFlashAttribute("notice", "Đã cập nhật trạng thái.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return REDIRECT;
    }

    private String render(Model model, Long levelId, Long specialtyId) {
        if (!model.containsAttribute("levelForm")) {
            model.addAttribute("levelForm", new BarberLevelForm());
        }
        if (!model.containsAttribute("specialtyForm")) {
            model.addAttribute("specialtyForm", new SpecialtyForm());
        }
        if (!model.containsAttribute("priceForm")) {
            model.addAttribute("priceForm", new ServiceLevelPriceForm());
        }
        model.addAttribute("settings", settings.settings());
        model.addAttribute("levels", catalog.levels());
        model.addAttribute("services", settings.serviceOptions());
        model.addAttribute("levelEditingId", levelId);
        model.addAttribute("specialtyEditingId", specialtyId);
        return "admin/catalog-settings";
    }
}
