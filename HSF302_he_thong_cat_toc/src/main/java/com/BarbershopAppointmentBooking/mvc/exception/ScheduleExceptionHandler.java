package com.BarbershopAppointmentBooking.mvc.exception;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice(basePackages = "com.BarbershopAppointmentBooking.mvc.controller")
public class ScheduleExceptionHandler {
    private ModelAndView error(int code, String message) {
        var view = new ModelAndView("request-error", "message", message);
        view.setStatus(HttpStatusCode.valueOf(code));
        return view;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView uploadTooLarge() {
        return error(413, "Ảnh không được vượt quá 5 MB.");
    }

    @ExceptionHandler(ScheduleException.class)
    public ModelAndView business(ScheduleException ex) {
        return error(ex.getAffectedDetailIds().isEmpty() ? 400 : 409, ex.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, java.time.DateTimeException.class, MethodArgumentNotValidException.class})
    public ModelAndView invalid() {
        return error(400, "Dữ liệu không hợp lệ. Kiểm tra các trường bắt buộc, ngày và giờ.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ModelAndView access(ResponseStatusException ex) {
        return error(ex.getStatusCode().value(), ex.getReason() == null ? "Không thể thực hiện yêu cầu." : ex.getReason());
    }
}
