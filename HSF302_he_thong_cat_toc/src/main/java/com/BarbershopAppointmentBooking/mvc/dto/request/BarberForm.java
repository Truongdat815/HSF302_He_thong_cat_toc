package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
public class BarberForm {
    private Long accountId;
    @NotNull(message = "Vui lòng chọn chi nhánh.")
    private Long branchId;
    private Long barberLevelId;
    @PastOrPresent(message = "Ngày bắt đầu làm nghề không được ở tương lai.")
    private LocalDate careerStartedOn;
    private String bio;
    private Set<Long> specialtyIds = new LinkedHashSet<>();
    private Set<Long> serviceIds = new LinkedHashSet<>();
}
