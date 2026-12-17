package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "payroll_disbursement", schema = "barbershop")
public class PayrollDisbursement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payroll_disbursement_id")
    private Long id;
    @Column(name = "branch_id")
    private Long branchId;
    @Column(name = "barber_id")
    private Long barberId;
    @Column(name = "admin_id")
    private Long adminId;
    @Column(name = "reference", length = 100)
    private String reference;
    @Column(name = "amount", precision = 18, scale = 0)
    private BigDecimal amount;
    @Column(name = "method", length = 12)
    private String method;
    @Column(name = "paid_at")
    private OffsetDateTime paidAt;
}
