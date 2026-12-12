package com.BarbershopAppointmentBooking.mvc.security;

/** Ba role suy từ bảng hồ sơ admin / barber / customer, kèm trang mặc định sau đăng nhập. */
public final class Roles {

    public static final String ADMIN = "ADMIN";
    public static final String BARBER = "BARBER";
    public static final String CUSTOMER = "CUSTOMER";

    private Roles() {
    }

    public static String homePath(String role) {
        if (ADMIN.equals(role)) {
            return "/admin/dashboard";
        }
        if (BARBER.equals(role)) {
            return "/barber/dashboard";
        }
        if (CUSTOMER.equals(role)) {
            return "/customer/dashboard";
        }
        return "/customer/home";
    }
}
