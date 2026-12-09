package com.BarbershopAppointmentBooking.mvc.utils;

import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class BarberImageValidation {
    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private BarberImageValidation() {}

    public static void validate(MultipartFile image) {
        if (image == null || image.isEmpty()) throw new ScheduleException("Vui lòng chọn ảnh.");
        if (image.getSize() > MAX_BYTES) throw new ScheduleException("Ảnh không được vượt quá 5 MB.");
        try (var stream=image.getInputStream()) {
            byte[] signature=stream.readNBytes(12);
            String mime=image.getContentType();
            boolean jpeg=signature.length>=3 && (signature[0]&255)==255 && (signature[1]&255)==216 && (signature[2]&255)==255;
            boolean png=signature.length>=8 && (signature[0]&255)==137 && signature[1]==80 && signature[2]==78
                    && signature[3]==71 && signature[4]==13 && signature[5]==10 && signature[6]==26 && signature[7]==10;
            boolean webp=signature.length==12 && new String(signature,0,4,StandardCharsets.US_ASCII).equals("RIFF")
                    && new String(signature,8,4,StandardCharsets.US_ASCII).equals("WEBP");
            if (!(jpeg && "image/jpeg".equals(mime) || png && "image/png".equals(mime) || webp && "image/webp".equals(mime)))
                throw new ScheduleException("Chỉ nhận ảnh JPG, PNG hoặc WebP có nội dung đúng định dạng.");
        } catch (IOException ex) {
            throw new ScheduleException("Không đọc được ảnh. Vui lòng chọn lại.");
        }
    }
}
