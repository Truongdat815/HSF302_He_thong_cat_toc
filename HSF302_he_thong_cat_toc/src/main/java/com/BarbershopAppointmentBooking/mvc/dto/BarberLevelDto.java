package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
public class BarberLevelDto {
    private Long id;
    private String name;
    private String description;
    private Integer rankOrder;
    private BigDecimal commissionBonusPercent = BigDecimal.ZERO;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static BarberLevelDto convertToDto(BarberLevel entity) {
        if (entity == null) {
            return null;
        }

        BarberLevelDto dto = new BarberLevelDto();
        dto.id = entity.getId();
        dto.name = entity.getName();
        dto.description = entity.getDescription();
        dto.rankOrder = entity.getRankOrder();
        dto.commissionBonusPercent = entity.getCommissionBonusPercent();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public BarberLevel convertToEntity() {
        BarberLevel entity = new BarberLevel();
        entity.setId(id);
        entity.setName(name);
        entity.setDescription(description);
        entity.setRankOrder(rankOrder);
        entity.setCommissionBonusPercent(commissionBonusPercent);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
