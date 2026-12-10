package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SpecialtyForm {
    @NotBlank(message = "Vui lòng nhập tên chuyên môn.")
    @Size(max = 100, message = "Tên chuyên môn tối đa 100 ký tự.")
    private String name;
    private String description;

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }
}
