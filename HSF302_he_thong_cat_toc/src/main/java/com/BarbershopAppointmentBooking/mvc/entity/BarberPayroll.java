package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "barber_payroll", schema = "barbershop")
public class BarberPayroll {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "barber_payroll_id")
    private Long id;
    @Column(name = "payroll_period_id")
    private Long payrollPeriodId;
    @Column(name = "barber_id")
    private Long barberId;
    @Column(name = "opening_balance", precision = 18, scale = 0)
    private BigDecimal openingBalance;
    @Column(name = "gross_earned", precision = 18, scale = 0)
    private BigDecimal grossEarned;
    @Column(name = "eligible_increase", precision = 18, scale = 0)
    private BigDecimal eligibleIncrease;
    @Column(name = "refund_reduction", precision = 18, scale = 0)
    private BigDecimal refundReduction;
    @Column(name = "adjustments", precision = 18, scale = 0)
    private BigDecimal adjustments;
    @Column(name = "paid", precision = 18, scale = 0)
    private BigDecimal paid;
    @Column(name = "closing_balance", precision = 18, scale = 0)
    private BigDecimal closingBalance;
    @Column(name = "completed_stages")
    private Integer completedStages;
}
