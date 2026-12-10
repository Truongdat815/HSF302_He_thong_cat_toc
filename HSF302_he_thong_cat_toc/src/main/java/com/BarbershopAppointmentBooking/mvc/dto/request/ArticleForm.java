package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

@Getter
@Setter
public class ArticleForm {
    @NotBlank(message = "Vui lòng nhập tiêu đề bài viết.")
    @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự.")
    private String title;

    @Size(max = 220, message = "Đường dẫn (slug) tối đa 220 ký tự.")
    private String slug;

    private String summary;

    @NotBlank(message = "Vui lòng nhập nội dung bài viết.")
    private String content;

    @Size(max = 2048, message = "Đường dẫn ảnh bìa tối đa 2048 ký tự.")
    @Pattern(
            regexp = "^(?i)(https?://[^\\s<>\"]+|/img/[^\\s<>\"]+)$",
            message = "Ảnh bìa chỉ chấp nhận URL https://, http:// hoặc /img/..."
    )
    private String coverImageUrl;

    private String status = "DRAFT";

    private Set<Long> serviceIds = new LinkedHashSet<>();

    public void setTitle(String title) {
        this.title = title == null ? null : title.strip();
    }

    public void setSlug(String slug) {
        if (slug == null) {
            this.slug = null;
            return;
        }
        String trimmed = slug.strip();
        this.slug = trimmed.isEmpty() ? null : trimmed;
    }

    public void setSummary(String summary) {
        if (summary == null) {
            this.summary = null;
            return;
        }
        String trimmed = summary.strip();
        this.summary = trimmed.isEmpty() ? null : trimmed;
    }

    public void setContent(String content) {
        this.content = content == null ? null : content.strip();
    }

    public void setCoverImageUrl(String coverImageUrl) {
        if (coverImageUrl == null) {
            this.coverImageUrl = null;
            return;
        }
        String trimmed = coverImageUrl.strip();
        this.coverImageUrl = trimmed.isEmpty() ? null : trimmed;
    }

    public void setStatus(String status) {
        if (status == null || status.isBlank()) {
            this.status = "DRAFT";
            return;
        }
        this.status = status.strip().toUpperCase(Locale.ROOT);
    }

    public void setServiceIds(Set<Long> serviceIds) {
        this.serviceIds = new LinkedHashSet<>();
        if (serviceIds != null) {
            for (Long id : serviceIds) {
                if (id != null) {
                    this.serviceIds.add(id);
                }
            }
        }
    }
}
