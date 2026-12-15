package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "badge_rule", schema = "barbershop")
public class BadgeRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "badge_rule_id", nullable = false)
    private Long id;

    @Size(max = 100)
    @NotNull
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Size(max = 2048)
    @Column(name = "icon_url", length = 2048)
    private String iconUrl;

    @NotNull
    @Column(name = "minimum_review_count", nullable = false)
    private Integer minimumReviewCount;

    @NotNull
    @Column(name = "minimum_average_rating", nullable = false, precision = 3, scale = 2)
    private BigDecimal minimumAverageRating;

    @NotNull
    @Column(name = "rank_order", nullable = false)
    private Integer rankOrder;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "commission_bonus_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal commissionBonusPercent = BigDecimal.ZERO;

    @Size(max = 20)
    @NotNull
    @ColumnDefault("'INACTIVE'")
    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;


}