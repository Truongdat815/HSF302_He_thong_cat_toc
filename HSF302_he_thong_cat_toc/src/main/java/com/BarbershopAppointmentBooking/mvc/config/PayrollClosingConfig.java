package com.BarbershopAppointmentBooking.mvc.config;

import com.BarbershopAppointmentBooking.mvc.service.PayrollPeriodService;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class PayrollClosingConfig {
    private final BranchRepository branches;
    private final PayrollPeriodService periods;

    @Scheduled(fixedDelayString = "${payroll.poll-ms:60000}", initialDelay = 1000)
    public void closeDue() {
        for (var branch : branches.findAll()) {
            try {
                periods.catchUp(branch.getId());
            } catch (RuntimeException ex) {
                log.error("Payroll close failed for branch {}", branch.getId(), ex);
            }
        }
    }
}
