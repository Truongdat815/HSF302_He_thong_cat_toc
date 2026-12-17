package com.BarbershopAppointmentBooking.mvc.exception;

import java.util.List;

/** Admin khóa khách khi khách còn lịch hẹn chưa xử lý: cần Admin xác nhận hủy các lịch đó trước. */
public class CustomerHasOpenAppointmentsException extends CustomerManagementException {

    private final List<String> appointmentCodes;

    public CustomerHasOpenAppointmentsException(List<String> appointmentCodes) {
        super("Khách còn " + appointmentCodes.size() + " lịch hẹn chưa xử lý (" + String.join(", ", appointmentCodes)
                + "). Hãy chọn khóa và hủy các lịch này, hoặc xử lý lịch trước khi khóa.");
        this.appointmentCodes = List.copyOf(appointmentCodes);
    }

    public List<String> getAppointmentCodes() {
        return appointmentCodes;
    }
}
