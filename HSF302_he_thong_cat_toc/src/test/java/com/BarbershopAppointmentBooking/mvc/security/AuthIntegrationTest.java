package com.BarbershopAppointmentBooking.mvc.security;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AdminRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** F01, F02 và phân quyền chung (TV1). Chạy trên H2 theo profile test, không đụng Supabase. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:auth-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AuthIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired CustomerRepository customers;
    @Autowired AdminRepository admins;
    @Autowired PasswordEncoder encoder;
    @Autowired BookingService bookingService;

    @Test
    void loginAndRegisterPagesRenderWithoutDemoData() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(not(containsString("demo-mock.js"))))
                .andExpect(content().string(not(containsString("data-demo-login"))))
                .andExpect(content().string(not(containsString("value=\"123456\""))));
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-auth-mode=\"register\"")))
                .andExpect(content().string(containsString("href=\"/forgot-password\"")));
    }

    @Test
    void registerCreatesAccountAndCustomerWithHashedPassword() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "  Nguyễn Văn A ")
                        .param("phoneNumber", "+84 901 111 222")
                        .param("email", "A@Example.com")
                        .param("password", "secret1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        Account account = accounts.findByPhone("0901111222").orElseThrow();
        assertEquals("Nguyễn Văn A", account.getFullName());
        assertEquals("a@example.com", account.getEmail());
        assertEquals("ACTIVE", account.getStatus());
        assertNotEquals("secret1", account.getPasswordHash());
        assertTrue(encoder.matches("secret1", account.getPasswordHash()));
        assertTrue(customers.existsById(account.getId()));
    }

    @Test
    void registerRejectsDuplicatePhoneInAnyFormatAndInvalidInput() throws Exception {
        customer("0902222333", "secret1", "ACTIVE");
        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "Người trùng").param("phoneNumber", "090 222 2333").param("email", "trung@example.com").param("password", "secret1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Số điện thoại này đã được đăng ký.")));
        assertEquals(1, accounts.findAll().stream().filter(a -> a.getPhone().equals("0902222333")).count());

        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "B").param("phoneNumber", "12345").param("password", "123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mật khẩu cần từ 6 đến 72 ký tự.")))
                .andExpect(content().string(containsString("Họ và tên cần từ 2 đến 150 ký tự.")))
                .andExpect(content().string(containsString("Vui lòng nhập email (dùng để lấy lại mật khẩu).")));
        assertFalse(accounts.existsByPhone("12345"));
    }

    @Test
    void registerWithoutCsrfIsRejected() throws Exception {
        mvc.perform(post("/register").param("fullName", "Khách").param("phoneNumber", "0903333444").param("password", "secret1"))
                .andExpect(status().isForbidden());
        assertFalse(accounts.existsByPhone("0903333444"));
    }

    @Test
    void customerLoginSetsSharedSessionKeysAndRedirectsByRole() throws Exception {
        Account account = customer("0904444555", "secret1", "ACTIVE");
        MvcResult result = mvc.perform(formLogin("/login").user("phoneNumber", "+84904444555").password("password", "secret1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/dashboard"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession();
        assertEquals(account.getId(), session.getAttribute(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID));
        assertEquals(Roles.CUSTOMER, session.getAttribute(AuthSessionKeys.CURRENT_USER_ROLE));
    }

    @Test
    void adminLoginRedirectsToAdminAndHasNoCustomerId() throws Exception {
        Account account = account("0905555666", "secret1", "ACTIVE");
        Admin admin = new Admin();
        admin.setAccount(account);
        admin.setCreatedAt(OffsetDateTime.now());
        admin.setUpdatedAt(OffsetDateTime.now());
        admins.saveAndFlush(admin);

        MvcResult result = mvc.perform(formLogin("/login").user("phoneNumber", "0905555666").password("password", "secret1"))
                .andExpect(redirectedUrl("/admin/dashboard"))
                .andReturn();
        assertNull(result.getRequest().getSession().getAttribute(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID));
        assertEquals(Roles.ADMIN, result.getRequest().getSession().getAttribute(AuthSessionKeys.CURRENT_USER_ROLE));
    }

    @Test
    void wrongPasswordUnknownPhoneAndInactiveAccountShareOneError() throws Exception {
        customer("0906666777", "secret1", "ACTIVE");
        customer("0907777888", "secret1", "INACTIVE");
        mvc.perform(formLogin("/login").user("phoneNumber", "0906666777").password("password", "wrong12"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").user("phoneNumber", "0900000000").password("password", "secret1"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").user("phoneNumber", "0907777888").password("password", "secret1"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void protectedRoutesRequireTheRightRole() throws Exception {
        mvc.perform(get("/my-appointments"))
                .andExpect(status().is3xxRedirection()).andExpect(header().string("Location", containsString("/login")));
        mvc.perform(get("/admin/appointments"))
                .andExpect(status().is3xxRedirection()).andExpect(header().string("Location", containsString("/login")));
        mvc.perform(get("/booking/step4"))
                .andExpect(status().is3xxRedirection()).andExpect(header().string("Location", containsString("/login")));
        mvc.perform(get("/api/barber/profile")).andExpect(status().isUnauthorized());

        mvc.perform(get("/admin/appointments").with(user("c").roles(Roles.CUSTOMER))).andExpect(status().isForbidden());
        mvc.perform(get("/barber/dashboard").with(user("a").roles(Roles.ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/my-appointments").with(user("b").roles(Roles.BARBER))).andExpect(status().isForbidden());
    }

    @Test
    void logoutRequiresPostAndEndsSession() throws Exception {
        mvc.perform(post("/logout").with(csrf()).with(user("c").roles(Roles.CUSTOMER)))
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void bookingServiceNoLongerFallsBackToAllCustomersWhenNoOneIsLoggedIn() {
        assertTrue(bookingService.getCustomerAppointments(null, "ALL", null).isEmpty());
    }

    private Account customer(String phone, String password, String status) {
        Account account = account(phone, password, status);
        Customer customer = new Customer();
        customer.setAccount(account);
        customer.setCreatedAt(OffsetDateTime.now());
        customer.setUpdatedAt(OffsetDateTime.now());
        customers.saveAndFlush(customer);
        return account;
    }

    private Account account(String phone, String password, String status) {
        Account account = new Account();
        account.setPhone(phone);
        account.setPasswordHash(encoder.encode(password));
        account.setFullName("Test " + phone);
        account.setStatus(status);
        account.setCreatedAt(OffsetDateTime.now());
        account.setUpdatedAt(OffsetDateTime.now());
        return accounts.saveAndFlush(account);
    }
    @Test
    void guestBookingRequiresLogin() throws Exception {
        for (String path : new String[]{"/booking", "/booking/step2", "/booking/step3", "/customer/booking-step3-time"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", containsString("/login")));
        }
        for (String path : new String[]{"/booking/step1", "/booking/step2", "/booking/step3", "/booking/confirm"}) {
            mvc.perform(post(path).with(csrf())).andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", containsString("/login")));
        }
        for (String path : new String[]{"/booking/fragments/slots", "/booking/fragments/quote"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", containsString("/login")));
        }
    }
}
