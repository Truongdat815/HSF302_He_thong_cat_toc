package com.BarbershopAppointmentBooking.mvc.security;

import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:admin-barber-auth-check;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AdminBarberAuthCheckTest {
    @Autowired MockMvc mvc;
    @Autowired ScheduleService schedules;
    @Autowired AccountRepository accounts;
    @Autowired PasswordEncoder passwords;

    @Test
    void adminCreatesBarberAndBarberSignsInWithNewPassword() throws Exception {
        Long branchId = schedules.saveBranch(null, new ScheduleRequests.BranchInput(
                "Integration", "Test address", "0123456789", null, "Asia/Ho_Chi_Minh", 120)).getId();
        String password = "NewBarber123";
        mvc.perform(post("/admin/barbers").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("fullName", "Integration Barber").param("phoneNumber", "+84 901 234 567")
                        .param("password", password).param("branchId", branchId.toString()))
                .andExpect(redirectedUrl("/admin/barbers"));

        var account = accounts.findByPhone("0901234567").orElseThrow();
        assertNotEquals(password, account.getPasswordHash());
        assertTrue(passwords.matches(password, account.getPasswordHash()));
        var login = mvc.perform(formLogin("/login").user("phoneNumber", "0901234567").password("password", password))
                .andExpect(redirectedUrl("/barber/dashboard")).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(session);
        assertEquals(Roles.BARBER, session.getAttribute(AuthSessionKeys.CURRENT_USER_ROLE));

        mvc.perform(post("/logout").session(session).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"));
        assertTrue(session.isInvalid());
    }

    @Test
    void creatingBarberRequiresAdminAndCsrfToken() throws Exception {
        mvc.perform(post("/admin/barbers").with(user("customer").roles("CUSTOMER")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/barbers").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPagesUseSharedMenuAndPostLogout() throws Exception {
        for (String route : new String[]{"/admin/appointments", "/admin/barbers", "/admin/services",
                "/admin/schedules", "/admin/service-categories", "/admin/catalog-settings",
                "/admin/dashboard", "/admin/customers", "/admin/reports", "/admin/payments",
                "/admin/articles", "/admin/reviews", "/admin/badges", "/admin/notifications"}) {
            mvc.perform(get(route).with(user("admin").roles("ADMIN")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Điều hướng quản trị")))
                    .andExpect(content().string(containsString("action=\"/logout\"")))
                    .andExpect(content().string(containsString("name=\"_csrf\"")));
        }
    }
}
