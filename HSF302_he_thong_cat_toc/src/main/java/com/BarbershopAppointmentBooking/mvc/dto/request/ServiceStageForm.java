package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

import java.util.LinkedHashSet;
import java.util.Set;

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
    private boolean restrictBarbers;
    private Set<Long> eligibleBarberIds = new LinkedHashSet<>();
    @PositiveOrZero(message = "Giá phần việc không được âm.")
    @Digits(integer = 12, fraction = 2, message = "Giá phần việc tối đa 12 chữ số nguyên và 2 chữ số thập phân.")
    private BigDecimal commissionBaseAmount;

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }
}
