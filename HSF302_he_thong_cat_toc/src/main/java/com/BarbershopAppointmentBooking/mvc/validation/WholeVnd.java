package com.BarbershopAppointmentBooking.mvc.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Số tiền VNĐ phải là số nguyên. 150000 và 150000.00 (giá trị đọc từ cột NUMERIC(14,2)) đều hợp lệ;
 * 150000.5 bị từ chối. Giá trị null do @NotNull kiểm tra riêng.
 */
@Documented
@Constraint(validatedBy = WholeVndValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface WholeVnd {
    String message() default "Số tiền phải là số nguyên VNĐ, không có số lẻ.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
