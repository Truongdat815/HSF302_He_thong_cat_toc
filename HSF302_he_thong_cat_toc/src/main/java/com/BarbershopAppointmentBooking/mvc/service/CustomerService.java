package com.BarbershopAppointmentBooking.mvc.service;

import java.util.Optional;

public interface CustomerService {

    /** Tìm ID khách theo số điện thoại (chấp nhận dạng có khoảng trắng hoặc +84). */
    Optional<Long> findCustomerIdByPhone(String rawPhone);
}
