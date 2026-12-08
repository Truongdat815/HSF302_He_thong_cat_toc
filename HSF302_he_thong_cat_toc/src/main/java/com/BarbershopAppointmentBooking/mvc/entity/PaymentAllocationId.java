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
public class PaymentAllocationId implements Serializable {
    private static final long serialVersionUID = 1007970633958777122L;
    @NotNull
    @Column(name = "payment_id", nullable = false)
    private Long paymentId;

    @NotNull
    @Column(name = "appointment_service_id", nullable = false)
    private Long appointmentServiceId;


}