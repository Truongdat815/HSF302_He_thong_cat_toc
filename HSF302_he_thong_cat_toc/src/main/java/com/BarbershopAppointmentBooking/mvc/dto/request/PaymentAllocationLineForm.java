package com.BarbershopAppointmentBooking.mvc.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentAllocationLineForm {
    private Long appointmentServiceId;
    private BigDecimal amount;
}
