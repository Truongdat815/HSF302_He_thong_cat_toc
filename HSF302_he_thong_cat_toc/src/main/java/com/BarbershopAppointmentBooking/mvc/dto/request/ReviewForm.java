package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewForm {
    @NotNull(message = "Thiếu thông tin công đoạn lịch hẹn cần đánh giá.")
    private Long appointmentDetailId;

    @NotNull(message = "Vui lòng chọn số sao đánh giá.")
    @Min(value = 1, message = "Số sao đánh giá phải từ 1 đến 5.")
    @Max(value = 5, message = "Số sao đánh giá phải từ 1 đến 5.")
    private Short rating;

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
