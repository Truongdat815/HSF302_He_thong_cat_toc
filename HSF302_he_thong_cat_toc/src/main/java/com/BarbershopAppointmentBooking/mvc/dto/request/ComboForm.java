package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ComboForm extends ServiceForm {
    @NotNull(message = "Vui lòng chọn dịch vụ cho gói Combo.")
    private List<@NotNull @Positive Long> serviceIds = new ArrayList<>();
    private boolean refreshStages;
}
