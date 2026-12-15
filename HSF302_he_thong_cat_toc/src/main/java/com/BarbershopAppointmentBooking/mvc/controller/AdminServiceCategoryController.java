package com.BarbershopAppointmentBooking.mvc.controller;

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

    private final ServiceCategoryService categories;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("categoryForm", new ServiceCategoryForm());
        model.addAttribute("categories", categories.list());
        return "admin/service-categories";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("categoryForm", categories.getEditForm(id));
        model.addAttribute("categories", categories.list());
        model.addAttribute("editingId", id);
        return "admin/service-categories";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("categoryForm") ServiceCategoryForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                categories.create(form);
                redirect.addFlashAttribute("notice", "Đã thêm danh mục.");
                return "redirect:/admin/service-categories";
            } catch (DataIntegrityViolationException ex) {
                errors.reject("category.save", "Không thể lưu danh mục. Hãy kiểm tra tên đã được sử dụng chưa.");
            }
        }
        model.addAttribute("categories", categories.list());
        return "admin/service-categories";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("categoryForm") ServiceCategoryForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                categories.update(id, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật danh mục.");
                return "redirect:/admin/service-categories";
            } catch (DataIntegrityViolationException ex) {
                errors.reject("category.save", "Không thể lưu danh mục. Hãy kiểm tra tên đã được sử dụng chưa.");
            }
        }
        model.addAttribute("categories", categories.list());
        model.addAttribute("editingId", id);
        return "admin/service-categories";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes redirect) {
        if (categories.deactivate(id)) {
            redirect.addFlashAttribute("notice", "Danh mục đã ngừng sử dụng.");
        } else {
            redirect.addFlashAttribute("failure", "Danh mục còn dịch vụ đang hoạt động.");
        }
        return "redirect:/admin/service-categories";
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes redirect) {
        categories.activate(id);
        redirect.addFlashAttribute("notice", "Đã kích hoạt lại danh mục.");
        return "redirect:/admin/service-categories";
    }
}
