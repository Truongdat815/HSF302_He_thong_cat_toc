package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "service_stage", schema = "barbershop")
public class ServiceStage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "service_stage_id", nullable = false)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.RESTRICT)
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;

    @Size(max = 150)
    @NotNull
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = Integer.MAX_VALUE)
    private String description;

    @NotNull
    @Column(name = "sequence_order", nullable = false)
    private Integer sequenceOrder;

    @NotNull
    @Column(name = "estimated_duration_minutes", nullable = false)
    private Integer estimatedDurationMinutes;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "minimum_gap_minutes", nullable = false)
    private Integer minimumGapMinutes;

    @NotNull
    @ColumnDefault("true")
    @Column(name = "is_required", nullable = false)
    private Boolean isRequired;

    @Column(name = "commission_base_amount", precision = 14, scale = 2)
    private BigDecimal commissionBaseAmount;

    // Migration 012 has no ON DELETE CASCADE. Keep only the mapping for cleanup on stage deletion.
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @ManyToMany
    @JoinTable(name = "service_stage_barber", schema = "barbershop",
            joinColumns = @JoinColumn(name = "service_stage_id"), inverseJoinColumns = @JoinColumn(name = "barber_id"))
    private Set<Barber> legacyBarberLinks = new LinkedHashSet<>();

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;


}
