package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.service.PasswordResetNotifier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Gửi email qua SMTP cấu hình trong .env (Brevo, SendGrid, Gmail... đều được, chỉ đổi MAIL_*).
 * Chưa cấu hình MAIL_HOST thì ghi link ra log để vẫn thử được khi phát triển.
 */
@Slf4j
@Service
public class PasswordResetNotifierImpl implements PasswordResetNotifier {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String mailHost;
    private final String fromAddress;
    private final String fromName;

    public PasswordResetNotifierImpl(ObjectProvider<JavaMailSender> mailSender,
                                     @Value("${spring.mail.host:}") String mailHost,
                                     @Value("${app.mail.from:}") String fromAddress,
                                     @Value("${app.mail.from-name:4M1W Barbershop}") String fromName) {
        this.mailSender = mailSender;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
    }

    @Override
    public void sendResetLink(String email, String fullName, String resetLink, int expiryMinutes) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (mailHost == null || mailHost.isBlank() || sender == null) {
            log.warn("Chưa cấu hình MAIL_HOST nên không gửi email. Link đặt lại mật khẩu cho {}: {}", mask(email), resetLink);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        if (fromAddress != null && !fromAddress.isBlank()) {
            message.setFrom(fromName + " <" + fromAddress + ">");
        }
        message.setSubject("Đặt lại mật khẩu 4M1W Barbershop");
        message.setText("""
                Chào %s,

                Bạn (hoặc ai đó) vừa yêu cầu đặt lại mật khẩu tài khoản 4M1W Barbershop.
                Mở link sau để đặt mật khẩu mới (hiệu lực %d phút, chỉ dùng được một lần):

                %s

                Nếu bạn không yêu cầu, hãy bỏ qua email này. Mật khẩu hiện tại vẫn giữ nguyên.

                4M1W Barbershop
                """.formatted(fullName, expiryMinutes, resetLink));
        sender.send(message);
        log.info("Đã gửi email đặt lại mật khẩu tới {}", mask(email));
    }

    private static String mask(String email) {
        int at = email.indexOf('@');
        return at <= 1 ? "***" + email.substring(Math.max(at, 0)) : email.charAt(0) + "***" + email.substring(at);
    }
}
