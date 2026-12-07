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
public class BarberServiceId implements Serializable {
    private static final long serialVersionUID = 6349945503305311008L;
    @NotNull
    @Column(name = "barber_id", nullable = false)
    private Long barberId;

    @NotNull
    @Column(name = "service_id", nullable = false)
    private Long serviceId;


}