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
@Table(name = "barber_commission", schema = "barbershop",
        indexes = @Index(name = "idx_barber_commission_month", columnList = "barber_id, earned_month"))
public class BarberCommission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "barber_commission_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_service_id", nullable = false)
    private AppointmentService line;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_detail_id", nullable = false, unique = true)
    private AppointmentDetail detail;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barber_id", nullable = false)
    private Barber barber;

    @Column(name = "commission_percent", precision = 5, scale = 2)
    private BigDecimal commissionPercent;

    @Column(name = "earned_at", nullable = false)
    private OffsetDateTime earnedAt;

    @Column(name = "earned_month", nullable = false)
    private LocalDate earnedMonth;

    @Column(name = "is_combo_snapshot")
    private Boolean comboSnapshot;

    @Column(name = "base_percent", precision = 5, scale = 2)
    private BigDecimal basePercent;

    @Column(name = "shift_percent", precision = 5, scale = 2)
    private BigDecimal shiftPercent;

    @Column(name = "badge_percent", precision = 5, scale = 2)
    private BigDecimal badgePercent;

    @Column(name = "level_percent", precision = 5, scale = 2)
    private BigDecimal levelPercent;

    @Column(name = "payroll_period_id")
    private Long payrollPeriodId;
    @Column(name = "allocated_base_amount", precision = 14, scale = 2)
    private BigDecimal allocatedBaseAmount;
    @Column(name = "review_bonus_percent", precision = 5, scale = 2)
    private BigDecimal reviewBonusPercent;
}
