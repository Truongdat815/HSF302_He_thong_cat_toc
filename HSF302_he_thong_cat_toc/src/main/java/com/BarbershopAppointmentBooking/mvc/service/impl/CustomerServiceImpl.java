package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.request.ChangePasswordRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.ProfileRequest;
import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerProfileViews;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.exception.AuthException;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.service.CustomerService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final BarberRepository barberRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findCustomerIdByPhone(String rawPhone) {
        String phone = PhoneNumbers.normalize(rawPhone);
        if (!PhoneNumbers.isValid(phone)) {
            return Optional.empty();
        }
        return customerRepository.findByAccountPhone(phone).map(customer -> customer.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerProfileViews.Profile getProfile(Long customerId) {
        return toView(loadCustomer(customerId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerProfileViews.BarberOption> getFavoriteBarberOptions() {
        return customerRepository.findActiveBarberOptions();
    }

    @Override
    @Transactional
    public CustomerProfileViews.Profile updateProfile(Long customerId, ProfileRequest request) {
        Customer customer = loadCustomer(customerId);
        Barber favorite = null;
        if (request.getFavoriteBarberId() != null) {
            favorite = barberRepository.findById(request.getFavoriteBarberId())
                    .filter(barber -> "ACTIVE".equalsIgnoreCase(barber.getStatus()))
                    .orElseThrow(() -> new AuthException("favoriteBarberId", "Thợ đã chọn không còn hoạt động."));
        }

        OffsetDateTime now = OffsetDateTime.now();
        Account account = customer.getAccount();
        account.setFullName(request.getFullName().trim());
        account.setEmail(blankToNull(request.getEmail()) == null ? null
                : request.getEmail().trim().toLowerCase(Locale.ROOT));
        account.setUpdatedAt(now);

        customer.setFavoriteBarber(favorite);
        customer.setDefaultHairNote(blankToNull(request.getDefaultHairNote()));
        customer.setUpdatedAt(now);
        return toView(customer);
    }

    @Override
    public ProfileRequest toProfileForm(CustomerProfileViews.Profile profile) {
        ProfileRequest form = new ProfileRequest();
        form.setFullName(profile.fullName());
        form.setEmail(profile.email());
        form.setFavoriteBarberId(profile.favoriteBarberId());
        form.setDefaultHairNote(profile.defaultHairNote());
        return form;
    }

    @Override
    @Transactional
    public void changePassword(Long customerId, ChangePasswordRequest request) {
        Customer customer = loadCustomer(customerId);
        Account account = customer.getAccount();
        if (!passwordEncoder.matches(request.getCurrentPassword(), account.getPasswordHash())) {
            throw new AuthException("currentPassword", "Mật khẩu hiện tại không đúng.");
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new AuthException("confirmPassword", "Xác nhận mật khẩu mới không khớp.");
        }
        if (passwordEncoder.matches(request.getNewPassword(), account.getPasswordHash())) {
            throw new AuthException("newPassword", "Mật khẩu mới phải khác mật khẩu hiện tại.");
        }
        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        account.setUpdatedAt(OffsetDateTime.now());
    }

    private Customer loadCustomer(Long customerId) {
        if (customerId == null) {
            throw new AuthException("customer", "Vui lòng đăng nhập bằng tài khoản khách hàng.");
        }
        return customerRepository.findProfileById(customerId)
                .orElseThrow(() -> new AuthException("customer", "Không tìm thấy hồ sơ khách hàng."));
    }

    private CustomerProfileViews.Profile toView(Customer customer) {
        Account account = customer.getAccount();
        Barber favorite = customer.getFavoriteBarber();
        return new CustomerProfileViews.Profile(
                customer.getId(),
                account.getFullName(),
                account.getPhone(),
                account.getEmail(),
                favorite == null ? null : favorite.getId(),
                favorite == null ? null : favorite.getAccount().getFullName(),
                customer.getDefaultHairNote(),
                customer.getCustomerTier() == null ? null : customer.getCustomerTier().getName(),
                customerRepository.countCompletedAppointments(customer.getId()),
                customerRepository.countUpcomingAppointments(customer.getId()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
