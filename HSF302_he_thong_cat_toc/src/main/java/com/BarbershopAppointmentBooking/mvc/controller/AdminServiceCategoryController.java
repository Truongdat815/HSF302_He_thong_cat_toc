package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceCategoryDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceCategoryForm;
import com.BarbershopAppointmentBooking.mvc.service.ServiceCategoryService;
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
@RequestMapping("/admin/service-categories")
public class AdminServiceCategoryController {

    private static final String REDIRECT = "redirect:/admin/service-categories";

    private final ServiceCategoryService categories;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("categoryForm", new ServiceCategoryForm());
        return render(model, null);
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        ServiceCategoryDto category = categories.get(id);
        ServiceCategoryForm form = new ServiceCategoryForm();
        form.setName(category.getName());
        form.setDescription(category.getDescription());
        model.addAttribute("categoryForm", form);
        return render(model, id);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("categoryForm") ServiceCategoryForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return render(model, null);
        }
        try {
            categories.create(form);
        } catch (DataIntegrityViolationException ex) {
            errors.reject("category.save", "Không thể lưu danh mục. Hãy kiểm tra tên đã được sử dụng chưa.");
            return render(model, null);
        }
        redirect.addFlashAttribute("notice", "Đã thêm danh mục.");
        return REDIRECT;
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("categoryForm") ServiceCategoryForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return render(model, id);
        }
        try {
            categories.update(id, form);
        } catch (DataIntegrityViolationException ex) {
            errors.reject("category.save", "Không thể lưu danh mục. Hãy kiểm tra tên đã được sử dụng chưa.");
            return render(model, id);
        }
        redirect.addFlashAttribute("notice", "Đã cập nhật danh mục.");
        return REDIRECT;
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes redirect) {
        if (categories.deactivate(id)) {
            redirect.addFlashAttribute("notice", "Danh mục đã ngừng sử dụng.");
        } else {
            redirect.addFlashAttribute("failure", "Danh mục còn dịch vụ đang hoạt động.");
        }
        return REDIRECT;
    }

    private String render(Model model, Long editingId) {
        model.addAttribute("categories", categories.list());
        model.addAttribute("editingId", editingId);
        return "admin/service-categories";
    }
}
