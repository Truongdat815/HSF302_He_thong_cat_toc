package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ServiceLevelPriceForm {
    @NotNull(message = "Vui lòng chọn dịch vụ.")
    private Long serviceId;
    @NotNull(message = "Vui lòng chọn cấp bậc.")
    private Long barberLevelId;
    @NotNull(message = "Vui lòng nhập giá.")
    @PositiveOrZero(message = "Giá không được âm.")
    @Digits(integer = 12, fraction = 2, message = "Giá tối đa 12 chữ số nguyên và 2 chữ số thập phân.")
    private BigDecimal price;
}
