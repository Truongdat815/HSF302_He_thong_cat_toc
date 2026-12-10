package com.BarbershopAppointmentBooking.mvc.utils;

import java.util.regex.Pattern;

/** Chuẩn hóa số điện thoại Việt Nam để đăng ký, đăng nhập và tìm khách dùng cùng một dạng. */
public final class PhoneNumbers {

    private static final Pattern VALID = Pattern.compile("^0\\d{9}$");

    private PhoneNumbers() {
    }

    /** Bỏ khoảng trắng, dấu chấm, gạch ngang; đổi +84/84 ở đầu thành 0. Trả null nếu rỗng. */
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String digits = raw.replaceAll("[\\s.\\-()]", "");
        if (digits.isEmpty()) {
            return null;
        }
        if (digits.startsWith("+84")) {
            digits = "0" + digits.substring(3);
        } else if (digits.startsWith("84") && digits.length() == 11) {
            digits = "0" + digits.substring(2);
        }
        return digits;
    }

    public static boolean isValid(String normalized) {
        return normalized != null && VALID.matcher(normalized).matches();
    }
}
