package com.BarbershopAppointmentBooking.mvc.exception;

import lombok.Getter;

/** Lỗi nghiệp vụ của đăng ký/đăng nhập, gắn với một trường trên form để hiển thị đúng chỗ. */
@Getter
public class AuthException extends RuntimeException {

    private final String field;

    public AuthException(String field, String message) {
        super(message);
        this.field = field;
    }
}
