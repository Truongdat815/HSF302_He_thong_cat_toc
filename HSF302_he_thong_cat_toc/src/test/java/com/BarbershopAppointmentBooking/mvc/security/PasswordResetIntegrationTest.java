package com.BarbershopAppointmentBooking.mvc.security;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.PasswordResetToken;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PasswordResetTokenRepository;
import com.BarbershopAppointmentBooking.mvc.service.PasswordResetNotifier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** F03 quên mật khẩu (TV1). Gửi mail được giả lập; H2, không đụng Supabase. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:password-reset-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop",
        "app.base-url=https://shop.example.com"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class PasswordResetIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired CustomerRepository customers;
    @Autowired PasswordResetTokenRepository tokens;
    @Autowired PasswordEncoder encoder;
    @MockitoBean PasswordResetNotifier notifier;

    @Test
    void pagesArePublicAndLoginLinksToForgotPassword() throws Exception {
        mvc.perform(get("/forgot-password")).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("name=\"phoneNumber\"")));
        mvc.perform(get("/reset-password").param("token", "khong-hop-le")).andExpect(status().isOk())
                .andExpect(content().string(containsString("đã hết hạn hoặc đã được dùng")))
                .andExpect(content().string(not(containsString("name=\"password\""))));
        mvc.perform(get("/login")).andExpect(content().string(containsString("href=\"/forgot-password\"")));
    }

    @Test
    void requestSendsLinkFromConfiguredBaseUrlAndStoresOnlyHash() throws Exception {
        Account account = customer("0941000001", "an@example.com", "ACTIVE");
        mvc.perform(post("/forgot-password").with(csrf()).header("Host", "evil.example.com").param("phoneNumber", "+84 941 000 001"))
                .andExpect(redirectedUrl("/forgot-password?sent"));

        String link = capturedLink("an@example.com");
        assertTrue(link.startsWith("https://shop.example.com/reset-password?token="), link);
        String rawToken = link.substring(link.indexOf("token=") + 6);
        List<PasswordResetToken> saved = tokens.findAll();
        assertEquals(1, saved.size());
        assertNotEquals(rawToken, saved.getFirst().getTokenHash());
        assertEquals(account.getId(), saved.getFirst().getAccount().getId());
        assertTrue(saved.getFirst().getExpiresAt().isAfter(OffsetDateTime.now().plusMinutes(14)));
        assertTrue(saved.getFirst().getExpiresAt().isBefore(OffsetDateTime.now().plusMinutes(16)));
    }

    @Test
    void unknownPhoneLockedAccountAndMissingEmailGetTheSameAnswerButNoMail() throws Exception {
        customer("0941000002", "khoa@example.com", "INACTIVE");
        customer("0941000003", null, "ACTIVE");
        for (String phone : List.of("0999999999", "0941000002", "0941000003", "abc")) {
            mvc.perform(post("/forgot-password").with(csrf()).param("phoneNumber", phone))
                    .andExpect(redirectedUrl("/forgot-password?sent"));
        }
        verify(notifier, never()).sendResetLink(any(), any(), any(), anyInt());
        assertTrue(tokens.findAll().isEmpty());
    }

    @Test
    void secondRequestWithinCooldownDoesNotSendAgain() throws Exception {
        customer("0941000004", "binh@example.com", "ACTIVE");
        mvc.perform(post("/forgot-password").with(csrf()).param("phoneNumber", "0941000004"));
        mvc.perform(post("/forgot-password").with(csrf()).param("phoneNumber", "0941000004"));
        verify(notifier, times(1)).sendResetLink(eq("binh@example.com"), any(), any(), eq(15));
    }

    @Test
    void resetChangesPasswordOnceAndOldPasswordStopsWorking() throws Exception {
        customer("0941000005", "cuong@example.com", "ACTIVE");
        mvc.perform(post("/forgot-password").with(csrf()).param("phoneNumber", "0941000005"));
        String token = capturedLink("cuong@example.com").replaceFirst(".*token=", "");

        mvc.perform(get("/reset-password").param("token", token))
                .andExpect(content().string(containsString("name=\"password\"")));
        mvc.perform(post("/reset-password").with(csrf()).param("token", token)
                        .param("password", "moi12345").param("confirmPassword", "khac12345"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mật khẩu nhập lại không khớp.")));
        mvc.perform(post("/reset-password").with(csrf()).param("token", token)
                        .param("password", "moi12345").param("confirmPassword", "moi12345"))
                .andExpect(redirectedUrl("/login?reset"));

        Account account = accounts.findByPhone("0941000005").orElseThrow();
        assertTrue(encoder.matches("moi12345", account.getPasswordHash()));
        assertNotNull(tokens.findAll().getFirst().getUsedAt());

        mvc.perform(post("/reset-password").with(csrf()).param("token", token)
                        .param("password", "lan2abcd").param("confirmPassword", "lan2abcd"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("đã hết hạn hoặc đã được dùng")));
        assertTrue(encoder.matches("moi12345", accounts.findByPhone("0941000005").orElseThrow().getPasswordHash()));

        mvc.perform(formLogin("/login").user("phoneNumber", "0941000005").password("password", "secret1"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").user("phoneNumber", "0941000005").password("password", "moi12345"))
                .andExpect(redirectedUrl("/customer/dashboard"));
    }

    @Test
    void expiredTokenIsRejectedAndCsrfIsRequired() throws Exception {
        customer("0941000006", "dung@example.com", "ACTIVE");
        mvc.perform(post("/forgot-password").with(csrf()).param("phoneNumber", "0941000006"));
        String token = capturedLink("dung@example.com").replaceFirst(".*token=", "");
        PasswordResetToken saved = tokens.findAll().getFirst();
        saved.setExpiresAt(OffsetDateTime.now().minusMinutes(1));
        tokens.saveAndFlush(saved);

        mvc.perform(post("/reset-password").with(csrf()).param("token", token)
                        .param("password", "moi12345").param("confirmPassword", "moi12345"))
                .andExpect(content().string(containsString("đã hết hạn hoặc đã được dùng")));
        mvc.perform(post("/reset-password").param("token", token)
                        .param("password", "moi12345").param("confirmPassword", "moi12345"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/forgot-password").param("phoneNumber", "0941000006")).andExpect(status().isForbidden());
    }

    private String capturedLink(String email) {
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(notifier).sendResetLink(eq(email), any(), link.capture(), eq(15));
        return link.getValue();
    }

    private Account customer(String phone, String email, String status) {
        Account account = new Account();
        account.setPhone(phone);
        account.setEmail(email);
        account.setPasswordHash(encoder.encode("secret1"));
        account.setFullName("Khách " + phone);
        account.setStatus(status);
        account.setCreatedAt(OffsetDateTime.now());
        account.setUpdatedAt(OffsetDateTime.now());
        account = accounts.saveAndFlush(account);
        Customer customer = new Customer();
        customer.setAccount(account);
        customer.setCreatedAt(OffsetDateTime.now());
        customer.setUpdatedAt(OffsetDateTime.now());
        customers.saveAndFlush(customer);
        return account;
    }
}
