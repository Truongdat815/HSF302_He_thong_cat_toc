package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
public class CertificationForm {
    @NotBlank(message = "Vui lòng nhập tên chứng nhận.")
    @Size(max = 150, message = "Tên chứng nhận tối đa 150 ký tự.")
    private String name;
    @Size(max = 150, message = "Tên đơn vị cấp tối đa 150 ký tự.")
    private String issuer;
    @PastOrPresent(message = "Ngày cấp không được ở tương lai.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate issuedOn;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiresOn;
    @Size(max = 2048, message = "Đường dẫn tối đa 2048 ký tự.")
    @Pattern(regexp = "^$|^https://[^\\s]+$", message = "Đường dẫn chứng nhận phải dùng HTTPS.")
    private String certificateUrl;

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }
}
