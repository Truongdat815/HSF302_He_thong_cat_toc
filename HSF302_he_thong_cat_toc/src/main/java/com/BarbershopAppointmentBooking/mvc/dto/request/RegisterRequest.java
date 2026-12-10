package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Dữ liệu form đăng ký khách (F01). Tên trường trùng thuộc tính name trên giao diện. */
@Getter
@Setter
public class RegisterRequest {

    @NotBlank(message = "Vui lòng nhập họ và tên.")
    @Size(min = 2, max = 150, message = "Họ và tên cần từ 2 đến 150 ký tự.")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập số điện thoại.")
    private String phoneNumber;

    @NotBlank(message = "Vui lòng nhập email (dùng để lấy lại mật khẩu).")
    @Email(message = "Email chưa đúng định dạng.")
    @Size(max = 254, message = "Email tối đa 254 ký tự.")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu.")
    @Size(min = 6, max = 72, message = "Mật khẩu cần từ 6 đến 72 ký tự.")
    private String password;
}
