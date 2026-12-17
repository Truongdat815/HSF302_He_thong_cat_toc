package com.BarbershopAppointmentBooking.mvc.security;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** F04 hồ sơ khách và menu người dùng ở header (TV1). H2, không đụng Supabase. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:profile-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class CustomerProfileIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired CustomerRepository customers;
    @Autowired PasswordEncoder encoder;

    Account account;
    AccountPrincipal principal;

    @BeforeEach
    void setUp() {
        account = new Account();
        account.setPhone("0911222333");
        account.setPasswordHash(encoder.encode("secret1"));
        account.setFullName("Nguyễn Văn Khách");
        account.setEmail("khach@example.com");
        account.setStatus("ACTIVE");
        account.setCreatedAt(OffsetDateTime.now());
        account.setUpdatedAt(OffsetDateTime.now());
        account = accounts.saveAndFlush(account);
        Customer customer = new Customer();
        customer.setAccount(account);
        customer.setDefaultHairNote("Mid fade");
        customer.setCreatedAt(OffsetDateTime.now());
        customer.setUpdatedAt(OffsetDateTime.now());
        customers.saveAndFlush(customer);
        principal = new AccountPrincipal(account.getId(), account.getPhone(), account.getPasswordHash(),
                account.getFullName(), Roles.CUSTOMER, true);
    }

    @Test
    void customerSeesOwnProfileWithRealData() throws Exception {
        mvc.perform(get("/customer/profile").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyễn Văn Khách")))
                .andExpect(content().string(containsString("0911222333")))
                .andExpect(content().string(containsString("khach@example.com")))
                .andExpect(content().string(containsString("Mid fade")))
                .andExpect(content().string(containsString("Chưa chọn")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(not(containsString("demo-mock.js"))))
                .andExpect(content().string(not(containsString("Nguyễn Hoàng Nam"))));
    }

    @Test
    void updateProfileSavesChangesAndRefreshesHeaderName() throws Exception {
        MvcResult result = mvc.perform(post("/customer/profile").with(csrf()).with(user(principal))
                        .param("fullName", "  Trần Thị Mới ")
                        .param("email", "Moi@Example.com")
                        .param("favoriteBarberId", "")
                        .param("defaultHairNote", "  Undercut  "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/profile"))
                .andExpect(flash().attribute("profileSaved", true))
                .andReturn();

        Account saved = accounts.findById(account.getId()).orElseThrow();
        assertEquals("Trần Thị Mới", saved.getFullName());
        assertEquals("moi@example.com", saved.getEmail());
        assertEquals("0911222333", saved.getPhone());
        Customer customer = customers.findById(account.getId()).orElseThrow();
        assertEquals("Undercut", customer.getDefaultHairNote());
        assertNull(customer.getFavoriteBarber());
        assertEquals("Trần Thị Mới", result.getRequest().getSession().getAttribute(AuthSessionKeys.CURRENT_USER_NAME));
    }

    @Test
    void invalidInputAndUnknownBarberAreRejected() throws Exception {
        mvc.perform(post("/customer/profile").with(csrf()).with(user(principal))
                        .param("fullName", "A").param("email", "sai-email"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Họ và tên cần từ 2 đến 150 ký tự.")))
                .andExpect(content().string(containsString("Email chưa đúng định dạng.")));

        mvc.perform(post("/customer/profile").with(csrf()).with(user(principal))
                        .param("fullName", "Tên Hợp Lệ").param("email", "khach@example.com").param("favoriteBarberId", "999999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thợ đã chọn không còn hoạt động.")));
        assertEquals("Nguyễn Văn Khách", accounts.findById(account.getId()).orElseThrow().getFullName());
    }

    @Test
    void profileRequiresCustomerRoleAndCsrf() throws Exception {
        mvc.perform(get("/customer/profile"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/login")));
        mvc.perform(get("/customer/profile").with(user("admin").roles(Roles.ADMIN))).andExpect(status().isForbidden());
        mvc.perform(post("/customer/profile").with(user(principal)).param("fullName", "Không Token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void bookingPagesShowUserMenuAndHideAdminLinkFromCustomers() throws Exception {
        mvc.perform(get("/my-appointments").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyễn Văn Khách")))
                .andExpect(content().string(containsString("Đăng xuất")))
                .andExpect(content().string(not(containsString("Quản trị lịch"))));
        mvc.perform(get("/booking").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đăng xuất")))
                .andExpect(content().string(not(containsString("Quản trị lịch"))));
    }

    @Test
    void headerShowsUserMenuWhenLoggedInAndLoginLinkOtherwise() throws Exception {
        mvc.perform(get("/customer/home").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyễn Văn Khách")))
                .andExpect(content().string(containsString("Đăng xuất")))
                .andExpect(content().string(containsString("/logout")));
        mvc.perform(get("/customer/home"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/login\"")))
                .andExpect(content().string(not(containsString("Đăng xuất"))));
    }

    @Test
    void changePasswordValidatesCurrentAndUpdatesHash() throws Exception {
        mvc.perform(post("/customer/profile/password").with(csrf()).with(user(principal))
                        .param("currentPassword", "wrongpass")
                        .param("newPassword", "newpass123")
                        .param("confirmPassword", "newpass123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mật khẩu hiện tại không đúng.")));

        mvc.perform(post("/customer/profile/password").with(csrf()).with(user(principal))
                        .param("currentPassword", "secret1")
                        .param("newPassword", "newpass123")
                        .param("confirmPassword", "mismatch123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Xác nhận mật khẩu mới không khớp.")));

        mvc.perform(post("/customer/profile/password").with(csrf()).with(user(principal))
                        .param("currentPassword", "secret1")
                        .param("newPassword", "newpass123")
                        .param("confirmPassword", "newpass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/profile#change-password"))
                .andExpect(flash().attribute("passwordChanged", true));

        Account updated = accounts.findById(account.getId()).orElseThrow();
        assertTrue(encoder.matches("newpass123", updated.getPasswordHash()));
    }
}
