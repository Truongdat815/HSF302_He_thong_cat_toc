package com.BarbershopAppointmentBooking.mvc;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:local-e2e-smoke;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@Import(LocalDemoDataConfig.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class LocalE2eRenderSmokeTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private BarberRepository barbers;

    @Autowired
    private AppointmentRepository appointments;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @WithMockUser(roles = {"ADMIN", "CUSTOMER"})
    void rendersAllCustomerAndAdminPagesCompletelyWithOpenInViewDisabled() throws Exception {
        Long tuanId = barbers.findByStatusOrderByIdAsc("ACTIVE").stream()
                .filter(b -> b.getAccount() != null && "Nguyễn Minh Tuấn".equals(b.getAccount().getFullName()))
                .findFirst()
                .orElseThrow()
                .getId();
        Long holdApptId = appointments.findByAppointmentCode("BH-HOLD-001").orElseThrow().getId();
        // TV1: trang lịch hẹn chỉ hiện lịch của khách đang đăng nhập, không còn hiện lịch của mọi khách.
        Long doneCustomerId = appointments.findByAppointmentCode("BH-DONE-001").orElseThrow().getCustomer().getId();

        mvc.perform(get("/admin/appointments").param("view", "all"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BH-HOLD-001")))
                .andExpect(content().string(containsString("Thanh toán")))
                .andExpect(content().string(containsString("Nguyễn Minh Tuấn")))
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/my-appointments").param("tab", "COMPLETED").sessionAttr("loggedInCustomerId", doneCustomerId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BH-DONE-001")))
                .andExpect(content().string(containsString("id=\"review-modal\"")))
                .andExpect(content().string(containsString("value=\"4.5\"")))
                .andExpect(content().string(containsString("Đánh giá Nguyễn Minh Tuấn")))
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/customer/home"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dịch vụ nổi bật")))
                .andExpect(content().string(containsString("Nguyễn Minh Tuấn")))
                .andExpect(content().string(containsString("Xem hồ sơ")))
                .andExpect(content().string(containsString("Cẩm nang")))
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/customer/barbers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyễn Minh Tuấn")))
                .andExpect(content().string(containsString("Xem hồ sơ &amp; đánh giá")))
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/customer/barbers/{id}", tuanId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thợ Yêu Thích")))
                .andExpect(content().string(containsString("Skin Fade Góc Cạnh")))
                .andExpect(content().string(containsString("available-slots")))
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/admin/payments"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lịch sử giao dịch")))
                .andExpect(content().string(containsString("id=\"appointmentSelector\"")))
                .andExpect(content().string(not(containsString("invoice-queue"))))
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/admin/payments").param("appointmentId", holdApptId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lịch sử giao dịch")))
                .andExpect(content().string(containsString("BH-HOLD-001")))
                .andExpect(content().string(not(containsString("invoice-queue"))))
                .andExpect(content().string(containsString("</html>")));

        for (String route : new String[]{
                "/customer/articles",
                "/admin/reviews",
                "/admin/badges",
                "/admin/articles",
                "/admin/dashboard",
                "/admin/reports",
                "/admin/notifications"
        }) {
            mvc.perform(get(route))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("rounded-DEFAULT"))))
                    .andExpect(content().string(containsString("</html>")));
        }

        mvc.perform(get("/admin/notifications"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("· COMPLETED)"))))
                .andExpect(content().string(not(containsString("· CONFIRMED)"))))
                .andExpect(content().string(not(containsString("· CANCELLED)"))));
    }

    @Test
    void allowsOfflineLoginForAdminBarberAndCustomerDemoAccounts() throws Exception {
        List<Account> seeded = accounts.findAll();
        assertThat(seeded).isNotEmpty().allSatisfy(account -> {
            assertThat(account.getPasswordHash()).isEqualTo(LocalDemoDataConfig.SEEDED_BCRYPT_HASH);
            assertThat(account.getPasswordHash()).startsWith("$2a$").hasSize(60);
            assertThat(passwordEncoder.matches("wrong12", account.getPasswordHash())).isFalse();
        });

        mvc.perform(post("/login").with(csrf())
                        .param("phoneNumber", "0900000001")
                        .param("password", "wrong12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        String secretHash = passwordEncoder.encode("secret1");
        seeded.forEach(a -> a.setPasswordHash(secretHash));
        accounts.saveAllAndFlush(seeded);
        try {
            for (String[] phoneAndHome : new String[][]{
                    {"0900000001", Roles.homePath(Roles.ADMIN)},
                    {"0901112201", Roles.homePath(Roles.BARBER)},
                    {"0912345601", Roles.homePath(Roles.CUSTOMER)}
            }) {
                mvc.perform(post("/login").with(csrf())
                                .param("phoneNumber", phoneAndHome[0])
                                .param("password", "secret1"))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(redirectedUrl(phoneAndHome[1]));
            }
        } finally {
            List<Account> restore = accounts.findAll();
            restore.forEach(a -> a.setPasswordHash(LocalDemoDataConfig.SEEDED_BCRYPT_HASH));
            accounts.saveAllAndFlush(restore);
        }
    }
}
