package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ReviewForm {
    @NotNull(message = "Thiếu thông tin công đoạn lịch hẹn cần đánh giá.")
    private Long appointmentDetailId;

    @NotNull(message = "Vui lòng chọn số sao đánh giá.")
    @DecimalMin(value = "1.0", message = "Số sao đánh giá phải từ 1.0 đến 5.0.")
    @DecimalMax(value = "5.0", message = "Số sao đánh giá phải từ 1.0 đến 5.0.")
    @Digits(integer = 1, fraction = 1, message = "Số sao đánh giá chỉ hỗ trợ bước 0.5 từ 1.0 đến 5.0.")
    private BigDecimal rating;

    @Size(max = 2000, message = "Nội dung đánh giá tối đa 2000 ký tự.")
    private String comment;

    private String returnUrl;

    public void setComment(String comment) {
        this.comment = comment == null ? null : comment.strip();
    }

    public void setReturnUrl(String returnUrl) {
        this.returnUrl = returnUrl == null ? null : returnUrl.strip();
    }
}
