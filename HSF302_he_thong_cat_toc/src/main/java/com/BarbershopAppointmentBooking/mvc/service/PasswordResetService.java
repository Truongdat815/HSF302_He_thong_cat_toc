package com.BarbershopAppointmentBooking.mvc.service;

/** F03: quên mật khẩu bằng token dùng một lần, gửi qua email. */
public interface PasswordResetService {

    /**
     * Tạo token và gửi link nếu SĐT thuộc tài khoản ACTIVE có email. Mọi trường hợp khác im lặng,
     * để người ngoài không dò được SĐT nào đã đăng ký.
     */
    void requestReset(String rawPhone);

    /** Token còn hạn và chưa dùng. */
    boolean isTokenUsable(String rawToken);

    /** Đổi mật khẩu và đánh dấu token đã dùng. Ném AuthException("token", ...) nếu token hết hạn/đã dùng/sai. */
    void resetPassword(String rawToken, String newPassword);

    int getExpiryMinutes();
}
