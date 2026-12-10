package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPortfolio;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class BarberPortfolioDto {
    private Long id;
    private Long barberId;
    private String title;
    private String imageUrl;
    private String caption;
    private Integer sortOrder;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static BarberPortfolioDto convertToDto(BarberPortfolio entity) {
        if (entity == null) {
            return null;
        }

        BarberPortfolioDto dto = new BarberPortfolioDto();
        dto.id = entity.getId();
        dto.barberId = entity.getBarber() == null ? null : entity.getBarber().getId();
        dto.title = entity.getTitle();
        dto.imageUrl = entity.getImageUrl();
        dto.caption = entity.getCaption();
        dto.sortOrder = entity.getSortOrder();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public BarberPortfolio convertToEntity(EntityManager entityManager) {
        BarberPortfolio entity = new BarberPortfolio();
        entity.setId(id);
        entity.setBarber(DtoReferences.reference(entityManager, Barber.class, barberId));
        entity.setTitle(title);
        entity.setImageUrl(imageUrl);
        entity.setCaption(caption);
        entity.setSortOrder(sortOrder);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
