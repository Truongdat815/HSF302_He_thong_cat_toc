package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.AccountDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.RegisterRequest;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.exception.AuthException;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AdminRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import com.BarbershopAppointmentBooking.mvc.service.AuthService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String DUPLICATE_PHONE = "Số điện thoại này đã được đăng ký.";

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final AdminRepository adminRepository;
    private final BarberRepository barberRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public AccountDto registerCustomer(RegisterRequest request) {
        String phone = PhoneNumbers.normalize(request.getPhoneNumber());
        if (!PhoneNumbers.isValid(phone)) {
            throw new AuthException("phoneNumber", "Số điện thoại phải gồm 10 chữ số, bắt đầu bằng 0.");
        }
        if (accountRepository.existsByPhone(phone)) {
            throw new AuthException("phoneNumber", DUPLICATE_PHONE);
        }

        OffsetDateTime now = OffsetDateTime.now();
        Account account = new Account();
        account.setPhone(phone);
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        account.setFullName(request.getFullName().trim());
        account.setEmail(normalizeEmail(request.getEmail()));
        account.setStatus("ACTIVE");
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        try {
            account = accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException ex) {
            // Hai người đăng ký cùng SĐT cùng lúc: ràng buộc unique ở DB chặn người thứ hai.
            throw new AuthException("phoneNumber", DUPLICATE_PHONE);
        }

        Customer customer = new Customer();
        customer.setAccount(account);
        customer.setCreatedAt(now);
        customer.setUpdatedAt(now);
        customerRepository.save(customer);
        return AccountDto.convertToDto(account);
    }

    @Override
    @Transactional(readOnly = true)
    public String resolveRole(Long accountId) {
        if (accountId == null) {
            return null;
        }
        if (adminRepository.existsById(accountId)) {
            return Roles.ADMIN;
        }
        if (barberRepository.existsById(accountId)) {
            return Roles.BARBER;
        }
        if (customerRepository.existsById(accountId)) {
            return Roles.CUSTOMER;
        }
        return null;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
