package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class BadgeRuleForm {
    @NotBlank(message = "Vui lòng nhập tên danh hiệu.")
    @Size(max = 100, message = "Tên danh hiệu tối đa 100 ký tự.")
    private String name;

    @Size(max = 2048, message = "Đường dẫn biểu tượng tối đa 2048 ký tự.")
    private String iconUrl;

    @NotNull(message = "Vui lòng nhập số đánh giá tối thiểu.")
    @Min(value = 1, message = "Số đánh giá tối thiểu phải từ 1 trở lên.")
    private Integer minimumReviewCount;

    @NotNull(message = "Vui lòng nhập điểm trung bình tối thiểu.")
    @DecimalMin(value = "1.00", message = "Điểm trung bình tối thiểu phải từ 1.00 đến 5.00.")
    @DecimalMax(value = "5.00", message = "Điểm trung bình tối thiểu phải từ 1.00 đến 5.00.")
    @Digits(integer = 1, fraction = 2, message = "Điểm trung bình tối thiểu tối đa 2 chữ số thập phân.")
    private BigDecimal minimumAverageRating;

    @NotNull(message = "Vui lòng nhập thứ hạng.")
    @Min(value = 1, message = "Thứ hạng phải từ 1 trở lên.")
    private Integer rankOrder;

    private String status = "INACTIVE";

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }

    public void setIconUrl(String iconUrl) {
        this.iconUrl = iconUrl == null ? null : iconUrl.strip();
    }

    public void setStatus(String status) {
        this.status = status == null ? null : status.strip();
    }
}
