package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.CertificationForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.Skill;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.service.AdminBarberService;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.stream.Collectors;
import java.util.ArrayList;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminBarberController {
    private static final String REDIRECT = "redirect:/admin/barbers";
    private static final String CERTIFICATES = "redirect:/admin/barbers/{id}/certifications";

    private final AdminBarberService barbers;
    private final CatalogService catalog;

    @GetMapping("/barbers")
    public String list(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("query", q);
        model.addAttribute("rows", barbers.list(q));
        return "admin/barbers";
    }

    @GetMapping("/barbers/new")
    public String add(Model model) {
        model.addAttribute("barberForm", new BarberForm());
        return renderForm(model, null);
    }

    @GetMapping("/barbers/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        var row = barbers.get(id);
        var form = new BarberForm();
        form.setBranchId(row.barber().getBranchId());
        form.setBarberLevelId(row.barber().getBarberLevelId());
        form.setCareerStartedOn(row.barber().getCareerStartedOn());
        form.setBio(row.barber().getBio());
        form.setSpecialtyIds(row.specialties().stream().map(Option::id).collect(Collectors.toSet()));
        form.setServiceIds(row.services().stream().map(Skill::id).collect(Collectors.toSet()));
        model.addAttribute("barberForm", form);
        return renderForm(model, id);
    }

    @PostMapping("/barbers")
    public String create(@Valid @ModelAttribute("barberForm") BarberForm form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                barbers.create(form);
                redirect.addFlashAttribute("notice", "Đã thêm hồ sơ thợ.");
                return REDIRECT;
            } catch (CatalogValidationException ex) {
                errors.reject("barber.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("barber.save", "Không thể lưu hồ sơ thợ với dữ liệu đã nhập.");
            }
        }
        form.setPassword(null);
        return renderForm(model, null);
    }

    @PostMapping("/barbers/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("barberForm") BarberForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                barbers.update(id, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật hồ sơ thợ.");
                return REDIRECT;
            } catch (CatalogValidationException ex) {
                errors.reject("barber.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("barber.save", "Không thể lưu hồ sơ thợ với dữ liệu đã nhập.");
            }
        }
        return renderForm(model, id);
    }

    @PostMapping("/barbers/{id}/status")
    public String status(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        try {
            barbers.setActive(id, active);
            redirect.addFlashAttribute("notice", active ? "Đã kích hoạt thợ." : "Đã ngừng hoạt động hồ sơ thợ.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return REDIRECT;
    }

    @GetMapping("/barbers/{id}/certifications")
    public String certifications(@PathVariable Long id, Model model) {
        model.addAttribute("certificationForm", new CertificationForm());
        return renderCertifications(model, id);
    }

    @PostMapping("/barbers/{id}/certifications")
    public String addCertification(@PathVariable Long id,
                                   @Valid @ModelAttribute("certificationForm") CertificationForm form,
                                   BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                barbers.addCertification(id, form);
                redirect.addFlashAttribute("notice", "Đã thêm chứng nhận chờ duyệt.");
                return CERTIFICATES;
            } catch (CatalogValidationException ex) {
                errors.reject("certificate.save", ex.getMessage());
            }
        }
        return renderCertifications(model, id);
    }

    @PostMapping("/barbers/{id}/certifications/{certificateId}/decision")
    public String decide(@PathVariable Long id, @PathVariable Long certificateId,
                         @RequestParam boolean approve, RedirectAttributes redirect) {
        try {
            barbers.decideCertification(id, certificateId, approve);
            redirect.addFlashAttribute("notice", approve ? "Đã duyệt chứng nhận." : "Đã từ chối chứng nhận.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return CERTIFICATES;
    }

    private String renderForm(Model model, Long editingId) {
        model.addAttribute("showForm", true);
        model.addAttribute("editingId", editingId);
        model.addAttribute("branches", catalog.branches());
        var levels = new ArrayList<>(catalog.levels());
        var specialties = new ArrayList<>(barbers.specialties());
        var skills = new ArrayList<>(barbers.skills());
        if (editingId == null) {
            model.addAttribute("accounts", barbers.accounts());
        } else {
            var row = barbers.get(editingId);
            var previousLevelId = row.barber().getBarberLevelId();
            if (previousLevelId != null && levels.stream().noneMatch(it -> it.id().equals(previousLevelId))) {
                levels.add(new Option(previousLevelId, row.level() + " (ngừng sử dụng)"));
            }
            row.specialties().stream().filter(old -> specialties.stream().noneMatch(item -> item.id().equals(old.id())))
                    .toList().forEach(specialties::add);
            row.services().stream().filter(old -> skills.stream().noneMatch(item -> item.id().equals(old.id())))
                    .toList().forEach(skills::add);
        }
        model.addAttribute("levels", levels);
        model.addAttribute("specialties", specialties);
        model.addAttribute("skills", skills);
        return list("", model);
    }

    private String renderCertifications(Model model, Long id) {
        model.addAttribute("row", barbers.get(id));
        model.addAttribute("certifications", barbers.certifications(id));
        return "admin/barber-certifications";
    }
}
