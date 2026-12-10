package com.BarbershopAppointmentBooking.mvc.security;

/** Tên khóa mà backend xác thực đặt vào session/request. Chỉ server ghi các giá trị này. */
public final class AuthSessionKeys {

    /** Long, chỉ có khi người đăng nhập là CUSTOMER. Controller đặt lịch của TV4 đọc khóa này. */
    public static final String LOGGED_IN_CUSTOMER_ID = "loggedInCustomerId";
    /** ADMIN / BARBER / CUSTOMER. */
    public static final String CURRENT_USER_ROLE = "currentUserRole";
    /** Họ tên hiển thị ở header; cập nhật khi khách sửa hồ sơ. */
    public static final String CURRENT_USER_NAME = "currentUserName";
    /** Long, account đang đăng nhập (mọi role). */
    public static final String CURRENT_ACCOUNT_ID = "currentAccountId";
    /** Request attribute kiểu Long mà controller của TV3 đọc qua @RequestAttribute. */
    public static final String AUTHENTICATED_ACCOUNT_ID = "authenticatedAccountId";

    private AuthSessionKeys() {
    }
}
