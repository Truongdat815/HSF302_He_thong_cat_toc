package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form thêm/sửa hạng khách (F31). */
@Getter
@Setter
public class CustomerTierRequest {

    @NotBlank(message = "Vui lòng nhập tên hạng.")
    @Size(max = 80, message = "Tên hạng tối đa 80 ký tự.")
    private String name;

    @Size(max = 500, message = "Mô tả tối đa 500 ký tự.")
    private String description;
}
