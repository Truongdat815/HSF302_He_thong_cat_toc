package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.security.AccountPrincipal;
import com.BarbershopAppointmentBooking.mvc.service.AccountUserDetailsService;
import com.BarbershopAppointmentBooking.mvc.service.AuthService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountUserDetailsServiceImpl implements AccountUserDetailsService {

    private final AccountRepository accountRepository;
    private final AuthService authService;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        String phone = PhoneNumbers.normalize(username);
        if (!PhoneNumbers.isValid(phone)) {
            throw new UsernameNotFoundException("Account not found");
        }
        Account account = accountRepository.findByPhone(phone)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        String role = authService.resolveRole(account.getId());
        if (role == null) {
            throw new UsernameNotFoundException("Account has no profile");
        }
        return new AccountPrincipal(account.getId(), account.getPhone(), account.getPasswordHash(),
                account.getFullName(), role, "ACTIVE".equalsIgnoreCase(account.getStatus()));
    }
}
