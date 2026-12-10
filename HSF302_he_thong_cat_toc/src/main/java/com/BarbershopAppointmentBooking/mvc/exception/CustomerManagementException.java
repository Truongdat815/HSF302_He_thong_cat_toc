package com.BarbershopAppointmentBooking.mvc.exception;

/** Lỗi nghiệp vụ khi Admin quản lý khách và hạng (F31); message hiển thị thẳng cho Admin. */
public class CustomerManagementException extends RuntimeException {

    public CustomerManagementException(String message) {
        super(message);
    }
}
