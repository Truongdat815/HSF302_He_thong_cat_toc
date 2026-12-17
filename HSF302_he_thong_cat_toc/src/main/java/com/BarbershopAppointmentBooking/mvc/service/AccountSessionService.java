package com.BarbershopAppointmentBooking.mvc.service;

/** Quản lý session đang đăng nhập của một tài khoản (TV1). */
public interface AccountSessionService {

    /** Đánh dấu hết hạn mọi session của tài khoản; người dùng bị đăng xuất ở request kế tiếp. Trả về số session đã đánh dấu. */
    int expireSessions(Long accountId);
}
