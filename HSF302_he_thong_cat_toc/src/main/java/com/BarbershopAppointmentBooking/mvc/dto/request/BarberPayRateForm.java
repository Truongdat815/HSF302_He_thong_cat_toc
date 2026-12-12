package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record BarberPayRateForm(
        @NotNull(message = "Nhập tỷ lệ hoa hồng.")
        @PositiveOrZero(message = "Tỷ lệ hoa hồng không được âm.")
        @DecimalMax(value = "100", inclusive = false, message = "Tỷ lệ hoa hồng phải nhỏ hơn 100%.")
        @Digits(integer = 3, fraction = 2, message = "Tỷ lệ hoa hồng có tối đa 2 chữ số thập phân.") BigDecimal commissionPercent) {}
