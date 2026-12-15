package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.Review;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
public class ReviewDto {
    private Long id;
    private Long appointmentDetailId;
    private BigDecimal rating;
    private String comment;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ReviewDto convertToDto(Review entity) {
        if (entity == null) {
            return null;
        }

        ReviewDto dto = new ReviewDto();
        dto.id = entity.getId();
        dto.appointmentDetailId = entity.getAppointmentDetail() == null ? null : entity.getAppointmentDetail().getId();
        dto.rating = entity.getRating();
        dto.comment = entity.getComment();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Review convertToEntity(EntityManager entityManager) {
        Review entity = new Review();
        entity.setId(id);
        entity.setAppointmentDetail(DtoReferences.reference(entityManager, AppointmentDetail.class, appointmentDetailId));
        entity.setRating(rating);
        entity.setComment(comment);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
