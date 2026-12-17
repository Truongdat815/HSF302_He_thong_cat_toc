package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.OffsetDateTime;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "payroll_period", schema = "barbershop")
public class PayrollPeriod {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payroll_period_id")
    private Long id;
    @Column(name = "branch_id")
    private Long branchId;
    @Column(name = "payroll_month")
    private LocalDate payrollMonth;
    @Column(name = "starts_at")
    private OffsetDateTime startsAt;
    @Column(name = "ends_at")
    private OffsetDateTime endsAt;
    @Column(name = "timezone", length = 60)
    private String timezone;
    @Column(name = "closing_day")
    private Short closingDay;
    @Column(name = "status", length = 12)
    private String status;
    @Column(name = "closed_at")
    private OffsetDateTime closedAt;
}
