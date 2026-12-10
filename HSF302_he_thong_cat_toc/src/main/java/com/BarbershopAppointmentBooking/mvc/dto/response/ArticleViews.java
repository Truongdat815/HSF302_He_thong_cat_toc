package com.BarbershopAppointmentBooking.mvc.dto.response;

import com.BarbershopAppointmentBooking.mvc.dto.ArticleDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ArticleForm;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class ArticleViews {
    private ArticleViews() {
    }

    public record ServiceOption(
            Long id,
            String name,
            String branchName,
            String categoryName,
            BigDecimal basePrice,
            boolean active
    ) {
    }

    public record AdminArticleRow(
            ArticleDto article,
            String authorName,
            List<ServiceOption> services
    ) {
    }

    public record AdminPageData(
            List<AdminArticleRow> articles,
            List<ServiceOption> availableServices,
            ArticleForm form,
            Long editingId,
            boolean showForm,
            String statusFilter,
            String keyword,
            long totalCount,
            long draftCount,
            long publishedCount,
            long archivedCount
    ) {
    }

    public record LinkedService(
            Long id,
            String name,
            Long branchId,
            String branchName,
            String categoryName,
            BigDecimal basePrice,
            long durationMinutes,
            String imageUrl
    ) {
    }

    public record ArticleCard(
            Long id,
            String title,
            String slug,
            String summary,
            String content,
            String coverImageUrl,
            String status,
            String authorName,
            OffsetDateTime publishedAt,
            OffsetDateTime updatedAt,
            List<LinkedService> services
    ) {
        public long readingMinutes() {
            if (content == null || content.isBlank()) {
                return 1L;
            }
            int words = content.trim().split("\\s+").length;
            return Math.max(1L, (words + 179L) / 180L);
        }
    }

    public record PublicListPage(
            List<ArticleCard> articles,
            List<ServiceOption> availableServices,
            String keyword,
            Long serviceId,
            int number,
            int totalPages,
            int totalItems,
            int start,
            int end
    ) {
    }

    public record PublicDetailPage(
            ArticleCard article,
            List<LinkedService> linkedServices,
            List<ArticleCard> relatedArticles
    ) {
    }
}
