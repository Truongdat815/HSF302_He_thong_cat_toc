package com.BarbershopAppointmentBooking.mvc.service;

import java.time.YearMonth;

public interface PayrollPeriodService {
    void catchUp(Long branchId);
    void configure(Long branchId, int day);
    PayrollService.Cycle cycle(Long branchId, YearMonth selected);
}
