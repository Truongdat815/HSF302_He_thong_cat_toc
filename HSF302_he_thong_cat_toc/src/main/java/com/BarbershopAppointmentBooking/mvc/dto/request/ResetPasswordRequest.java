package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form đặt mật khẩu mới từ link trong email (F03). */
@Getter
@Setter
public class ResetPasswordRequest {

    @NotBlank(message = "Link đặt lại mật khẩu không hợp lệ.")
    private String token;

    @NotBlank(message = "Vui lòng nhập mật khẩu mới.")
    @Size(min = 6, max = 72, message = "Mật khẩu cần từ 6 đến 72 ký tự.")
    private String password;

    @NotBlank(message = "Vui lòng nhập lại mật khẩu mới.")
    private String confirmPassword;
}
