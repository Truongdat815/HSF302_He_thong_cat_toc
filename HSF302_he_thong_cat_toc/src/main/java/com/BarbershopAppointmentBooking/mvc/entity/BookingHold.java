package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter @Setter @Entity
@Table(name="booking_hold", schema="barbershop")
public class BookingHold {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="booking_hold_id") private Long id;
    @OneToOne(optional=false, fetch=FetchType.LAZY)
    @JoinColumn(name="appointment_id", nullable=false, unique=true) private Appointment appointment;
    @Column(name="required_amount", nullable=false, precision=14, scale=2) private BigDecimal requiredAmount;
    @Column(name="created_at", nullable=false) private OffsetDateTime createdAt;
    @Column(name="expires_at", nullable=false) private OffsetDateTime expiresAt;
    @Column(name="status", nullable=false, length=20) private String status;
    @Column(name="resolved_at") private OffsetDateTime resolvedAt;
}
