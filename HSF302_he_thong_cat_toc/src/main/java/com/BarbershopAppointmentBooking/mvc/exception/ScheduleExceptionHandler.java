package com.BarbershopAppointmentBooking.mvc.exception;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import java.util.Map;

@RestControllerAdvice(basePackages="com.BarbershopAppointmentBooking.mvc.controller")
public class ScheduleExceptionHandler {
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<?> uploadTooLarge(Exception ex) {
        return ResponseEntity.status(413).body(Map.of("message","Ảnh không được vượt quá 5 MB."));
    }
    @ExceptionHandler(ScheduleException.class)
    public ResponseEntity<?> business(ScheduleException ex) {
        return ResponseEntity.status(ex.getAffectedDetailIds().isEmpty() ? 400 : 409)
                .body(Map.of("message",ex.getMessage(),"affectedDetailIds",ex.getAffectedDetailIds()));
    }
    @ExceptionHandler({IllegalArgumentException.class,java.time.DateTimeException.class,MethodArgumentNotValidException.class,HttpMessageNotReadableException.class})
    public ResponseEntity<?> invalid(Exception ex) {
        return ResponseEntity.badRequest().body(Map.of("message","Dữ liệu không hợp lệ. Kiểm tra các trường bắt buộc, ngày và giờ."));
    }
    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<?> access(org.springframework.web.server.ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message",ex.getReason()==null ? "Không thể thực hiện yêu cầu." : ex.getReason()));
    }
}
