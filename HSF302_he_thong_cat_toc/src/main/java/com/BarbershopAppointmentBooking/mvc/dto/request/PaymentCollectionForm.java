package com.BarbershopAppointmentBooking.mvc.dto.request;

import com.BarbershopAppointmentBooking.mvc.validation.WholeVnd;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Getter
@Setter
public class PaymentCollectionForm {
    @NotNull(message = "Vui lòng chọn lịch hẹn.")
    private Long appointmentId;

    @NotNull(message = "Vui lòng nhập số tiền thanh toán.")
    @DecimalMin(value = "1", message = "Số tiền thanh toán phải lớn hơn 0.")
    @Digits(integer = 12, fraction = 2, message = "Số tiền tối đa 12 chữ số.")
    @WholeVnd(message = "Số tiền phải là số nguyên VNĐ, không có số lẻ.")
    private BigDecimal amount;

    @NotBlank(message = "Vui lòng chọn phương thức thanh toán.")
    private String method;

    @Size(max = 100, message = "Mã giao dịch tối đa 100 ký tự.")
    private String transactionReference;

    @NotBlank(message = "Thiếu khóa chống trùng lặp giao dịch.")
    @Size(max = 100, message = "Khóa idempotency tối đa 100 ký tự.")
    private String idempotencyKey;

    private String returnUrl;

    private List<PaymentAllocationLineForm> allocations = new ArrayList<>();

    public void setMethod(String method) {
        this.method = method == null ? null : method.strip().toUpperCase(Locale.ROOT);
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference == null || transactionReference.isBlank()
                ? null
                : transactionReference.strip();
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey == null ? null : idempotencyKey.strip();
    }

    public void setReturnUrl(String returnUrl) {
        this.returnUrl = returnUrl == null || returnUrl.isBlank() ? null : returnUrl.strip();
    }

    public void setAllocations(List<PaymentAllocationLineForm> allocations) {
        this.allocations = allocations == null ? new ArrayList<>() : allocations;
    }
}
