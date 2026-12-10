package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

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

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }
}
