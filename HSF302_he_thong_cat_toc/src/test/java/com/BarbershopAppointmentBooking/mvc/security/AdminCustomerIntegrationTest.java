package com.BarbershopAppointmentBooking.mvc.security;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.CustomerTier;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CustomerTierRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** F31: Admin quản lý khách và hạng (TV1). H2, không đụng Supabase. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:admin-customer-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AdminCustomerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired CustomerRepository customers;
    @Autowired CustomerTierRepository tiers;
    @Autowired PasswordEncoder encoder;
    @Autowired EntityManager em;

    Customer an;
    Customer binh;
    CustomerTier vip;
    CustomerTier old;

    final RequestPostProcessor admin = user("admin").roles(Roles.ADMIN);

    @BeforeEach
    void setUp() {
        an = customer("0931000001", "Trần Văn An");
        binh = customer("0931000002", "Lê Thị Bình");
        vip = tier("VIP Gold", "ACTIVE");
        old = tier("Hạng cũ", "INACTIVE");
    }

    @Test
    void adminSeesCustomersWithMetricsAndTiers() throws Exception {
        mvc.perform(get("/admin/customers").with(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Trần Văn An")))
                .andExpect(content().string(containsString("0931000002")))
                .andExpect(content().string(containsString("VIP Gold")))
                .andExpect(content().string(containsString("0 VNĐ")))
                .andExpect(content().string(containsString("Đăng xuất")))
                .andExpect(content().string(not(containsString("Nguyễn Hoàng Nam"))))
                .andExpect(content().string(not(containsString("demo-mock.js"))));
    }

    @Test
    void searchByNameOrPhoneAndFilterByTierAndStatus() throws Exception {
        mvc.perform(get("/admin/customers").param("q", "bình").with(admin))
                .andExpect(content().string(containsString("Lê Thị Bình")))
                .andExpect(content().string(not(containsString("Trần Văn An"))));
        mvc.perform(get("/admin/customers").param("q", "093 100 0001").with(admin))
                .andExpect(content().string(containsString("Trần Văn An")))
                .andExpect(content().string(not(containsString("Lê Thị Bình"))));

        an.setCustomerTier(vip);
        customers.saveAndFlush(an);
        mvc.perform(get("/admin/customers").param("tierId", vip.getId().toString()).with(admin))
                .andExpect(content().string(containsString("Trần Văn An")))
                .andExpect(content().string(not(containsString("Lê Thị Bình"))));
        mvc.perform(get("/admin/customers").param("status", "INACTIVE").with(admin))
                .andExpect(content().string(containsString("Không có khách nào khớp bộ lọc.")));
    }

    @Test
    void assignTierOnlyWithActiveTier() throws Exception {
        mvc.perform(post("/admin/customers/{id}/tier", an.getId()).with(csrf()).with(admin)
                        .param("tierId", vip.getId().toString()).param("returnUrl", "/admin/customers?q=An"))
                .andExpect(redirectedUrl("/admin/customers?q=An"))
                .andExpect(flash().attribute("successMessage", "Đã cập nhật hạng của khách."));
        assertEquals(vip.getId(), customers.findById(an.getId()).orElseThrow().getCustomerTier().getId());

        mvc.perform(post("/admin/customers/{id}/tier", an.getId()).with(csrf()).with(admin)
                        .param("tierId", old.getId().toString()))
                .andExpect(redirectedUrl("/admin/customers"))
                .andExpect(flash().attribute("errorMessage", containsString("đã ngừng dùng")));

        mvc.perform(post("/admin/customers/{id}/tier", an.getId()).with(csrf()).with(admin).param("tierId", ""))
                .andExpect(redirectedUrl("/admin/customers"));
        assertNull(customers.findById(an.getId()).orElseThrow().getCustomerTier());
    }

    @Test
    void returnUrlOutsideThePageIsIgnored() throws Exception {
        mvc.perform(post("/admin/customers/{id}/tier", an.getId()).with(csrf()).with(admin)
                        .param("tierId", vip.getId().toString()).param("returnUrl", "https://evil.example.com"))
                .andExpect(redirectedUrl("/admin/customers"));
    }

    @Test
    void lockedCustomerCannotLogInUntilUnlocked() throws Exception {
        mvc.perform(post("/admin/customers/{id}/status", binh.getId()).with(csrf()).with(admin).param("active", "false"))
                .andExpect(flash().attribute("successMessage", containsString("Đã khóa")));
        assertEquals("INACTIVE", accounts.findById(binh.getId()).orElseThrow().getStatus());
        mvc.perform(formLogin("/login").user("phoneNumber", "0931000002").password("password", "secret1"))
                .andExpect(redirectedUrl("/login?error"));

        mvc.perform(post("/admin/customers/{id}/status", binh.getId()).with(csrf()).with(admin).param("active", "true"));
        assertEquals("ACTIVE", accounts.findById(binh.getId()).orElseThrow().getStatus());
        mvc.perform(formLogin("/login").user("phoneNumber", "0931000002").password("password", "secret1"))
                .andExpect(redirectedUrl("/customer/dashboard"));
    }

    @Test
    void manageTiers() throws Exception {
        mvc.perform(post("/admin/customers/tiers").with(csrf()).with(admin).param("name", "  Thân thiết ").param("description", "Từ 5 lượt"))
                .andExpect(flash().attribute("successMessage", "Đã thêm hạng mới."));
        CustomerTier created = tiers.findAll().stream().filter(t -> t.getName().equals("Thân thiết")).findFirst().orElseThrow();
        assertEquals("ACTIVE", created.getStatus());

        mvc.perform(post("/admin/customers/tiers").with(csrf()).with(admin).param("name", "vip gold"))
                .andExpect(flash().attribute("errorMessage", containsString("Đã có hạng")));
        mvc.perform(post("/admin/customers/tiers").with(csrf()).with(admin).param("name", " "))
                .andExpect(flash().attribute("errorMessage", "Vui lòng nhập tên hạng."));

        mvc.perform(post("/admin/customers/tiers/{id}/edit", created.getId()).with(csrf()).with(admin).param("name", "Thân thiết Plus"));
        assertEquals("Thân thiết Plus", tiers.findById(created.getId()).orElseThrow().getName());

        mvc.perform(post("/admin/customers/tiers/{id}/status", created.getId()).with(csrf()).with(admin).param("active", "false"));
        assertEquals("INACTIVE", tiers.findById(created.getId()).orElseThrow().getStatus());
    }

    @Test
    void onlyAdminCanManageCustomers() throws Exception {
        mvc.perform(get("/admin/customers")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/customers").with(user("c").roles(Roles.CUSTOMER))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/customers/{id}/status", an.getId()).with(admin).param("active", "false"))
                .andExpect(status().isForbidden());
        assertEquals("ACTIVE", accounts.findById(an.getId()).orElseThrow().getStatus());
    }

    @Test
    void adminCreatesWalkInCustomerWhoCanLogIn() throws Exception {
        mvc.perform(get("/admin/customers").with(admin))
                .andExpect(content().string(containsString("Thêm khách hàng")))
                .andExpect(content().string(containsString("create-customer-modal")));

        mvc.perform(post("/admin/customers").with(csrf()).with(admin)
                        .param("fullName", "  Phạm Quầy  ").param("phoneNumber", "093 100 0009")
                        .param("email", "").param("password", "quay123").param("tierId", vip.getId().toString()))
                .andExpect(redirectedUrl("/admin/customers"))
                .andExpect(flash().attribute("successMessage", containsString("Đã thêm khách Phạm Quầy")));

        Account created = accounts.findByPhone("0931000009").orElseThrow();
        assertEquals("Phạm Quầy", created.getFullName());
        assertEquals("ACTIVE", created.getStatus());
        assertNull(created.getEmail());
        assertNotEquals("quay123", created.getPasswordHash());
        assertEquals(vip.getId(), customers.findById(created.getId()).orElseThrow().getCustomerTier().getId());

        mvc.perform(formLogin("/login").user("phoneNumber", "0931000009").password("password", "quay123"))
                .andExpect(authenticated().withRoles(Roles.CUSTOMER));
    }

    @Test
    void createCustomerRejectsInvalidOrDuplicatePhoneAndKeepsInput() throws Exception {
        mvc.perform(post("/admin/customers").with(csrf()).with(admin)
                        .param("fullName", "Khách Trùng").param("phoneNumber", "0931000001").param("password", "abc123"))
                .andExpect(redirectedUrl("/admin/customers"))
                .andExpect(flash().attribute("errorMessage", containsString("đã có tài khoản")))
                .andExpect(flash().attribute("openCreateCustomer", true));

        mvc.perform(post("/admin/customers").with(csrf()).with(admin)
                        .param("fullName", "Khách Sai").param("phoneNumber", "12345").param("password", "abc123"))
                .andExpect(flash().attribute("errorMessage", containsString("10 chữ số")));

        mvc.perform(post("/admin/customers").with(csrf()).with(admin)
                        .param("fullName", "Khách Ngắn").param("phoneNumber", "0931000010").param("password", "12"))
                .andExpect(flash().attribute("errorMessage", containsString("từ 6 đến 72")));

        mvc.perform(post("/admin/customers").with(csrf()).with(admin)
                        .param("fullName", "Hạng Cũ").param("phoneNumber", "0931000011").param("password", "abc123")
                        .param("tierId", old.getId().toString()))
                .andExpect(flash().attribute("errorMessage", containsString("đã ngừng dùng")));
        assertTrue(accounts.findByPhone("0931000010").isEmpty());
        assertTrue(accounts.findByPhone("0931000011").isEmpty());
    }

    @Test
    void onlyAdminWithCsrfCanCreateCustomer() throws Exception {
        mvc.perform(post("/admin/customers").with(csrf()).with(user("khach").roles(Roles.CUSTOMER))
                        .param("fullName", "Lạ").param("phoneNumber", "0931000012").param("password", "abc123"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/customers").with(admin)
                        .param("fullName", "Lạ").param("phoneNumber", "0931000012").param("password", "abc123"))
                .andExpect(status().isForbidden());
        assertTrue(accounts.findByPhone("0931000012").isEmpty());
    }

    @Test
    void adminCanEditCustomerInfoAndRejectsDuplicatePhone() throws Exception {
        mvc.perform(post("/admin/customers/{id}/edit", an.getId()).with(csrf()).with(admin)
                        .param("fullName", "  Trần Văn An Mới ")
                        .param("phoneNumber", "0931000099")
                        .param("email", "An.Moi@Example.Test"))
                .andExpect(redirectedUrl("/admin/customers"))
                .andExpect(flash().attribute("successMessage", containsString("Đã cập nhật")));

        Account updated = accounts.findById(an.getId()).orElseThrow();
        assertEquals("Trần Văn An Mới", updated.getFullName());
        assertEquals("0931000099", updated.getPhone());
        assertEquals("an.moi@example.test", updated.getEmail());

        mvc.perform(post("/admin/customers/{id}/edit", an.getId()).with(csrf()).with(admin)
                        .param("fullName", "Trùng SĐT")
                        .param("phoneNumber", "0931000002"))
                .andExpect(redirectedUrl("/admin/customers"))
                .andExpect(flash().attribute("errorMessage", containsString("đã có tài khoản")));
        assertEquals("0931000099", accounts.findById(an.getId()).orElseThrow().getPhone());
    }

    @Test
    void lockingCustomerEndsTheirOpenSessionImmediately() throws Exception {
        var login = mvc.perform(formLogin("/login").user("phoneNumber", "0931000002").password("password", "secret1"))
                .andExpect(authenticated()).andReturn();
        var session = (org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(get("/customer/profile").session(session)).andExpect(status().isOk());

        mvc.perform(post("/admin/customers/{id}/status", binh.getId()).with(csrf()).with(admin).param("active", "false"))
                .andExpect(flash().attribute("successMessage", containsString("đăng xuất khỏi mọi thiết bị")));

        // Session cũ của khách không dùng tiếp được: bị đăng xuất và đưa về trang đăng nhập với thông báo bị khóa.
        mvc.perform(get("/customer/profile").session(session)).andExpect(redirectedUrl("/login?locked"));
        mvc.perform(get("/login").param("locked", "")).andExpect(content().string(containsString("Tài khoản của bạn đã bị khóa")));
    }

    @Test
    void lockingCustomerWithOpenAppointmentsNeedsConfirmationAndThenCancelsThem() throws Exception {
        var branch = new com.BarbershopAppointmentBooking.mvc.entity.Branch();
        branch.setName("Chi nhánh khóa thử");
        branch.setAddress("1 Đường Thử");
        branch.setPhone("0281234567");
        branch.setTimezone("Asia/Ho_Chi_Minh");
        branch.setCancellationNoticeMinutes(120);
        branch.setStatus("ACTIVE");
        branch.setCreatedAt(OffsetDateTime.now());
        branch.setUpdatedAt(OffsetDateTime.now());
        em.persist(branch);
        var appointment = new com.BarbershopAppointmentBooking.mvc.entity.Appointment();
        appointment.setAppointmentCode("BK-LOCK-01");
        appointment.setCustomer(an);
        appointment.setBranch(branch);
        appointment.setStatus("CONFIRMED");
        appointment.setContactName("Trần Văn An");
        appointment.setContactPhone("0931000001");
        appointment.setCancelNoticeMinutes(120);
        appointment.setPolicyAcceptedAt(OffsetDateTime.now());
        appointment.setCreatedAt(OffsetDateTime.now());
        appointment.setUpdatedAt(OffsetDateTime.now());
        em.persist(appointment);
        em.flush();

        mvc.perform(post("/admin/customers/{id}/status", an.getId()).with(csrf()).with(admin).param("active", "false"))
                .andExpect(redirectedUrl("/admin/customers"))
                .andExpect(flash().attribute("errorMessage", containsString("BK-LOCK-01")))
                .andExpect(flash().attributeExists("lockConflict"));
        assertEquals("ACTIVE", accounts.findById(an.getId()).orElseThrow().getStatus());
        assertEquals("CONFIRMED", appointment.getStatus());

        mvc.perform(post("/admin/customers/{id}/status", an.getId()).with(csrf()).with(admin)
                        .param("active", "false").param("cancelOpenAppointments", "true"))
                .andExpect(flash().attribute("successMessage", containsString("hủy 1 lịch hẹn")));
        assertEquals("INACTIVE", accounts.findById(an.getId()).orElseThrow().getStatus());
        assertEquals("CANCELLED", appointment.getStatus());
        assertEquals("Tài khoản khách bị khóa", appointment.getCancellationReason());

        appointment.setStatus("IN_PROGRESS");
        accounts.findById(an.getId()).orElseThrow().setStatus("ACTIVE");
        em.flush();
        mvc.perform(post("/admin/customers/{id}/status", an.getId()).with(csrf()).with(admin)
                        .param("active", "false").param("cancelOpenAppointments", "true"))
                .andExpect(flash().attribute("errorMessage", containsString("đang được phục vụ")));
        assertEquals("ACTIVE", accounts.findById(an.getId()).orElseThrow().getStatus());
    }

    private Customer customer(String phone, String name) {
        Account account = new Account();
        account.setPhone(phone);
        account.setPasswordHash(encoder.encode("secret1"));
        account.setFullName(name);
        account.setStatus("ACTIVE");
        account.setCreatedAt(OffsetDateTime.now());
        account.setUpdatedAt(OffsetDateTime.now());
        account = accounts.saveAndFlush(account);
        Customer customer = new Customer();
        customer.setAccount(account);
        customer.setCreatedAt(OffsetDateTime.now());
        customer.setUpdatedAt(OffsetDateTime.now());
        return customers.saveAndFlush(customer);
    }

    private CustomerTier tier(String name, String status) {
        CustomerTier tier = new CustomerTier();
        tier.setName(name);
        tier.setStatus(status);
        tier.setCreatedAt(OffsetDateTime.now());
        tier.setUpdatedAt(OffsetDateTime.now());
        return tiers.saveAndFlush(tier);
    }
}
