package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.entity.Service;
import java.math.BigDecimal;

public interface PricingService {
    BigDecimal resolvePrice(Long serviceId, Long barberId);
    Service lockServiceForRepricing(Long serviceId, Long newBranchId);
    void repriceUnpaidInvoices(Service service, Long changedLevelId);
}
