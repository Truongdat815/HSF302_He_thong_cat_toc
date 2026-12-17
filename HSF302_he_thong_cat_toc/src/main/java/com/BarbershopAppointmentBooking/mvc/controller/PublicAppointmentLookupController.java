package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public/appointments")
@RequiredArgsConstructor
public class PublicAppointmentLookupController {

    private final CustomerService customerService;
    private final BookingService bookingService;
    private final Clock clock;

    public record LookupItem(
            String appointmentCode,
            String branchName,
            List<String> serviceNames,
            String primaryBarberName,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt,
            Integer totalDurationMinutes,
            BigDecimal totalPrice,
            String status
    ) {}

    @GetMapping("/lookup")
    public ResponseEntity<?> lookupUpcomingByPhone(@RequestParam(required = false) String phone) {
        String normalized = PhoneNumbers.normalize(phone);
        if (!PhoneNumbers.isValid(normalized)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Vui lòng nhập số điện thoại hợp lệ (10 chữ số, bắt đầu bằng 0)."
            ));
        }
        bookingService.findExpiredAppointmentIds().forEach(bookingService::cancelIfExpired);
        Long customerId = customerService.findCustomerIdByPhone(normalized).orElse(null);
        if (customerId == null) {
            return ResponseEntity.ok(Map.of("phone", normalized, "appointments", List.of()));
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<LookupItem> items = bookingService.getCustomerAppointments(customerId, "UPCOMING", null).stream()
                .filter(a -> a.getFirstStartsAt() != null && !a.getFirstStartsAt().isBefore(now.minusHours(2)))
                .map(a -> new LookupItem(
                        a.getAppointmentCode(),
                        a.getBranchName(),
                        a.getServiceNames(),
                        a.getPrimaryBarberName(),
                        a.getFirstStartsAt(),
                        a.getLastEndsAt(),
                        a.getTotalDurationMinutes(),
                        a.getTotalPrice(),
                        a.getStatus()
                ))
                .toList();
        return ResponseEntity.ok(Map.of("phone", normalized, "appointments", items));
    }
}
