package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.ChangePasswordRequest;
import com.BarbershopAppointmentBooking.mvc.dto.request.ProfileRequest;
import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerProfileViews;

import java.util.List;
import java.util.Optional;

public interface CustomerService {

    /** Tìm ID khách theo số điện thoại (chấp nhận dạng có khoảng trắng hoặc +84). */
    Optional<Long> findCustomerIdByPhone(String rawPhone);

    /** F04: hồ sơ của chính khách đang đăng nhập. */
    CustomerProfileViews.Profile getProfile(Long customerId);

    /** F04: các thợ ACTIVE để chọn làm thợ yêu thích. */
    List<CustomerProfileViews.BarberOption> getFavoriteBarberOptions();

    /** F04: cập nhật họ tên, email, thợ yêu thích, ghi chú tóc. Ném AuthException nếu dữ liệu không hợp lệ. */
    CustomerProfileViews.Profile updateProfile(Long customerId, ProfileRequest request);

    /** Form hồ sơ điền sẵn dữ liệu hiện tại. */
    ProfileRequest toProfileForm(CustomerProfileViews.Profile profile);

    /** Đổi mật khẩu cho khách đang đăng nhập sau khi xác thực mật khẩu hiện tại. */
    void changePassword(Long customerId, ChangePasswordRequest request);
}
