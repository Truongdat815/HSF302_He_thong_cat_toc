package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.BadgeRule;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
public class BadgeRuleDto {
    private Long id;
    private String name;
    private String iconUrl;
    private Integer minimumReviewCount;
    private BigDecimal minimumAverageRating;
    private Integer rankOrder;
    private BigDecimal commissionBonusPercent;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static BadgeRuleDto convertToDto(BadgeRule entity) {
        if (entity == null) {
            return null;
        }

        BadgeRuleDto dto = new BadgeRuleDto();
        dto.id = entity.getId();
        dto.name = entity.getName();
        dto.iconUrl = entity.getIconUrl();
        dto.minimumReviewCount = entity.getMinimumReviewCount();
        dto.minimumAverageRating = entity.getMinimumAverageRating();
        dto.rankOrder = entity.getRankOrder();
        dto.commissionBonusPercent = entity.getCommissionBonusPercent() != null
                ? entity.getCommissionBonusPercent()
                : BigDecimal.ZERO;
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public BadgeRule convertToEntity() {
        BadgeRule entity = new BadgeRule();
        entity.setId(id);
        entity.setName(name);
        entity.setIconUrl(iconUrl);
        entity.setMinimumReviewCount(minimumReviewCount);
        entity.setMinimumAverageRating(minimumAverageRating);
        entity.setRankOrder(rankOrder);
        entity.setCommissionBonusPercent(commissionBonusPercent != null ? commissionBonusPercent : BigDecimal.ZERO);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
