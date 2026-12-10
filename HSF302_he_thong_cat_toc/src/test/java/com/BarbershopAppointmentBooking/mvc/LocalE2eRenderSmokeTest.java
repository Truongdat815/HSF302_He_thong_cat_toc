package com.BarbershopAppointmentBooking.mvc;

import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:local-e2e-smoke;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@Import(LocalDemoDataConfig.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
@WithMockUser(roles = {"ADMIN", "CUSTOMER"}) // TV1: trang quản trị/khách cần đăng nhập đúng role
class LocalE2eRenderSmokeTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private BarberRepository barbers;

    @Autowired
    private AppointmentRepository appointments;

    @Test
    void rendersAllCustomerAndAdminPagesCompletelyWithOpenInViewDisabled() throws Exception {
        Long tuanId = barbers.findByStatusOrderByIdAsc("ACTIVE").stream()
                .filter(b -> b.getAccount() != null && "Nguyễn Minh Tuấn".equals(b.getAccount().getFullName()))
                .findFirst()
                .orElseThrow()
                .getId();
        Long holdApptId = appointments.findByAppointmentCode("BH-HOLD-001").orElseThrow().getId();
        // TV1: trang lịch hẹn chỉ hiện lịch của khách đang đăng nhập, không còn hiện lịch của mọi khách.
        Long doneCustomerId = appointments.findByAppointmentCode("BH-DONE-001").orElseThrow().getCustomer().getId();

        mvc.perform(get("/admin/appointments"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BH-HOLD-001")))
                .andExpect(content().string(containsString("Thanh toán")))
                .andExpect(content().string(containsString("Nguyễn Minh Tuấn")))
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/my-appointments").param("tab", "COMPLETED").sessionAttr("loggedInCustomerId", doneCustomerId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BH-DONE-001")))
                .andExpect(content().string(containsString("id=\"review-modal\"")))
                .andExpect(content().string(containsString("Đánh giá thợ")))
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
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/admin/payments").param("appointmentId", holdApptId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lịch sử giao dịch")))
                .andExpect(content().string(containsString("BH-HOLD-001")))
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
                    .andExpect(content().string(containsString("</html>")));
        }
    }
}
