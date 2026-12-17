package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.AdminCustomerCreateRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.AdminCustomerUpdateRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.CustomerTierRequest;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminCustomerViews;

import java.util.List;

/** F31: Admin quản lý khách hàng và hạng khách. Lỗi nghiệp vụ ném CustomerManagementException. */
public interface AdminCustomerService {

    int PAGE_SIZE = 5;

    /**
     * Thêm khách tại quầy: tạo account ACTIVE (mật khẩu băm BCrypt) và hồ sơ customer trong một transaction.
     * SĐT phải hợp lệ và chưa có tài khoản. Trả về id khách vừa tạo.
     */
    Long createCustomer(AdminCustomerCreateRequest request);

    void updateCustomer(Long customerId, AdminCustomerUpdateRequest request);

    AdminCustomerViews.CustomerPage searchCustomers(String query, Long tierId, String status, int page);

    List<AdminCustomerViews.Tier> getTiers();

    /** tierId null nghĩa là bỏ hạng. Chỉ gán được hạng đang dùng. */
    void assignTier(Long customerId, Long tierId);

    /**
     * Khóa (INACTIVE) hoặc mở khóa (ACTIVE) tài khoản khách; khách bị khóa không đăng nhập được.
     * Khi khóa mà khách còn lịch hẹn chưa xử lý (PENDING/CONFIRMED): nếu cancelOpenAppointments=false thì ném
     * CustomerHasOpenAppointmentsException để Admin xác nhận; nếu true thì hủy các lịch đó với lý do "Tài khoản khách bị khóa".
     * Lịch đang phục vụ (IN_PROGRESS) thì không cho khóa. Trả về số lịch đã hủy.
     */
    int setCustomerActive(Long customerId, boolean active, boolean cancelOpenAppointments);

    AdminCustomerViews.Tier createTier(CustomerTierRequest request);

    AdminCustomerViews.Tier updateTier(Long tierId, CustomerTierRequest request);

    /** Ngừng dùng hạng: khách đang giữ hạng vẫn giữ, nhưng không gán mới được. */
    void setTierActive(Long tierId, boolean active);
}
