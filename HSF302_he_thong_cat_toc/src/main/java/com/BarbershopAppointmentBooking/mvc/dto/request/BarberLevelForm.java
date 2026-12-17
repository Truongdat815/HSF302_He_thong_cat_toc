package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class BarberLevelForm {
    @NotBlank(message = "Vui lòng nhập tên cấp bậc.")
    @Size(max = 100, message = "Tên cấp bậc tối đa 100 ký tự.")
    private String name;
    private String description;
    @Positive(message = "Thứ hạng phải lớn hơn 0.")
    @NotNull(message = "Vui lòng nhập thứ hạng.")
    private Integer rankOrder;
    @NotNull(message = "Vui lòng nhập mức thưởng hoa hồng.")
    @DecimalMin(value = "0", message = "Mức thưởng không được âm.")
    @DecimalMax(value = "100", message = "Mức thưởng không được vượt quá 100%.")
    @Digits(integer = 3, fraction = 2, message = "Mức thưởng có tối đa 2 chữ số thập phân.")
    private BigDecimal commissionBonusPercent = BigDecimal.ZERO;

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }
}
