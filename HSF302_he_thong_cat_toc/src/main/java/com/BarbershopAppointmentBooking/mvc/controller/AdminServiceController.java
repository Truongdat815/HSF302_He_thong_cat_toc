package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.ComboForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceStageForm;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.service.ServiceManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminServiceController {

    private final ServiceManagementService services;

    @GetMapping("/services")
    public String list(Model model) {
        model.addAttribute("rows", services.list());
        return "admin/services";
    }

    @GetMapping("/services/new")
    public String add(Model model) {
        model.addAttribute("serviceForm", new ServiceForm());
        model.addAttribute("rows", services.list());
        model.addAttribute("branches", services.branches());
        model.addAttribute("categories", services.categories());
        model.addAttribute("showServiceForm", true);
        return "admin/services";
    }

    @GetMapping("/services/{id}/edit")
    public String edit(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        if (Boolean.TRUE.equals(services.get(id).getIsCombo())) {
            redirect.addAttribute("id", id);
            return "redirect:/admin/services/combos/{id}/edit";
        }
        model.addAttribute("serviceForm", services.getEditForm(id));
        model.addAttribute("rows", services.list());
        model.addAttribute("branches", services.branches());
        model.addAttribute("categories", services.categories());
        model.addAttribute("editingId", id);
        model.addAttribute("showServiceForm", true);
        return "admin/services";
    }

    @PostMapping("/services")
    public String create(@Valid @ModelAttribute("serviceForm") ServiceForm form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                Long id = services.create(form);
                redirect.addFlashAttribute("notice", "Đã thêm dịch vụ. Hãy thêm công đoạn trước khi kích hoạt.");
                redirect.addAttribute("id", id);
                return "redirect:/admin/services/{id}/stages";
            } catch (CatalogValidationException ex) {
                errors.reject("service.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("service.save", "Không thể lưu dịch vụ với dữ liệu đã nhập.");
            }
        }
        model.addAttribute("rows", services.list());
        model.addAttribute("branches", services.branches());
        model.addAttribute("categories", services.categories());
        model.addAttribute("showServiceForm", true);
        return "admin/services";
    }

    @PostMapping("/services/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("serviceForm") ServiceForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (Boolean.TRUE.equals(services.get(id).getIsCombo())) {
            redirect.addAttribute("id", id);
            return "redirect:/admin/services/combos/{id}/edit";
        }
        if (!errors.hasErrors()) {
            try {
                services.update(id, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật dịch vụ.");
                return "redirect:/admin/services";
            } catch (CatalogValidationException ex) {
                errors.reject("service.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("service.save", "Không thể lưu dịch vụ với dữ liệu đã nhập.");
            }
        }
        model.addAttribute("rows", services.list());
        model.addAttribute("branches", services.branches());
        model.addAttribute("categories", services.categories());
        model.addAttribute("editingId", id);
        model.addAttribute("showServiceForm", true);
        return "admin/services";
    }

    @GetMapping("/services/combos/new")
    public String addCombo(Model model) {
        model.addAttribute("comboForm", new ComboForm());
        model.addAttribute("rows", services.list());
        model.addAttribute("branches", services.branches());
        model.addAttribute("categories", services.categories());
        model.addAttribute("showComboForm", true);
        return "admin/services";
    }

    @GetMapping("/services/combos/{id}/edit")
    public String editCombo(@PathVariable Long id, Model model) {
        var form = services.getComboEditForm(id);
        model.addAttribute("comboForm", form);
        model.addAttribute("rows", services.list());
        model.addAttribute("branches", services.branches());
        model.addAttribute("categories", services.categories());
        model.addAttribute("editingId", id);
        var comboStages = services.getComboStages(id);
        model.addAttribute("comboStages", comboStages);
        model.addAttribute("legacyCombo", comboStages.serviceIds().isEmpty());
        model.addAttribute("showComboForm", true);
        return "admin/services";
    }

    @PostMapping("/services/combos")
    public String createCombo(@Valid @ModelAttribute("comboForm") ComboForm form, BindingResult errors,
                              Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                services.createCombo(form);
                redirect.addFlashAttribute("notice", "Đã tạo gói Combo. Bạn có thể kích hoạt gói trong danh sách.");
                redirect.addAttribute("tab", "combos");
                return "redirect:/admin/services";
            } catch (CatalogValidationException ex) {
                errors.reject("combo.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("combo.save", "Không thể lưu gói Combo với dữ liệu đã nhập.");
            }
        }
        model.addAttribute("rows", services.list());
        model.addAttribute("branches", services.branches());
        model.addAttribute("categories", services.categories());
        model.addAttribute("showComboForm", true);
        return "admin/services";
    }

    @PostMapping("/services/combos/{id}/edit")
    public String updateCombo(@PathVariable Long id, @Valid @ModelAttribute("comboForm") ComboForm form,
                              BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                services.updateCombo(id, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật gói Combo.");
                redirect.addAttribute("tab", "combos");
                return "redirect:/admin/services";
            } catch (CatalogValidationException ex) {
                errors.reject("combo.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("combo.save", "Không thể cập nhật gói Combo với dữ liệu đã nhập.");
            }
        }
        model.addAttribute("rows", services.list());
        model.addAttribute("branches", services.branches());
        model.addAttribute("categories", services.categories());
        model.addAttribute("editingId", id);
        var comboStages = services.getComboStages(id);
        model.addAttribute("comboStages", comboStages);
        model.addAttribute("legacyCombo", comboStages.serviceIds().isEmpty());
        model.addAttribute("showComboForm", true);
        return "admin/services";
    }

    @PostMapping("/services/{id}/status")
    public String status(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        try {
            services.setActive(id, active);
            redirect.addFlashAttribute("notice", active ? "Đã kích hoạt dịch vụ." : "Đã ngừng dịch vụ.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        redirect.addAttribute("tab", Boolean.TRUE.equals(services.get(id).getIsCombo()) ? "combos" : "single");
        return "redirect:/admin/services";
    }

    @GetMapping("/services/{id}/stages")
    public String stages(@PathVariable Long id, Model model) {
        model.addAttribute("stageForm", new ServiceStageForm());
        model.addAttribute("rows", services.list());
        addStageOptions(id, model);
        return "admin/services";
    }

    @GetMapping("/services/{id}/stages/{stageId}/edit")
    public String editStage(@PathVariable Long id, @PathVariable Long stageId, Model model) {
        model.addAttribute("stageForm", services.getStageEditForm(id, stageId));
        model.addAttribute("rows", services.list());
        addStageOptions(id, model);
        model.addAttribute("stageEditingId", stageId);
        return "admin/services";
    }

    @PostMapping("/services/{id}/stages")
    public String addStage(@PathVariable Long id, @Valid @ModelAttribute("stageForm") ServiceStageForm form,
                           BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                services.saveStage(id, null, form);
                redirect.addFlashAttribute("notice", "Đã thêm công đoạn.");
                redirect.addAttribute("id", id);
                return "redirect:/admin/services/{id}/stages";
            } catch (CatalogValidationException ex) {
                errors.reject("stage.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("stage.save", "Không thể lưu công đoạn với dữ liệu đã nhập.");
            }
        }
        model.addAttribute("rows", services.list());
        addStageOptions(id, model);
        return "admin/services";
    }

    @PostMapping("/services/{id}/stages/{stageId}/edit")
    public String updateStage(@PathVariable Long id, @PathVariable Long stageId,
                              @Valid @ModelAttribute("stageForm") ServiceStageForm form,
                              BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                services.saveStage(id, stageId, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật công đoạn.");
                redirect.addAttribute("id", id);
                return "redirect:/admin/services/{id}/stages";
            } catch (CatalogValidationException ex) {
                errors.reject("stage.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("stage.save", "Không thể lưu công đoạn với dữ liệu đã nhập.");
            }
        }
        model.addAttribute("rows", services.list());
        addStageOptions(id, model);
        model.addAttribute("stageEditingId", stageId);
        return "admin/services";
    }

    @PostMapping("/services/{id}/stages/{stageId}/delete")
    public String deleteStage(@PathVariable Long id, @PathVariable Long stageId, RedirectAttributes redirect) {
        try {
            services.deleteStage(id, stageId);
            redirect.addFlashAttribute("notice", "Đã xóa công đoạn.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("failure", "Công đoạn đang được tham chiếu và được giữ lại.");
        }
        redirect.addAttribute("id", id);
        return "redirect:/admin/services/{id}/stages";
    }

    private void addStageOptions(Long serviceId, Model model) {
        model.addAttribute("stageService", services.get(serviceId));
        boolean generated = services.hasComboComponents(serviceId);
        model.addAttribute("generatedStages", generated);
        model.addAttribute("stageBarbers", generated ? List.of() : services.stageBarbers(serviceId));
    }
}
