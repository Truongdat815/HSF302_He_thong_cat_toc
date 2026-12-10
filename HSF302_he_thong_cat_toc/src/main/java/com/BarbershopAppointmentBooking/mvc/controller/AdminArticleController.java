package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.ArticleForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.ArticleManagementService;
import com.BarbershopAppointmentBooking.mvc.utils.CurrentActorResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminArticleController {
    private static final String REDIRECT = "redirect:/admin/articles";

    private final ArticleManagementService articles;
    private final CurrentActorResolver currentActorResolver;

    @ModelAttribute("adminDisplayName")
    public String adminDisplayName(HttpServletRequest request, HttpSession session) {
        return currentActorResolver.resolveAdminDisplayName(request, session);
    }

    @GetMapping({"/articles", "/articles.html"})
    public String list(@RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "") String q,
                       @RequestParam(required = false) Long editId,
                       @RequestParam(defaultValue = "false") boolean showForm,
                       Model model) {
        return render(model, status, q, editId, showForm);
    }

    @GetMapping("/articles/new")
    public String add(@RequestParam(required = false) String status,
                      @RequestParam(defaultValue = "") String q,
                      Model model) {
        return render(model, status, q, null, true);
    }

    @GetMapping("/articles/{id}/edit")
    public String edit(@PathVariable Long id,
                       @RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "") String q,
                       Model model) {
        return render(model, status, q, id, true);
    }

    @PostMapping("/articles")
    public String create(@Valid @ModelAttribute("articleForm") ArticleForm form,
                         BindingResult errors,
                         HttpServletRequest request,
                         HttpSession session,
                         Model model,
                         RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                Long adminId = currentActorResolver.resolveAdminId(request, session);
                articles.createArticle(adminId, form);
                redirect.addFlashAttribute("notice", "Đã tạo bài viết mới.");
                return REDIRECT;
            } catch (Tv5ValidationException ex) {
                errors.reject("article.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("article.save", "Không thể lưu bài viết với dữ liệu đã nhập.");
            }
        }
        return renderWithSubmittedForm(model, null);
    }

    @PostMapping("/articles/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("articleForm") ArticleForm form,
                         BindingResult errors,
                         Model model,
                         RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                articles.updateArticle(id, form);
                redirect.addFlashAttribute("notice", "Đã cập nhật bài viết.");
                return REDIRECT;
            } catch (Tv5ValidationException ex) {
                errors.reject("article.save", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                errors.reject("article.save", "Không thể lưu bài viết với dữ liệu đã nhập.");
            }
        }
        return renderWithSubmittedForm(model, id);
    }

    @PostMapping("/articles/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String status,
                               RedirectAttributes redirect) {
        try {
            var updated = articles.updateStatus(id, status);
            String label = switch (updated.getStatus()) {
                case "PUBLISHED" -> "Đã xuất bản bài viết.";
                case "ARCHIVED" -> "Đã lưu trữ bài viết.";
                default -> "Đã chuyển bài viết về bản nháp.";
            };
            redirect.addFlashAttribute("notice", label);
        } catch (Tv5ValidationException ex) {
            redirect.addFlashAttribute("failure", ex.getMessage());
        }
        return REDIRECT;
    }

    private String render(Model model, String status, String keyword, Long editId, boolean showForm) {
        ArticleViews.AdminPageData page;
        try {
            page = articles.getAdminPage(status, keyword, editId, showForm);
        } catch (Tv5ValidationException ex) {
            model.addAttribute("failure", ex.getMessage());
            page = articles.getAdminPage(status, keyword, null, false);
        }
        model.addAttribute("page", page);
        if (!model.containsAttribute("articleForm")) {
            model.addAttribute("articleForm", page.form());
        }
        model.addAttribute("editingId", page.editingId());
        model.addAttribute("showArticleForm", page.showForm());
        return "admin/articles";
    }

    private String renderWithSubmittedForm(Model model, Long editingId) {
        ArticleViews.AdminPageData page = articles.getAdminPage(null, "", null, true);
        model.addAttribute("page", page);
        model.addAttribute("editingId", editingId);
        model.addAttribute("showArticleForm", true);
        return "admin/articles";
    }
}
