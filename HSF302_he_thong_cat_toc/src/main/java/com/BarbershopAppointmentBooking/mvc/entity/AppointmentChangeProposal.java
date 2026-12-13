package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "appointment_change_proposal", schema = "barbershop",
        indexes = @Index(name = "idx_appointment_change_detail", columnList = "appointment_detail_id"),
        check = @CheckConstraint(name = "ck_appointment_change_status",
                constraint = "status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED')"))
public class AppointmentChangeProposal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "appointment_change_proposal_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_detail_id", nullable = false)
    private AppointmentDetail detail;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "original_barber_id", nullable = false)
    private Barber originalBarber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposed_barber_id", nullable = false)
    private Barber proposedBarber;

    @Column(name = "original_start", nullable = false)
    private OffsetDateTime originalStart;

    @Column(name = "proposed_start", nullable = false)
    private OffsetDateTime proposedStart;

    @Column(name = "duty_substitution", nullable = false, columnDefinition = "boolean default false")
    private boolean dutySubstitution;

    @Column(name = "note", length = 400)
    private String note;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;
}
