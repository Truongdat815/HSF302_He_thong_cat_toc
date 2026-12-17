package com.BarbershopAppointmentBooking.mvc.utils;

import com.BarbershopAppointmentBooking.mvc.exception.BookingException;

public final class BookingMessages {
    private BookingMessages() {
    }

    public static String localize(BookingException ex) {
        if (ex == null || ex.getCode() == null) {
            return ex != null ? ex.getMessage() : "Không thể hoàn tất thao tác đặt lịch.";
        }
        return switch (ex.getCode()) {
            case "SERVICES_REQUIRED" -> "Vui lòng chọn ít nhất một dịch vụ.";
            case "TIME_REQUIRED" -> "Vui lòng chọn ngày và khung giờ hẹn trước khi xác nhận.";
            case "STAGES_REQUIRED" -> "Vui lòng chọn và cấu hình ít nhất một công đoạn dịch vụ.";
            case "INVALID_STAGE" -> "Mỗi công đoạn cần đầy đủ dịch vụ, công đoạn, ngày hẹn và giờ bắt đầu.";
            case "COMBO_SINGLE_BARBER_REQUIRED" -> "Mỗi gói Combo chỉ do một thợ duy nhất đảm nhiệm toàn bộ các công đoạn.";
            case "SERVICE_NOT_FOUND" -> "Không tìm thấy dịch vụ đã chọn.";
            case "SERVICE_INACTIVE" -> "Dịch vụ đã chọn hiện tạm ngưng phục vụ.";
            case "NO_SERVICE_STAGE" -> "Dịch vụ đã chọn chưa được cấu hình công đoạn thực hiện.";
            case "BRANCH_NOT_FOUND" -> "Không tìm thấy chi nhánh hoạt động phù hợp.";
            case "BRANCH_MISMATCH" -> "Dịch vụ hoặc thợ không thuộc chi nhánh đã chọn.";
            case "BARBER_NOT_FOUND" -> "Không tìm thấy thợ cắt tóc đã chọn.";
            case "BARBER_UNAVAILABLE" -> "Thợ cắt tóc đã chọn hiện không khả dụng cho dịch vụ hoặc chi nhánh này.";
            case "NO_BARBER" -> "Hiện chưa có thợ phù hợp khả dụng tại chi nhánh này.";
            case "MISSING_REQUIRED_STAGE" -> "Vui lòng giữ đầy đủ các công đoạn bắt buộc của dịch vụ.";
            case "MIN_GAP_VIOLATION" -> "Khoảng cách giữa các công đoạn chưa đáp ứng thời gian tối thiểu theo quy định.";
            case "PAST_TIME" -> "Không thể đặt hoặc đổi sang khung giờ đã qua. Vui lòng chọn khung giờ khác.";
            case "BOOKING_WINDOW_EXCEEDED" -> "Chỉ có thể đặt lịch trước tối đa 14 ngày.";
            case "CONTACT_NAME_REQUIRED" -> "Vui lòng nhập họ và tên khách hàng.";
            case "CONTACT_PHONE_REQUIRED" -> "Vui lòng nhập số điện thoại liên hệ.";
            case "POLICY_REQUIRED" -> "Vui lòng đồng ý với chính sách hủy/dời lịch trước khi xác nhận.";
            case "CUSTOMER_REQUIRED", "CUSTOMER_NOT_FOUND" -> "Vui lòng đăng nhập bằng tài khoản khách hàng hợp lệ.";
            case "INVALID_RESCHEDULE" -> "Vui lòng chọn lịch hẹn, ngày mới và giờ mới hợp lệ.";
            case "SCHEDULE_NOT_FOUND", "DETAIL_NOT_FOUND", "APPOINTMENT_NOT_FOUND" -> "Không tìm thấy lịch hẹn hoặc lịch trình yêu cầu.";
            case "SCHEDULE_IMMUTABLE" -> "Chỉ có thể đổi giờ đối với lịch hẹn đang chờ hoặc đã xác nhận.";
            case "WORK_IN_PROGRESS" -> "Lịch hẹn đang được phục vụ, không thể hủy. Vui lòng liên hệ quản lý.";
            case "ALREADY_CANCELLED" -> "Lịch hẹn này đã được hủy trước đó.";
            case "NOTICE_WINDOW_VIOLATION" -> "Đã quá thời hạn cho phép hủy hoặc dời lịch trước giờ hẹn.";
            case "REASON_REQUIRED" -> "Quản trị viên bắt buộc nhập lý do khi hủy lịch hẹn.";
            case "FORBIDDEN" -> "Bạn không có quyền thực hiện thao tác trên lịch hẹn này.";
            case "INVALID_DEPOSIT_HOLD" -> "Số tiền giữ chỗ cọc trước không hợp lệ.";
            case "INVALID_REQUEST", "INVALID_CANCEL" -> "Thông tin yêu cầu không hợp lệ.";
            default -> ex.getMessage();
        };
    }
}
