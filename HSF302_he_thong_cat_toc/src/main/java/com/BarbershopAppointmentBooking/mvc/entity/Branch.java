package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "branch", schema = "barbershop")
public class Branch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "branch_id", nullable = false)
    private Long id;

    @Size(max = 150)
    @NotNull
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Size(max = 500)
    @NotNull
    @Column(name = "address", nullable = false, length = 500)
    private String address;

    @Size(max = 20)
    @NotNull
    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Size(max = 254)
    @Column(name = "email", length = 254)
    private String email;

    @Size(max = 60)
    @NotNull
    @ColumnDefault("'Asia/Ho_Chi_Minh'")
    @Column(name = "timezone", nullable = false, length = 60)
    private String timezone;

    @NotNull
    @ColumnDefault("120")
    @Column(name = "cancellation_notice_minutes", nullable = false)
    private Integer cancellationNoticeMinutes;

    @Size(max = 20)
    @NotNull
    @ColumnDefault("'ACTIVE'")
    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payroll_shift_tiers")
    private String payrollShiftTiers;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payroll_review_tiers")
    private String payrollReviewTiers;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "payroll_closing_day")
    private Short payrollClosingDay = 25;
    @Column(name = "payroll_next_closing_day")
    private Short payrollNextClosingDay;
    @Column(name = "payroll_change_month")
    private java.time.LocalDate payrollChangeMonth;
}
