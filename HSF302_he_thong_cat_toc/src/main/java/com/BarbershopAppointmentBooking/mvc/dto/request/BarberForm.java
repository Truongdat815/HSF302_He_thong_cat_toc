package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
public class BarberForm {
    private Long accountId;
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự.")
    private String fullName;
    @Size(max = 32, message = "Số điện thoại quá dài.")
    private String phoneNumber;
    private String password;
    @NotNull(message = "Vui lòng chọn chi nhánh.")
    private Long branchId;
    private Long barberLevelId;
    @PastOrPresent(message = "Ngày bắt đầu làm nghề không được ở tương lai.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate careerStartedOn;
    private String bio;
    private Set<Long> specialtyIds = new LinkedHashSet<>();
    private Set<Long> serviceIds = new LinkedHashSet<>();
}
