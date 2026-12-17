package com.BarbershopAppointmentBooking.mvc.dto.request;

import com.BarbershopAppointmentBooking.mvc.validation.WholeVnd;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentAllocationLineForm {
    private Long appointmentServiceId;
    @Digits(integer = 12, fraction = 2, message = "Số tiền phân bổ tối đa 12 chữ số.")
    @WholeVnd(message = "Số tiền phân bổ phải là số nguyên VNĐ, không có số lẻ.")
    private BigDecimal amount;
}
