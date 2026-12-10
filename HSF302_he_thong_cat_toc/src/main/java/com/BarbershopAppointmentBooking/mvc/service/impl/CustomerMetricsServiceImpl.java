package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerMetricsDto;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentRepository;
import com.BarbershopAppointmentBooking.mvc.service.CustomerMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerMetricsServiceImpl implements CustomerMetricsService {

    private static final String STATUS_COMPLETED = "COMPLETED";

    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;

    @Override
    public CustomerMetricsDto getVisitAndSpend(Long customerId) {
        if (customerId == null) {
            return new CustomerMetricsDto(null, 0L, BigDecimal.ZERO, null);
        }
        long visitCount = appointmentRepository.countByCustomerIdAndStatus(customerId, STATUS_COMPLETED);
        BigDecimal netSpend = paymentRepository.sumCustomerNetSpend(customerId);
        OffsetDateTime lastVisitAt = visitCount > 0
                ? appointmentRepository.summarizeCompletedVisitsByCustomers(List.of(customerId)).stream()
                        .findFirst()
                        .map(AppointmentRepository.CustomerVisitProjection::getLastVisitAt)
                        .orElse(null)
                : null;
        return new CustomerMetricsDto(
                customerId,
                visitCount,
                netSpend != null ? netSpend : BigDecimal.ZERO,
                lastVisitAt);
    }

    @Override
    public Map<Long, CustomerMetricsDto> getVisitAndSpendForCustomers(Collection<Long> customerIds) {
        if (customerIds == null || customerIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> uniqueIds = customerIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (uniqueIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, AppointmentRepository.CustomerVisitProjection> visitsByCustomer = new HashMap<>();
        for (AppointmentRepository.CustomerVisitProjection row :
                appointmentRepository.summarizeCompletedVisitsByCustomers(uniqueIds)) {
            visitsByCustomer.put(row.getCustomerId(), row);
        }

        Map<Long, BigDecimal> spendByCustomer = new HashMap<>();
        for (PaymentRepository.CustomerNetSpendProjection row :
                paymentRepository.summarizeNetSpendByCustomers(uniqueIds)) {
            spendByCustomer.put(row.getCustomerId(), row.getNetSpend());
        }

        Map<Long, CustomerMetricsDto> result = new LinkedHashMap<>();
        for (Long id : uniqueIds) {
            AppointmentRepository.CustomerVisitProjection visit = visitsByCustomer.get(id);
            long visitCount = visit != null ? visit.getVisitCount() : 0L;
            OffsetDateTime lastVisitAt = visit != null ? visit.getLastVisitAt() : null;
            BigDecimal netSpend = spendByCustomer.getOrDefault(id, BigDecimal.ZERO);
            result.put(id, new CustomerMetricsDto(id, visitCount, netSpend, lastVisitAt));
        }
        return Map.copyOf(result);
    }
}
