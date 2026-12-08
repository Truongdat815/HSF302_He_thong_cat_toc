package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.Article;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class ArticleDto {
    private Long id;
    private Long adminId;
    private String title;
    private String slug;
    private String summary;
    private String content;
    private String coverImageUrl;
    private String status;
    private OffsetDateTime publishedAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ArticleDto convertToDto(Article entity) {
        if (entity == null) {
            return null;
        }

        ArticleDto dto = new ArticleDto();
        dto.id = entity.getId();
        dto.adminId = entity.getAdmin() == null ? null : entity.getAdmin().getId();
        dto.title = entity.getTitle();
        dto.slug = entity.getSlug();
        dto.summary = entity.getSummary();
        dto.content = entity.getContent();
        dto.coverImageUrl = entity.getCoverImageUrl();
        dto.status = entity.getStatus();
        dto.publishedAt = entity.getPublishedAt();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Article convertToEntity(EntityManager entityManager) {
        Article entity = new Article();
        entity.setId(id);
        entity.setAdmin(DtoReferences.reference(entityManager, Admin.class, adminId));
        entity.setTitle(title);
        entity.setSlug(slug);
        entity.setSummary(summary);
        entity.setContent(content);
        entity.setCoverImageUrl(coverImageUrl);
        entity.setStatus(status);
        entity.setPublishedAt(publishedAt);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
