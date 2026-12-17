package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "payroll_adjustment", schema = "barbershop")
public class PayrollAdjustment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payroll_adjustment_id")
    private Long id;
    @Column(name = "payroll_period_id")
    private Long payrollPeriodId;
    @Column(name = "barber_id")
    private Long barberId;
    @Column(name = "barber_commission_id")
    private Long barberCommissionId;
    @Column(name = "payment_id")
    private Long paymentId;
    @Column(name = "payroll_disbursement_id")
    private Long payrollDisbursementId;
    @Column(name = "admin_id")
    private Long adminId;
    @Column(name = "kind", length = 24)
    private String kind;
    @Column(name = "amount", precision = 18, scale = 0)
    private BigDecimal amount;
    @Column(name = "source_key", length = 200)
    private String sourceKey;
    @Column(name = "reason", columnDefinition = "text")
    private String reason;
    @Column(name = "recorded_at")
    private OffsetDateTime recordedAt;
}
