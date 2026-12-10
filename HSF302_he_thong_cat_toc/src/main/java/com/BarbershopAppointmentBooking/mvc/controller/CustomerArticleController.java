package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.ArticleManagementService;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class CustomerArticleController {
    private final ArticleManagementService articles;
    private final CatalogService catalog;

    @ModelAttribute("branches")
    public List<Option> branches() {
        return catalog.branches();
    }

    @GetMapping({"/customer/articles", "/customer/articles.html"})
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(required = false) Long serviceId,
                       @RequestParam(defaultValue = "1") int page,
                       Model model) {
        ArticleViews.PublicListPage data = articles.getPublishedArticles(q, serviceId, page);
        model.addAttribute("page", data);
        model.addAttribute("q", data.keyword());
        model.addAttribute("serviceId", data.serviceId());
        return "customer/articles";
    }

    @GetMapping("/customer/articles/{slug}")
    public String detail(@PathVariable String slug, Model model) {
        try {
            ArticleViews.PublicDetailPage detail = articles.getPublishedArticleBySlug(slug);
            model.addAttribute("detail", detail);
            model.addAttribute("article", detail.article());
            model.addAttribute("linkedServices", detail.linkedServices());
            model.addAttribute("relatedArticles", detail.relatedArticles());
            return "customer/article-detail";
        } catch (Tv5ValidationException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }
}
