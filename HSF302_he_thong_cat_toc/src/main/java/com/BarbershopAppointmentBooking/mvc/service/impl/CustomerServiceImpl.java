package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findCustomerIdByPhone(String rawPhone) {
        String phone = PhoneNumbers.normalize(rawPhone);
        if (!PhoneNumbers.isValid(phone)) {
            return Optional.empty();
        }
        return customerRepository.findByAccountPhone(phone).map(customer -> customer.getId());
    }
}
