package com.BarbershopAppointmentBooking.mvc.service;

/** Gửi link đặt lại mật khẩu cho khách (F03). Tách riêng để đổi kênh gửi mà không sửa luồng. */
public interface PasswordResetNotifier {

    void sendResetLink(String email, String fullName, String resetLink, int expiryMinutes);
}
