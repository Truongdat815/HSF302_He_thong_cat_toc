package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.CertificationForm;
import com.BarbershopAppointmentBooking.mvc.exception.BarberAppointmentConflictException;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.service.AdminBarberService;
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
public class AdminBarberController {

    private final AdminBarberService barbers;
    private final AdminCatalogBranch branch;

    @ModelAttribute
    void selectBranch(@PathVariable(required = false) Long id, @RequestParam(required = false) Long branchId,
                      HttpServletRequest request, Model model) {
        branch.select(branchId, id == null ? null : barbers.branchId(id), request, model);
    }

    @GetMapping("/barbers")
    public String list(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("query", q);
        model.addAttribute("rows", barbers.list(q, AdminCatalogBranch.id(model)));
        return "admin/barbers";
    }

    @GetMapping("/barbers/new")
    public String add(Model model) {
        model.addAttribute("barberForm", new BarberForm());
        model.addAttribute("formOptions", barbers.getFormOptions(null, AdminCatalogBranch.id(model)));
        return list("", model);
    }

    @GetMapping("/barbers/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        var savedForm = barbers.getEditForm(id);
        model.addAttribute("barberForm", savedForm);
        model.addAttribute("assignedProfile", savedForm);
        model.addAttribute("openAppointments", barbers.openAppointments(id));
        model.addAttribute("editingId", id);
        model.addAttribute("formOptions", barbers.getFormOptions(id, AdminCatalogBranch.id(model)));
        return list("", model);
    }

    @PostMapping("/barbers")
    public String create(@Valid @ModelAttribute("barberForm") BarberForm form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                barbers.create(form);
                redirect.addFlashAttribute("notice", "Đã thêm hồ sơ thợ.");
                return "redirect:/admin/barbers";
            } catch (CatalogValidationException ex) {
                errors.reject("barber.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("barber.save", "Không thể lưu hồ sơ thợ với dữ liệu đã nhập.");
            }
        }
        form.setPassword(null);
        model.addAttribute("formOptions", barbers.getFormOptions(null, AdminCatalogBranch.id(model)));
        return list("", model);
    }

    @PostMapping("/barbers/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("barberForm") BarberForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                barbers.update(id, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật hồ sơ thợ.");
                return "redirect:/admin/barbers";
            } catch (BarberAppointmentConflictException ex) {
                model.addAttribute("appointmentConflict", ex);
            } catch (CatalogValidationException ex) {
                errors.reject("barber.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("barber.save", "Không thể lưu hồ sơ thợ với dữ liệu đã nhập.");
            }
        }
        model.addAttribute("editingId", id);
        model.addAttribute("formOptions", barbers.getFormOptions(id, AdminCatalogBranch.id(model)));
        model.addAttribute("assignedProfile", barbers.getEditForm(id));
        model.addAttribute("openAppointments", barbers.openAppointments(id));
        return list("", model);
    }

    @PostMapping("/barbers/{id}/status")
    public String status(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        try {
            barbers.setActive(id, active);
            redirect.addFlashAttribute("notice", active ? "Đã kích hoạt thợ." : "Đã ngừng hoạt động hồ sơ thợ.");
        } catch (CatalogValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return "redirect:/admin/barbers";
    }

    @GetMapping("/barbers/{id}/certifications")
    public String certifications(@PathVariable Long id, Model model) {
        model.addAttribute("certificationForm", new CertificationForm());
        model.addAttribute("row", barbers.get(id));
        model.addAttribute("certifications", barbers.certifications(id));
        model.addAttribute("openAppointments", barbers.openAppointments(id));
        return "admin/barber-certifications";
    }

    @PostMapping("/barbers/{id}/certifications")
    public String addCertification(@PathVariable Long id,
                                   @Valid @ModelAttribute("certificationForm") CertificationForm form,
                                   BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                barbers.addCertification(id, form);
                redirect.addFlashAttribute("notice", "Đã thêm chứng nhận chờ duyệt.");
                return "redirect:/admin/barbers/{id}/certifications";
            } catch (CatalogValidationException ex) {
                errors.reject("certificate.save", ex.getMessage());
            }
        }
        model.addAttribute("row", barbers.get(id));
        model.addAttribute("certifications", barbers.certifications(id));
        model.addAttribute("openAppointments", barbers.openAppointments(id));
        return "admin/barber-certifications";
    }

    @GetMapping("/barbers/{id}/certifications/{certificateId}/edit")
    public String editCertification(@PathVariable Long id, @PathVariable Long certificateId, Model model) {
        model.addAttribute("certificationForm", barbers.getCertificationEditForm(id, certificateId));
        model.addAttribute("editingCertificateId", certificateId);
        model.addAttribute("row", barbers.get(id));
        model.addAttribute("certifications", barbers.certifications(id));
        model.addAttribute("openAppointments", barbers.openAppointments(id));
        return "admin/barber-certifications";
    }

    @PostMapping("/barbers/{id}/certifications/{certificateId}/edit")
    public String updateCertification(@PathVariable Long id, @PathVariable Long certificateId,
                                      @Valid @ModelAttribute("certificationForm") CertificationForm form,
                                      BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                barbers.updateCertification(id, certificateId, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật chứng nhận.");
                return "redirect:/admin/barbers/{id}/certifications";
            } catch (BarberAppointmentConflictException ex) {
                model.addAttribute("appointmentConflict", ex);
            } catch (CatalogValidationException ex) {
                errors.reject("certificate.save", ex.getMessage());
            }
        }
        model.addAttribute("editingCertificateId", certificateId);
        model.addAttribute("row", barbers.get(id));
        model.addAttribute("certifications", barbers.certifications(id));
        model.addAttribute("openAppointments", barbers.openAppointments(id));
        return "admin/barber-certifications";
    }

    @PostMapping("/barbers/{id}/certifications/{certificateId}/delete")
    public String deleteCertification(@PathVariable Long id, @PathVariable Long certificateId,
                                      RedirectAttributes redirect) {
        try {
            barbers.deleteCertification(id, certificateId);
            redirect.addFlashAttribute("notice", "Đã xóa chứng nhận.");
        } catch (BarberAppointmentConflictException ex) {
            redirect.addFlashAttribute("appointmentConflict", ex);
        }
        return "redirect:/admin/barbers/{id}/certifications";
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
        return "redirect:/admin/barbers/{id}/certifications";
    }
}
