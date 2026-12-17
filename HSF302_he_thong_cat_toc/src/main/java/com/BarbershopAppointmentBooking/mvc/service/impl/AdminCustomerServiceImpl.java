package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.request.AdminCustomerCreateRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.AdminCustomerUpdateRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.CustomerTierRequest;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminCustomerViews;
import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerMetricsDto;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.CustomerTier;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.exception.CustomerHasOpenAppointmentsException;
import com.BarbershopAppointmentBooking.mvc.exception.CustomerManagementException;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerTierRepository;
import com.BarbershopAppointmentBooking.mvc.service.AdminCustomerService;
import com.BarbershopAppointmentBooking.mvc.service.CustomerMetricsService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminCustomerServiceImpl implements AdminCustomerService {

    private static final String ACTIVE = "ACTIVE";
    private static final String INACTIVE = "INACTIVE";
    /** Lịch chưa xử lý xong: chặn khóa tài khoản cho đến khi Admin xác nhận hủy. */
    private static final java.util.Set<String> OPEN_STATUSES = java.util.Set.of("PENDING", "CONFIRMED", "IN_PROGRESS");
    private static final String LOCK_CANCEL_REASON = "Tài khoản khách bị khóa";
    private static final String DUPLICATE_PHONE = "Số điện thoại này đã có tài khoản. Hãy tìm khách trong danh sách.";

    private final CustomerRepository customerRepository;
    private final CustomerTierRepository tierRepository;
    private final CustomerMetricsService customerMetricsService;
    private final AccountRepository accountRepository;
    private final BarberRepository barberRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppointmentRepository appointmentRepository;
    private final BookingService bookingService;

    @Override
    @Transactional
    public Long createCustomer(AdminCustomerCreateRequest request) {
        String phone = PhoneNumbers.normalize(request.getPhoneNumber());
        if (!PhoneNumbers.isValid(phone)) {
            throw new CustomerManagementException("Số điện thoại phải gồm 10 chữ số, bắt đầu bằng 0.");
        }
        if (accountRepository.existsByPhone(phone)) {
            throw new CustomerManagementException(DUPLICATE_PHONE);
        }
        CustomerTier tier = null;
        if (request.getTierId() != null) {
            tier = tierRepository.findById(request.getTierId())
                    .orElseThrow(() -> new CustomerManagementException("Không tìm thấy hạng đã chọn."));
            if (!ACTIVE.equalsIgnoreCase(tier.getStatus())) {
                throw new CustomerManagementException("Hạng \"" + tier.getName() + "\" đã ngừng dùng, không gán được.");
            }
        }

        OffsetDateTime now = OffsetDateTime.now();
        Account account = new Account();
        account.setPhone(phone);
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        account.setFullName(request.getFullName().trim());
        String email = request.getEmail() == null ? "" : request.getEmail().trim();
        account.setEmail(email.isEmpty() ? null : email.toLowerCase(Locale.ROOT));
        account.setStatus(ACTIVE);
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        try {
            account = accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException ex) {
            // Hai thao tác tạo cùng SĐT cùng lúc: ràng buộc unique ở DB chặn thao tác thứ hai.
            throw new CustomerManagementException(DUPLICATE_PHONE);
        }

        Customer customer = new Customer();
        customer.setAccount(account);
        customer.setCustomerTier(tier);
        customer.setCreatedAt(now);
        customer.setUpdatedAt(now);
        return customerRepository.save(customer).getId();
    }

    @Override
    @Transactional
    public void updateCustomer(Long customerId, AdminCustomerUpdateRequest request) {
        Customer customer = loadCustomer(customerId);
        Account account = customer.getAccount();
        String phone = PhoneNumbers.normalize(request.getPhoneNumber());
        if (!PhoneNumbers.isValid(phone)) {
            throw new CustomerManagementException("Số điện thoại phải gồm 10 chữ số, bắt đầu bằng 0.");
        }
        if (accountRepository.existsByPhoneAndIdNot(phone, account.getId())) {
            throw new CustomerManagementException(DUPLICATE_PHONE);
        }
        CustomerTier tier = null;
        if (request.getTierId() != null) {
            tier = tierRepository.findById(request.getTierId())
                    .orElseThrow(() -> new CustomerManagementException("Không tìm thấy hạng đã chọn."));
            boolean keepingExisting = customer.getCustomerTier() != null
                    && customer.getCustomerTier().getId().equals(tier.getId());
            if (!keepingExisting && !ACTIVE.equalsIgnoreCase(tier.getStatus())) {
                throw new CustomerManagementException("Hạng \"" + tier.getName() + "\" đã ngừng dùng, không gán được.");
            }
        }
        Barber favoriteBarber = null;
        if (request.getFavoriteBarberId() != null) {
            favoriteBarber = barberRepository.findById(request.getFavoriteBarberId())
                    .orElseThrow(() -> new CustomerManagementException("Không tìm thấy thợ cắt tóc đã chọn."));
            boolean keepingExisting = customer.getFavoriteBarber() != null
                    && customer.getFavoriteBarber().getId().equals(favoriteBarber.getId());
            if (!keepingExisting && !ACTIVE.equalsIgnoreCase(favoriteBarber.getStatus())) {
                throw new CustomerManagementException("Thợ đã chọn không còn hoạt động.");
            }
        }
        OffsetDateTime now = OffsetDateTime.now();
        account.setFullName(request.getFullName().trim());
        account.setPhone(phone);
        String email = request.getEmail() == null ? "" : request.getEmail().trim();
        account.setEmail(email.isEmpty() ? null : email.toLowerCase(Locale.ROOT));
        account.setUpdatedAt(now);
        try {
            accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException ex) {
            throw new CustomerManagementException(DUPLICATE_PHONE);
        }
        customer.setCustomerTier(tier);
        customer.setFavoriteBarber(favoriteBarber);
        customer.setUpdatedAt(now);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminCustomerViews.CustomerPage searchCustomers(String query, Long tierId, String status, int page) {
        String trimmed = query == null ? "" : query.trim();
        String keyword = null;
        if (!trimmed.isEmpty()) {
            String phone = PhoneNumbers.normalize(trimmed);
            boolean looksLikePhone = phone != null && phone.matches("\\d+");
            keyword = "%" + (looksLikePhone ? phone : trimmed.toLowerCase(Locale.ROOT)) + "%";
        }
        String normalizedStatus = normalizeStatus(status);
        int safePage = Math.max(page, 0);

        Page<Customer> result = customerRepository.searchForAdmin(keyword, tierId, normalizedStatus,
                PageRequest.of(safePage, PAGE_SIZE));
        List<Long> ids = result.getContent().stream().map(Customer::getId).toList();
        Map<Long, CustomerMetricsDto> metrics = ids.isEmpty() ? Map.of()
                : customerMetricsService.getVisitAndSpendForCustomers(ids);

        List<AdminCustomerViews.Row> rows = result.getContent().stream()
                .map(customer -> toRow(customer, metrics.get(customer.getId())))
                .toList();
        return new AdminCustomerViews.CustomerPage(rows, safePage, result.getTotalPages(), result.getTotalElements(),
                trimmed, tierId, normalizedStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminCustomerViews.Tier> getTiers() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : tierRepository.countCustomersByTier()) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return tierRepository.findAllForAdmin().stream()
                .map(tier -> toTier(tier, counts.getOrDefault(tier.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional
    public void assignTier(Long customerId, Long tierId) {
        Customer customer = loadCustomer(customerId);
        CustomerTier tier = null;
        if (tierId != null) {
            tier = tierRepository.findById(tierId)
                    .orElseThrow(() -> new CustomerManagementException("Không tìm thấy hạng đã chọn."));
            if (!ACTIVE.equalsIgnoreCase(tier.getStatus())) {
                throw new CustomerManagementException("Hạng \"" + tier.getName() + "\" đã ngừng dùng, không gán được.");
            }
        }
        customer.setCustomerTier(tier);
        customer.setUpdatedAt(OffsetDateTime.now());
    }

    @Override
    @Transactional
    public int setCustomerActive(Long customerId, boolean active, boolean cancelOpenAppointments) {
        Account account = loadCustomer(customerId).getAccount();
        int cancelled = 0;
        if (!active) {
            List<Appointment> open = appointmentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                    .filter(a -> OPEN_STATUSES.contains(a.getStatus()))
                    .toList();
            List<String> inProgress = open.stream().filter(a -> "IN_PROGRESS".equals(a.getStatus()))
                    .map(Appointment::getAppointmentCode).toList();
            if (!inProgress.isEmpty()) {
                throw new CustomerManagementException("Khách đang được phục vụ (" + String.join(", ", inProgress)
                        + "). Hãy chờ hoàn thành lịch này rồi mới khóa tài khoản.");
            }
            if (!open.isEmpty() && !cancelOpenAppointments) {
                throw new CustomerHasOpenAppointmentsException(open.stream().map(Appointment::getAppointmentCode).toList());
            }
            for (Appointment appointment : open) {
                try {
                    bookingService.cancelAppointment(CancelRequestDto.builder()
                            .appointmentId(appointment.getId())
                            .reason(LOCK_CANCEL_REASON)
                            .adminOverride(true)
                            .build(), null, true);
                    cancelled++;
                } catch (BookingException ex) {
                    throw new CustomerManagementException("Không hủy được lịch " + appointment.getAppointmentCode()
                            + ": " + ex.getMessage() + ". Tài khoản chưa bị khóa.");
                }
            }
        }
        account.setStatus(active ? ACTIVE : INACTIVE);
        account.setUpdatedAt(OffsetDateTime.now());
        return cancelled;
    }

    @Override
    @Transactional
    public AdminCustomerViews.Tier createTier(CustomerTierRequest request) {
        String name = request.getName().trim();
        if (tierRepository.existsByNameIgnoreCase(name)) {
            throw new CustomerManagementException("Đã có hạng tên \"" + name + "\".");
        }
        OffsetDateTime now = OffsetDateTime.now();
        CustomerTier tier = new CustomerTier();
        tier.setName(name);
        tier.setDescription(blankToNull(request.getDescription()));
        tier.setStatus(ACTIVE);
        tier.setCreatedAt(now);
        tier.setUpdatedAt(now);
        return toTier(tierRepository.save(tier), 0);
    }

    @Override
    @Transactional
    public AdminCustomerViews.Tier updateTier(Long tierId, CustomerTierRequest request) {
        CustomerTier tier = loadTier(tierId);
        String name = request.getName().trim();
        if (tierRepository.existsByNameIgnoreCaseAndIdNot(name, tierId)) {
            throw new CustomerManagementException("Đã có hạng tên \"" + name + "\".");
        }
        tier.setName(name);
        tier.setDescription(blankToNull(request.getDescription()));
        tier.setUpdatedAt(OffsetDateTime.now());
        return toTier(tier, 0);
    }

    @Override
    @Transactional
    public void setTierActive(Long tierId, boolean active) {
        CustomerTier tier = loadTier(tierId);
        tier.setStatus(active ? ACTIVE : INACTIVE);
        tier.setUpdatedAt(OffsetDateTime.now());
    }

    private Customer loadCustomer(Long customerId) {
        return customerRepository.findProfileById(customerId)
                .orElseThrow(() -> new CustomerManagementException("Không tìm thấy khách hàng."));
    }

    private CustomerTier loadTier(Long tierId) {
        return tierRepository.findById(tierId)
                .orElseThrow(() -> new CustomerManagementException("Không tìm thấy hạng."));
    }

    private AdminCustomerViews.Row toRow(Customer customer, CustomerMetricsDto metrics) {
        Account account = customer.getAccount();
        CustomerTier tier = customer.getCustomerTier();
        return new AdminCustomerViews.Row(
                customer.getId(),
                account.getFullName(),
                account.getPhone(),
                account.getEmail(),
                customer.getFavoriteBarber() == null ? null : customer.getFavoriteBarber().getId(),
                customer.getFavoriteBarber() == null ? null : customer.getFavoriteBarber().getAccount().getFullName(),
                metrics == null ? 0 : metrics.visitCount(),
                metrics == null ? BigDecimal.ZERO : metrics.netSpend(),
                metrics == null ? null : metrics.lastVisitAt(),
                tier == null ? null : tier.getId(),
                tier == null ? null : tier.getName(),
                tier != null && ACTIVE.equalsIgnoreCase(tier.getStatus()),
                ACTIVE.equalsIgnoreCase(account.getStatus()));
    }

    private AdminCustomerViews.Tier toTier(CustomerTier tier, long customerCount) {
        return new AdminCustomerViews.Tier(tier.getId(), tier.getName(), tier.getDescription(),
                ACTIVE.equalsIgnoreCase(tier.getStatus()), customerCount);
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String upper = status.trim().toUpperCase(Locale.ROOT);
        return ACTIVE.equals(upper) || INACTIVE.equals(upper) ? upper : null;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
