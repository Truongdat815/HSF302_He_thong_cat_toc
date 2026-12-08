package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Article;
import com.BarbershopAppointmentBooking.mvc.entity.ArticleService;
import com.BarbershopAppointmentBooking.mvc.entity.ArticleServiceId;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ArticleServiceDto {
    private Long articleId;
    private Long serviceId;

    public static ArticleServiceDto convertToDto(ArticleService entity) {
        if (entity == null) {
            return null;
        }

        ArticleServiceDto dto = new ArticleServiceDto();
        ArticleServiceId key = entity.getId();
        dto.articleId = key == null ? null : key.getArticleId();
        if (dto.articleId == null && entity.getArticle() != null) {
            dto.articleId = entity.getArticle().getId();
        }
        dto.serviceId = key == null ? null : key.getServiceId();
        if (dto.serviceId == null && entity.getService() != null) {
            dto.serviceId = entity.getService().getId();
        }
        return dto;
    }

    public ArticleService convertToEntity(EntityManager entityManager) {
        ArticleService entity = new ArticleService();
        ArticleServiceId key = new ArticleServiceId();
        key.setArticleId(articleId);
        entity.setArticle(DtoReferences.reference(entityManager, Article.class, articleId));
        key.setServiceId(serviceId);
        entity.setService(DtoReferences.reference(entityManager, Service.class, serviceId));
        entity.setId(key);
        return entity;
    }
}
