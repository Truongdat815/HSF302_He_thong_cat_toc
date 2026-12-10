package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.ScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceStageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:admin-service-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // TV1: các trang /admin/** cần đăng nhập ADMIN
@ActiveProfiles("test")
@Transactional
class AdminServiceIntegrationTest {
    private static final String URL = "/admin/services";

    @Autowired MockMvc mvc;
    @Autowired ScheduleRepository store;
    @Autowired ScheduleService schedules;
    @Autowired ServiceRepository services;
    @Autowired ServiceStageRepository stages;
    @Autowired ServiceManagementService catalog;
    @Autowired PlatformTransactionManager transactions;
    @Autowired Clock clock;

    private ScheduleIntegrationTest fixture;

    @BeforeEach
    void setup() {
        fixture = newFixture();
    }

    @Test
    void createsInactiveComboAndRequiresOneStageBeforeActivation() throws Exception {
        mvc.perform(get(URL + "/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lưu dịch vụ")));
        mvc.perform(post(URL).with(csrf()).param("name", "Combo kiểm thử").param("combo", "true")
                        .param("basePrice", "120000")
                        .param("branchId", fixture.branch.getId().toString())
                        .param("serviceCategoryId", fixture.service.getServiceCategory().getId().toString()))
                .andExpect(status().is3xxRedirection());

        var combo = services.findAll().stream()
                .filter(service -> service.getName().equals("Combo kiểm thử")).findFirst().orElseThrow();
        String detail = URL + "/" + combo.getId();
        assertThat(combo.getIsCombo()).isTrue();
        assertThat(combo.getStatus()).isEqualTo("INACTIVE");

        mvc.perform(post(detail + "/status").with(csrf()).param("active", "true"))
                .andExpect(flash().attribute("failure", containsString("ít nhất một công đoạn")));
        mvc.perform(get(detail + "/stages"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chưa có công đoạn.")));
        mvc.perform(post(detail + "/stages").with(csrf()).param("name", "Gội")
                        .param("sequenceOrder", "1").param("estimatedDurationMinutes", "15")
                        .param("minimumGapMinutes", "0"))
                .andExpect(redirectedUrl(detail + "/stages"));

        mvc.perform(post(detail + "/status").with(csrf()).param("active", "true"))
                .andExpect(flash().attributeExists("notice"));
        assertThat(combo.getStatus()).isEqualTo("ACTIVE");

        var stage = stages.findByServiceIdOrderBySequenceOrderAsc(combo.getId()).getFirst();
        mvc.perform(post(detail + "/stages/" + stage.getId() + "/delete").with(csrf()))
                .andExpect(flash().attribute("failure", containsString("ít nhất một công đoạn")));
        assertThat(stages.existsById(stage.getId())).isTrue();
    }

    @Test
    void rejectsDuplicateOrderAndPreservesStageUsedByAppointment() throws Exception {
        fixture.detail("09:00", "10:00");
        String stagePath = URL + "/" + fixture.service.getId() + "/stages";
        mvc.perform(post(stagePath).with(csrf()).param("name", "Công đoạn trùng")
                        .param("sequenceOrder", "1").param("estimatedDurationMinutes", "20")
                        .param("minimumGapMinutes", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thứ tự công đoạn đã được sử dụng")));
        mvc.perform(post(stagePath + "/" + fixture.stage.getId() + "/delete").with(csrf()))
                .andExpect(flash().attribute("failure", containsString("đã được lịch hẹn sử dụng")));
        assertThat(stages.existsById(fixture.stage.getId())).isTrue();
    }

    @Test
    void activationAndLastStageDeletionCannotBothSucceed() throws Exception {
        var transaction = new TransactionTemplate(transactions);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        var candidate = transaction.execute(status -> {
            var data = newFixture();
            catalog.setActive(data.service.getId(), false);
            return data;
        });

        Long id = candidate.service.getId();
        Long stageId = candidate.stage.getId();
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var activation = workers.submit(() -> attempt(ready, start, () -> catalog.setActive(id, true)));
            var deletion = workers.submit(() -> attempt(ready, start, () -> catalog.deleteStage(id, stageId)));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            boolean activated = activation.get(10, TimeUnit.SECONDS);
            assertThat(deletion.get(10, TimeUnit.SECONDS)).isEqualTo(!activated);
            assertThat(catalog.get(id).getStatus()).isEqualTo(activated ? "ACTIVE" : "INACTIVE");
            assertThat(stages.existsById(stageId)).isEqualTo(activated);
        }
    }

    private boolean attempt(CountDownLatch ready, CountDownLatch start, Runnable operation) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting for concurrent requests");
        }
        try {
            operation.run();
            return true;
        } catch (CatalogValidationException ex) {
            return false;
        }
    }

    private ScheduleIntegrationTest newFixture() {
        var data = new ScheduleIntegrationTest();
        data.store = store;
        data.scheduleService = schedules;
        data.clock = clock;
        data.setup();
        return data;
    }
}
