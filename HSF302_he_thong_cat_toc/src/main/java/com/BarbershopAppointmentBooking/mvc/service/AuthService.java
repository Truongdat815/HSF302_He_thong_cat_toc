package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.AccountDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.RegisterRequest;

public interface AuthService {

    /** F01: tạo account và customer trong một transaction. Ném AuthException nếu dữ liệu không hợp lệ. */
    AccountDto registerCustomer(RegisterRequest request);

    /** Suy role từ bảng hồ sơ, ưu tiên ADMIN, BARBER rồi CUSTOMER. Trả null nếu account không có hồ sơ nào. */
    String resolveRole(Long accountId);
}
