package com.BarbershopAppointmentBooking.mvc.dto.response;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceStageDto;

import java.util.List;

public final class AdminServiceViews {
    private AdminServiceViews() {}

    public record Option(Long id, String name) {}
    public record Row(ServiceDto service, String categoryName, String branchName, List<ServiceStageDto> stages) {
        public long duration() {
            return stages.stream().mapToLong(ServiceStageDto::getEstimatedDurationMinutes).sum();
        }
    }
}
