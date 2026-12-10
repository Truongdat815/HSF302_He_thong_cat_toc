package com.BarbershopAppointmentBooking.mvc.controller;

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

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminServiceController {
    private static final String REDIRECT = "redirect:/admin/services";

    private final ServiceManagementService services;

    @GetMapping({"/services", "/services.html"})
    public String list(Model model) {
        return render(model, false, null);
    }

    @GetMapping("/services/new")
    public String add(Model model) {
        return render(model, true, null);
    }

    @GetMapping("/services/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        var service = services.get(id);
        var form = new ServiceForm();
        form.setName(service.getName());
        form.setDescription(service.getDescription());
        form.setBranchId(service.getBranchId());
        form.setServiceCategoryId(service.getServiceCategoryId());
        form.setBasePrice(service.getBasePrice());
        form.setCombo(Boolean.TRUE.equals(service.getIsCombo()));
        model.addAttribute("serviceForm", form);
        return render(model, true, id);
    }

    @PostMapping("/services")
    public String create(@Valid @ModelAttribute("serviceForm") ServiceForm form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                Long id = services.create(form);
                redirect.addFlashAttribute("notice", "Đã thêm dịch vụ. Hãy thêm công đoạn trước khi kích hoạt.");
                return stageRedirect(redirect, id);
            } catch (CatalogValidationException ex) {
                errors.reject("service.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("service.save", "Không thể lưu dịch vụ với dữ liệu đã nhập.");
            }
        }
        return render(model, true, null);
    }

    @PostMapping("/services/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("serviceForm") ServiceForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                services.update(id, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật dịch vụ.");
                return REDIRECT;
            } catch (CatalogValidationException ex) {
                errors.reject("service.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("service.save", "Không thể lưu dịch vụ với dữ liệu đã nhập.");
            }
        }
        return render(model, true, id);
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
        return REDIRECT;
    }

    @GetMapping("/services/{id}/stages")
    public String stages(@PathVariable Long id, Model model) {
        return renderStages(id, null, model);
    }

    @GetMapping("/services/{id}/stages/{stageId}/edit")
    public String editStage(@PathVariable Long id, @PathVariable Long stageId, Model model) {
        var stage = services.getStage(id, stageId);
        var form = new ServiceStageForm();
        form.setName(stage.getName());
        form.setDescription(stage.getDescription());
        form.setSequenceOrder(stage.getSequenceOrder());
        form.setEstimatedDurationMinutes(stage.getEstimatedDurationMinutes());
        form.setMinimumGapMinutes(stage.getMinimumGapMinutes());
        form.setRequired(Boolean.TRUE.equals(stage.getIsRequired()));
        model.addAttribute("stageForm", form);
        return renderStages(id, stageId, model);
    }

    @PostMapping("/services/{id}/stages")
    public String addStage(@PathVariable Long id, @Valid @ModelAttribute("stageForm") ServiceStageForm form,
                           BindingResult errors, Model model, RedirectAttributes redirect) {
        return saveStage(id, null, form, errors, model, redirect);
    }

    @PostMapping("/services/{id}/stages/{stageId}/edit")
    public String updateStage(@PathVariable Long id, @PathVariable Long stageId,
                              @Valid @ModelAttribute("stageForm") ServiceStageForm form,
                              BindingResult errors, Model model, RedirectAttributes redirect) {
        return saveStage(id, stageId, form, errors, model, redirect);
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
        return stageRedirect(redirect, id);
    }

    private String saveStage(Long id, Long stageId, ServiceStageForm form, BindingResult errors,
                             Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                services.saveStage(id, stageId, form);
                redirect.addFlashAttribute("notice", stageId == null ? "Đã thêm công đoạn." : "Đã cập nhật công đoạn.");
                return stageRedirect(redirect, id);
            } catch (CatalogValidationException ex) {
                errors.reject("stage.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("stage.save", "Không thể lưu công đoạn với dữ liệu đã nhập.");
            }
        }
        return renderStages(id, stageId, model);
    }

    private String renderStages(Long id, Long stageId, Model model) {
        model.addAttribute("stageService", services.get(id));
        model.addAttribute("stageEditingId", stageId);
        if (!model.containsAttribute("stageForm")) {
            model.addAttribute("stageForm", new ServiceStageForm());
        }
        return render(model, false, null);
    }

    private String render(Model model, boolean showForm, Long editingId) {
        model.addAttribute("rows", services.list());
        if (showForm) {
            if (!model.containsAttribute("serviceForm")) {
                model.addAttribute("serviceForm", new ServiceForm());
            }
            model.addAttribute("branches", services.branches());
            model.addAttribute("categories", services.categories());
            model.addAttribute("editingId", editingId);
        }
        model.addAttribute("showServiceForm", showForm);
        return "admin/services";
    }

    private String stageRedirect(RedirectAttributes redirect, Long id) {
        redirect.addAttribute("id", id);
        return "redirect:/admin/services/{id}/stages";
    }
}
