package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.ArticleDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ArticleForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews;

public interface ArticleManagementService {
    ArticleViews.AdminPageData getAdminPage(String statusFilter, String keyword, Long editId, boolean showForm);

    ArticleDto createArticle(Long adminId, ArticleForm form);

    ArticleDto updateArticle(Long id, ArticleForm form);

    ArticleDto updateStatus(Long id, String status);

    ArticleViews.PublicListPage getPublishedArticles(String keyword, Long serviceId, int page);

    ArticleViews.PublicDetailPage getPublishedArticleBySlug(String slug);
}
