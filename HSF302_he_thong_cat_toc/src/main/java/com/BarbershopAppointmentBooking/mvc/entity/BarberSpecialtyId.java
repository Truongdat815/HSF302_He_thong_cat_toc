package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@EqualsAndHashCode
@Embeddable
public class BarberSpecialtyId implements Serializable {
    private static final long serialVersionUID = 333116344027429472L;
    @NotNull
    @Column(name = "barber_id", nullable = false)
    private Long barberId;

    @NotNull
    @Column(name = "specialty_id", nullable = false)
    private Long specialtyId;


}