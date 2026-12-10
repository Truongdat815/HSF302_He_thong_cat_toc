package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ServiceForm {
    @NotBlank(message = "Vui lòng nhập tên dịch vụ.")
    @Size(max = 150, message = "Tên dịch vụ tối đa 150 ký tự.")
    private String name;
    private String description;
    @NotNull(message = "Vui lòng chọn chi nhánh.")
    private Long branchId;
    @NotNull(message = "Vui lòng chọn danh mục.")
    private Long serviceCategoryId;
    @NotNull(message = "Vui lòng nhập giá.")
    @PositiveOrZero(message = "Giá không được âm.")
    @Digits(integer = 12, fraction = 2, message = "Giá tối đa 12 chữ số nguyên và 2 chữ số thập phân.")
    private BigDecimal basePrice;
    private boolean combo;

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }
}
