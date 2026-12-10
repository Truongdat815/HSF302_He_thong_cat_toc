package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ServiceStageForm {
    @NotBlank(message = "Vui lòng nhập tên công đoạn.")
    @Size(max = 150, message = "Tên công đoạn tối đa 150 ký tự.")
    private String name;
    private String description;
    @NotNull(message = "Vui lòng nhập thứ tự.")
    @Positive(message = "Thứ tự phải lớn hơn 0.")
    private Integer sequenceOrder;
    @NotNull(message = "Vui lòng nhập thời lượng.")
    @Positive(message = "Thời lượng phải lớn hơn 0.")
    private Integer estimatedDurationMinutes;
    @NotNull(message = "Vui lòng nhập khoảng nghỉ tối thiểu.")
    @PositiveOrZero(message = "Khoảng nghỉ tối thiểu không được âm.")
    private Integer minimumGapMinutes = 0;
    private boolean required = true;

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }
}
