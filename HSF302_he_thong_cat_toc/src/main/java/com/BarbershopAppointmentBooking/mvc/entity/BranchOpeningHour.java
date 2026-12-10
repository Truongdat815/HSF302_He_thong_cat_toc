package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.*;

@Getter @Setter @Entity
@Table(name="branch_opening_hour", schema="barbershop")
public class BranchOpeningHour {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="branch_opening_hour_id") private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="branch_id", nullable=false) private Branch branch;
    @Column(name="day_of_week", nullable=false) private Integer dayOfWeek;
    @Column(name="opens_at", nullable=false) private LocalTime opensAt;
    @Column(name="closes_at", nullable=false) private LocalTime closesAt;
    @Column(name="effective_from", nullable=false) private LocalDate effectiveFrom;
    @Column(name="effective_to") private LocalDate effectiveTo;
    @Column(name="status", nullable=false, length=20) private String status;
    @Column(name="created_at", nullable=false) private OffsetDateTime createdAt;
}
