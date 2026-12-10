package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form hồ sơ khách (F04). Số điện thoại không có ở đây vì là tên đăng nhập, không cho sửa. */
@Getter
@Setter
public class ProfileRequest {

    @NotBlank(message = "Vui lòng nhập họ và tên.")
    @Size(min = 2, max = 150, message = "Họ và tên cần từ 2 đến 150 ký tự.")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email (dùng để lấy lại mật khẩu).")
    @Email(message = "Email chưa đúng định dạng.")
    @Size(max = 254, message = "Email tối đa 254 ký tự.")
    private String email;

    /** Để trống nghĩa là không chọn thợ yêu thích. */
    private Long favoriteBarberId;

    @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự.")
    private String defaultHairNote;
}
