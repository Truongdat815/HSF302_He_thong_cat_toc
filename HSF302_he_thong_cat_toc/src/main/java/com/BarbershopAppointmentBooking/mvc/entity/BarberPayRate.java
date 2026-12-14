package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "barber_pay_rate", schema = "barbershop",
        uniqueConstraints = @UniqueConstraint(name = "uq_barber_pay_rate_start", columnNames = {"barber_id", "service_stage_id", "effective_from"}),
        check = @CheckConstraint(name = "ck_barber_pay_rate_percent", constraint = "commission_percent >= 0 AND commission_percent <= 100"))
public class BarberPayRate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "barber_pay_rate_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barber_id", nullable = false)
    private Barber barber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_stage_id", nullable = false)
    private ServiceStage stage;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "commission_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal commissionPercent;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
