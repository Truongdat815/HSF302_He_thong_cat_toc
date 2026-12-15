package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form Admin thêm khách tại quầy (F31). Email không bắt buộc vì khách tại quầy có thể không cung cấp. */
@Getter
@Setter
public class AdminCustomerCreateRequest {

    @NotBlank(message = "Vui lòng nhập họ và tên khách.")
    @Size(min = 2, max = 150, message = "Họ và tên cần từ 2 đến 150 ký tự.")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập số điện thoại.")
    private String phoneNumber;

    @Email(message = "Email chưa đúng định dạng.")
    @Size(max = 254, message = "Email tối đa 254 ký tự.")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu ban đầu cho khách.")
    @Size(min = 6, max = 72, message = "Mật khẩu cần từ 6 đến 72 ký tự.")
    private String password;

    /** Hạng gán ngay khi tạo; để trống là chưa có hạng. */
    private Long tierId;
}
