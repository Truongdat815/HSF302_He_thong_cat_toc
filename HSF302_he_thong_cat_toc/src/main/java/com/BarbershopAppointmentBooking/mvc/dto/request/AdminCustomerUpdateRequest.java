package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminCustomerUpdateRequest {
    @NotBlank(message = "Vui lòng nhập họ và tên khách.")
    @Size(min = 2, max = 150, message = "Họ và tên phải từ 2 đến 150 ký tự.")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập số điện thoại.")
    @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự.")
    private String phoneNumber;

    @Email(message = "Email chưa đúng định dạng.")
    @Size(max = 254, message = "Email tối đa 254 ký tự.")
    private String email;

    private Long tierId;

    private Long favoriteBarberId;
}
