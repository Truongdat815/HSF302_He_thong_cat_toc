package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BookingHoldRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceLevelPriceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PricingServiceImpl implements PricingService {
    private final ServiceRepository serviceRepository;
    private final BarberRepository barberRepository;
    private final ServiceLevelPriceRepository serviceLevelPriceRepository;
    private final AppointmentServiceRepository appointmentServices;
    private final BranchRepository branches;
    private final BookingHoldRepository holds;
    private final ScheduleService schedule;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public BigDecimal resolvePrice(Long serviceId, Long barberId) {
        com.BarbershopAppointmentBooking.mvc.entity.Service service = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new BookingException("SERVICE_NOT_FOUND", "Service not found: " + serviceId));
        if (barberId == null) {
            return service.getBasePrice();
        }
        return barberRepository.findById(barberId)
                .filter(barber -> barber.getBarberLevel() != null)
                .flatMap(barber -> serviceLevelPriceRepository
                        .findByServiceIdAndBarberLevelIdAndStatus(service.getId(), barber.getBarberLevel().getId(), "ACTIVE")
                        .map(ServiceLevelPrice::getPrice))
                .orElseGet(service::getBasePrice);
    }

    @Override
    @Transactional
    public com.BarbershopAppointmentBooking.mvc.entity.Service lockServiceForRepricing(Long serviceId, Long newBranchId) {
        var currentBranchId = serviceRepository.findBranchId(serviceId)
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy dịch vụ."));
        var branchIds = new TreeSet<>(appointmentServices.findAppointmentBranchIds(serviceId));
        branchIds.add(currentBranchId);
        if (newBranchId != null) branchIds.add(newBranchId);
        // Booking and collection also serialize by branch, so a successful receipt cannot race a price update.
        for (var branchId : branchIds) {
            branches.findByIdForUpdate(branchId).orElseThrow(() -> new CatalogValidationException("Chi nhánh không tồn tại."));
        }
        var service = serviceRepository.findByIdForUpdate(serviceId)
                .orElseThrow(() -> new CatalogValidationException("Không tìm thấy dịch vụ."));
        if (!Objects.equals(service.getBranch().getId(), currentBranchId)
                || !branchIds.containsAll(appointmentServices.findAppointmentBranchIds(serviceId))) {
            throw new CatalogValidationException("Chi nhánh của dịch vụ vừa thay đổi. Hãy tải lại và thử lại.");
        }
        return service;
    }

    @Override
    @Transactional
    public void repriceUnpaidInvoices(com.BarbershopAppointmentBooking.mvc.entity.Service service, Long changedLevelId) {
        var pricesByLevel = serviceLevelPriceRepository.findByServiceIdAndStatus(service.getId(), "ACTIVE").stream()
                .collect(Collectors.toMap(p -> p.getBarberLevel().getId(), ServiceLevelPrice::getPrice));
        var affected = new HashSet<Long>();
        var now = OffsetDateTime.now(clock);
        for (var line : appointmentServices.findLinesWithoutCollection(service.getId())) {
            var level = line.getPricingBarber().getBarberLevel();
            var levelId = level == null ? null : level.getId();
            if (changedLevelId == null ? pricesByLevel.containsKey(levelId) : !changedLevelId.equals(levelId)) continue;
            var newPrice = pricesByLevel.getOrDefault(levelId, service.getBasePrice());
            if (line.getAgreedPrice().compareTo(newPrice) == 0) continue;
            line.setAgreedPrice(newPrice);
            line.setUpdatedAt(now);
            affected.add(line.getAppointment().getId());
        }
        if (affected.isEmpty()) return;
        var waitingHolds = holds.findByAppointmentIdIn(affected).stream()
                .filter(hold -> "WAITING".equals(hold.getStatus()))
                .collect(Collectors.toMap(hold -> hold.getAppointment().getId(), hold -> hold.getId()));
        if (waitingHolds.isEmpty()) return;
        for (var invoice : appointmentServices.sumInvoiceTotals(waitingHolds.keySet())) {
            schedule.adjustUnpaidInvoiceHold(waitingHolds.get(invoice.getAppointmentId()), invoice.getTotal());
        }
    }
}
