package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.PasswordResetToken;
import com.BarbershopAppointmentBooking.mvc.exception.AuthException;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PasswordResetTokenRepository;
import com.BarbershopAppointmentBooking.mvc.service.PasswordResetNotifier;
import com.BarbershopAppointmentBooking.mvc.service.PasswordResetService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final String INVALID_LINK = "Link đặt lại mật khẩu đã hết hạn hoặc đã được dùng. Vui lòng yêu cầu link mới.";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accountRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordResetNotifier notifier;
    private final PasswordEncoder passwordEncoder;
    private final String baseUrl;
    private final int expiryMinutes;
    private final int resendCooldownSeconds;

    public PasswordResetServiceImpl(AccountRepository accountRepository,
                                    PasswordResetTokenRepository tokenRepository,
                                    PasswordResetNotifier notifier,
                                    PasswordEncoder passwordEncoder,
                                    @Value("${app.base-url:http://localhost:8080}") String baseUrl,
                                    @Value("${app.password-reset.expiry-minutes:15}") int expiryMinutes,
                                    @Value("${app.password-reset.resend-cooldown-seconds:60}") int resendCooldownSeconds) {
        this.accountRepository = accountRepository;
        this.tokenRepository = tokenRepository;
        this.notifier = notifier;
        this.passwordEncoder = passwordEncoder;
        this.baseUrl = baseUrl;
        this.expiryMinutes = expiryMinutes;
        this.resendCooldownSeconds = resendCooldownSeconds;
    }

    @Override
    @Transactional
    public void requestReset(String rawPhone) {
        String phone = PhoneNumbers.normalize(rawPhone);
        // Người dùng luôn thấy cùng một thông báo; lý do bỏ qua chỉ ghi log để nhóm kiểm tra.
        if (!PhoneNumbers.isValid(phone)) {
            log.info("Bỏ qua yêu cầu đặt lại mật khẩu: SĐT không hợp lệ");
            return;
        }
        Account account = accountRepository.findByPhone(phone).orElse(null);
        if (account == null) {
            log.info("Bỏ qua yêu cầu đặt lại mật khẩu: không có tài khoản với SĐT này");
            return;
        }
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            log.info("Bỏ qua yêu cầu đặt lại mật khẩu: account {} không ACTIVE", account.getId());
            return;
        }
        if (account.getEmail() == null || account.getEmail().isBlank()) {
            log.info("Bỏ qua yêu cầu đặt lại mật khẩu: account {} chưa có email", account.getId());
            return;
        }
        OffsetDateTime now = OffsetDateTime.now();
        if (tokenRepository.existsByAccountIdAndCreatedAtAfter(account.getId(), now.minusSeconds(resendCooldownSeconds))) {
            log.info("Bỏ qua yêu cầu đặt lại mật khẩu: account {} vừa yêu cầu trong {} giây", account.getId(), resendCooldownSeconds);
            return;
        }

        tokenRepository.invalidateOpenTokens(account.getId(), now);
        String rawToken = newToken();
        PasswordResetToken token = new PasswordResetToken();
        token.setAccount(account);
        token.setTokenHash(hash(rawToken));
        token.setExpiresAt(now.plusMinutes(expiryMinutes));
        token.setCreatedAt(now);
        token.setUpdatedAt(now);
        tokenRepository.save(token);

        // Link dựng từ cấu hình APP_BASE_URL, không từ header Host của request, để không bị giả mạo link trong email.
        String link = UriComponentsBuilder.fromUriString(baseUrl).path("/reset-password")
                .queryParam("token", rawToken).build().toUriString();
        try {
            notifier.sendResetLink(account.getEmail(), account.getFullName(), link, expiryMinutes);
        } catch (RuntimeException ex) {
            // Không báo lỗi cho người dùng để không lộ SĐT nào có tài khoản; chỉ ghi log cho nhóm kiểm tra cấu hình mail.
            log.error("Gửi email đặt lại mật khẩu thất bại cho account {}: {}", account.getId(), ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isTokenUsable(String rawToken) {
        return findUsable(rawToken) != null;
    }

    @Override
    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        PasswordResetToken token = findUsable(rawToken);
        if (token == null) {
            throw new AuthException("token", INVALID_LINK);
        }
        OffsetDateTime now = OffsetDateTime.now();
        Account account = token.getAccount();
        account.setPasswordHash(passwordEncoder.encode(newPassword));
        account.setUpdatedAt(now);
        token.setUsedAt(now);
        token.setUpdatedAt(now);
        tokenRepository.invalidateOpenTokens(account.getId(), now);
    }

    @Override
    public int getExpiryMinutes() {
        return expiryMinutes;
    }

    private PasswordResetToken findUsable(String rawToken) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > 200) {
            return null;
        }
        return tokenRepository.findByTokenHash(hash(rawToken))
                .filter(token -> token.getUsedAt() == null)
                .filter(token -> token.getExpiresAt().isAfter(OffsetDateTime.now()))
                .filter(token -> "ACTIVE".equalsIgnoreCase(token.getAccount().getStatus()))
                .orElse(null);
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Chỉ lưu SHA-256 của token: ai đọc được DB cũng không dùng được link. */
    private static String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
