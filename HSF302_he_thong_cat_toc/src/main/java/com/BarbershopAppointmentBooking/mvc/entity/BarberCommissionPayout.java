package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "barber_commission_payout", schema = "barbershop",
        indexes = @Index(name = "idx_barber_commission_payout_credit", columnList = "barber_commission_id"),
        check = @CheckConstraint(name = "ck_barber_commission_payout_positive", constraint = "amount > 0"))
public class BarberCommissionPayout {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "barber_commission_payout_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barber_commission_id", nullable = false)
    private BarberCommission commission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admin_id", nullable = false)
    private Admin admin;

    @Column(name = "amount", nullable = false, precision = 14, scale = 0)
    private BigDecimal amount;

    @Column(name = "paid_at", nullable = false)
    private OffsetDateTime paidAt;

    @Column(name = "reference", nullable = false, length = 100)
    private String reference;

    @Column(name = "payroll_disbursement_id")
    private Long payrollDisbursementId;
}
