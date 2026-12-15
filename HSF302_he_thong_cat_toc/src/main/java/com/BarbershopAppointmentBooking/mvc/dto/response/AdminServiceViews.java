package com.BarbershopAppointmentBooking.mvc.dto.response;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceStageDto;

import java.math.BigDecimal;
import java.util.List;

public final class AdminServiceViews {
    private AdminServiceViews() {}

    public record Option(Long id, String name) {}
    public record ComboStages(Long branchId, List<Long> serviceIds, long duration, long slotDuration,
                              boolean changed, boolean canRefresh) {}
    public record Row(ServiceDto service, String categoryName, String branchName, List<ServiceStageDto> stages,
                      List<String> componentNames, BigDecimal regularPrice, boolean availableAsComponent) {
        public BigDecimal savings() {
            return regularPrice.subtract(service.getBasePrice()).max(BigDecimal.ZERO);
        }

        public long duration() {
            return stages.stream().mapToLong(ServiceStageDto::getEstimatedDurationMinutes).sum();
        }

        public long gapMinutes() {
            return stages.stream().skip(1).mapToLong(ServiceStageDto::getMinimumGapMinutes).sum();
        }

        public int firstGapMinutes() {
            return stages.isEmpty() ? 0 : stages.getFirst().getMinimumGapMinutes();
        }
    }
}
