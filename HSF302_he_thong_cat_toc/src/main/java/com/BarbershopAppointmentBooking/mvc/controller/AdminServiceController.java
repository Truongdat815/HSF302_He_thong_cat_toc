package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.ComboForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceStageForm;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.service.ServiceManagementService;
import jakarta.servlet.http.HttpServletRequest;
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
@RequestMapping("/admin")
public class AdminServiceController {

    private final ServiceManagementService services;
    private final AdminCatalogBranch branch;

    @ModelAttribute
    void selectBranch(@PathVariable(required = false) Long id, @RequestParam(required = false) Long branchId,
                      HttpServletRequest request, Model model) {
        branch.select(branchId, id == null ? null : services.branchId(id), request, model);
        if ("true".equals(request.getHeader("X-Stage-Dialog"))) {
            model.addAttribute("stageDialogOnly", true);
        }
    }

    @GetMapping("/services")
    public String list(Model model) {
        model.addAttribute("rows", services.list(AdminCatalogBranch.id(model)));
        return "admin/services";
    }

    @GetMapping("/services/new")
    public String add(Model model) {
        model.addAttribute("serviceForm", new ServiceForm());
        model.addAttribute("categories", services.categories());
        model.addAttribute("showServiceForm", true);
        return list(model);
    }

    @GetMapping("/services/{id}/edit")
    public String edit(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        if (Boolean.TRUE.equals(services.get(id).getIsCombo())) {
            redirect.addAttribute("id", id);
            return "redirect:/admin/services/combos/{id}/edit";
        }
        model.addAttribute("serviceForm", services.getEditForm(id));
        model.addAttribute("categories", services.categories());
        model.addAttribute("editingId", id);
        model.addAttribute("showServiceForm", true);
        return list(model);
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
        model.addAttribute("categories", services.categories());
        model.addAttribute("showServiceForm", true);
        return list(model);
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
        model.addAttribute("categories", services.categories());
        model.addAttribute("editingId", id);
        model.addAttribute("showServiceForm", true);
        return list(model);
    }

    @GetMapping("/services/combos/new")
    public String addCombo(Model model) {
        model.addAttribute("comboForm", new ComboForm());
        model.addAttribute("categories", services.categories());
        model.addAttribute("showComboForm", true);
        return list(model);
    }

    @GetMapping("/services/combos/{id}/edit")
    public String editCombo(@PathVariable Long id, Model model) {
        var form = services.getComboEditForm(id);
        model.addAttribute("comboForm", form);
        model.addAttribute("categories", services.categories());
        model.addAttribute("editingId", id);
        var comboStages = services.getComboStages(id);
        model.addAttribute("comboStages", comboStages);
        model.addAttribute("legacyCombo", comboStages.serviceIds().isEmpty());
        model.addAttribute("showComboForm", true);
        return list(model);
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
        model.addAttribute("categories", services.categories());
        model.addAttribute("showComboForm", true);
        return list(model);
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
        model.addAttribute("categories", services.categories());
        model.addAttribute("editingId", id);
        var comboStages = services.getComboStages(id);
        model.addAttribute("comboStages", comboStages);
        model.addAttribute("legacyCombo", comboStages.serviceIds().isEmpty());
        model.addAttribute("showComboForm", true);
        return list(model);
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
    public String stages(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean edit, Model model) {
        if (edit) model.addAttribute("stageForm", new ServiceStageForm());
        return stageView(id, model);
    }

    @GetMapping("/services/{id}/stages/{stageId}/edit")
    public String editStage(@PathVariable Long id, @PathVariable Long stageId, Model model) {
        model.addAttribute("stageForm", services.getStageEditForm(id, stageId));
        model.addAttribute("stageEditingId", stageId);
        return stageView(id, model);
    }

    @PostMapping("/services/{id}/stages")
    public String addStage(@PathVariable Long id, @Valid @ModelAttribute("stageForm") ServiceStageForm form,
                           BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                services.saveStage(id, null, form);
                return stageResult(id, model, redirect, "notice", "Đã thêm công đoạn.");
            } catch (CatalogValidationException ex) {
                errors.reject("stage.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("stage.save", "Không thể lưu công đoạn với dữ liệu đã nhập.");
            }
        }
        return stageView(id, model);
    }

    @PostMapping("/services/{id}/stages/{stageId}/edit")
    public String updateStage(@PathVariable Long id, @PathVariable Long stageId,
                              @Valid @ModelAttribute("stageForm") ServiceStageForm form,
                              BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                services.saveStage(id, stageId, form);
                return stageResult(id, model, redirect, "notice", "Đã cập nhật công đoạn.");
            } catch (CatalogValidationException ex) {
                errors.reject("stage.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("stage.save", "Không thể lưu công đoạn với dữ liệu đã nhập.");
            }
        }
        model.addAttribute("stageEditingId", stageId);
        return stageView(id, model);
    }

    @PostMapping("/services/{id}/stages/{stageId}/delete")
    public String deleteStage(@PathVariable Long id, @PathVariable Long stageId, Model model, RedirectAttributes redirect) {
        try {
            services.deleteStage(id, stageId);
            return stageResult(id, model, redirect, "notice", "Đã xóa công đoạn.");
        } catch (CatalogValidationException ex) {
            return stageResult(id, model, redirect, "failure", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            return stageResult(id, model, redirect, "failure", "Công đoạn đang được tham chiếu và được giữ lại.");
        }
    }

    private String stageResult(Long id, Model model, RedirectAttributes redirect, String key, String message) {
        if (model.containsAttribute("stageDialogOnly")) {
            model.addAttribute(key, message);
            model.addAttribute("stageForm", new ServiceStageForm());
            return stageView(id, model);
        }
        redirect.addFlashAttribute(key, message);
        redirect.addAttribute("id", id);
        return "redirect:/admin/services/{id}/stages";
    }

    private String stageView(Long id, Model model) {
        model.addAttribute("stageServiceId", id);
        if (model.containsAttribute("stageDialogOnly")) {
            model.addAttribute("row", services.stageRow(id));
            return "admin/services :: stageDialog";
        }
        return list(model);
    }
}
